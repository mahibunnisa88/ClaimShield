-- PL/pgSQL functions, procedures, triggers and views

-- ---------------------------------------------------------------- numbers
CREATE SEQUENCE seq_pol START 1001;
CREATE SEQUENCE seq_clm START 1001;
CREATE SEQUENCE seq_app START 1001;
CREATE SEQUENCE seq_pay START 1001;

-- next_number('CLM') returns CLM-2026-001001. Safe when many people save at the same time.
CREATE FUNCTION next_number(p_prefix text) RETURNS text
LANGUAGE plpgsql AS $$
BEGIN
    IF p_prefix NOT IN ('POL', 'CLM', 'APP', 'PAY') THEN
        RAISE EXCEPTION 'Unknown number prefix %', p_prefix;
    END IF;
    RETURN p_prefix || '-' || to_char(current_date, 'YYYY') || '-'
        || lpad(nextval(('seq_' || lower(p_prefix))::regclass)::text, 6, '0');
END $$;

-- ---------------------------------------------------------------- premium
-- Cover changes the premium. For health and life, age changes it too.
CREATE FUNCTION calculate_premium(p_plan_code text, p_cover numeric, p_age integer) RETURNS numeric
LANGUAGE plpgsql STABLE AS $$
DECLARE
    v_plan   insurance_plans%ROWTYPE;
    v_type   text;
    v_factor numeric := 1;
BEGIN
    SELECT * INTO v_plan FROM insurance_plans WHERE code = p_plan_code AND active;
    IF NOT FOUND THEN
        RETURN NULL;
    END IF;
    SELECT name INTO v_type FROM policy_types WHERE id = v_plan.policy_type_id;
    IF v_type IN ('HEALTH', 'LIFE') THEN
        v_factor := CASE WHEN p_age < 31 THEN 0.9 WHEN p_age < 46 THEN 1 WHEN p_age < 61 THEN 1.35 ELSE 1.7 END;
    END IF;
    RETURN round(v_plan.premium * (0.25 + 0.75 * p_cover / v_plan.coverage_amount) * v_factor / 10) * 10;
END $$;

-- ---------------------------------------------------------------- claim rules, checked again by the database
CREATE FUNCTION check_claim_change() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status <> OLD.status AND NOT (
           (OLD.status = 'SUBMITTED'    AND NEW.status IN ('UNDER_REVIEW', 'REJECTED'))
        OR (OLD.status = 'UNDER_REVIEW' AND NEW.status IN ('APPROVED', 'REJECTED', 'ESCALATED'))
        OR (OLD.status = 'ESCALATED'    AND NEW.status IN ('APPROVED', 'REJECTED'))
        OR (OLD.status = 'APPROVED'     AND NEW.status = 'SETTLED')) THEN
        RAISE EXCEPTION 'Claim % cannot move from % to %', OLD.claim_number, OLD.status, NEW.status;
    END IF;
    IF NEW.approved_by IS NOT NULL AND NEW.approved_by = NEW.reviewed_by THEN
        RAISE EXCEPTION 'The reviewer of claim % cannot approve it', OLD.claim_number;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER trg_claim_change BEFORE UPDATE ON claims
    FOR EACH ROW EXECUTE FUNCTION check_claim_change();

-- ---------------------------------------------------------------- the audit log can only grow
CREATE FUNCTION block_audit_change() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Audit records cannot be changed or deleted';
END $$;
CREATE TRIGGER trg_audit_locked BEFORE UPDATE OR DELETE ON audit_trail
    FOR EACH ROW EXECUTE FUNCTION block_audit_change();

-- ---------------------------------------------------------------- notifications
CREATE FUNCTION notify_holder(p_holder_id bigint, p_message text, p_link text) RETURNS void
LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO notifications (username, message, link)
    SELECT username, left(p_message, 500), p_link FROM app_users WHERE policy_holder_id = p_holder_id;
END $$;

CREATE FUNCTION notify_role(p_role text, p_message text, p_link text) RETURNS void
LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO notifications (username, message, link)
    SELECT username, left(p_message, 500), p_link FROM app_users WHERE role = p_role;
END $$;

CREATE FUNCTION notify_claim_change() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_holder bigint;
BEGIN
    SELECT holder_id INTO v_holder FROM policies WHERE id = NEW.policy_id;
    IF TG_OP = 'INSERT' THEN
        PERFORM notify_holder(v_holder, format('We received claim %s.', NEW.claim_number), 'claim-' || NEW.id);
        PERFORM notify_role('CLAIMS_OFFICER', format('New claim %s needs a review.', NEW.claim_number), 'claim-' || NEW.id);
    ELSIF NEW.status <> OLD.status THEN
        PERFORM notify_holder(v_holder, format('Claim %s is now: %s.', NEW.claim_number,
            CASE NEW.status WHEN 'UNDER_REVIEW' THEN 'under review' WHEN 'ESCALATED' THEN 'with a manager' ELSE lower(NEW.status) END),
            'claim-' || NEW.id);
        IF NEW.status = 'ESCALATED' THEN
            PERFORM notify_role('CLAIMS_MANAGER', format('Claim %s needs your decision.', NEW.claim_number), 'claim-' || NEW.id);
        END IF;
    END IF;
    RETURN NULL;
END $$;
CREATE TRIGGER trg_claim_notify AFTER INSERT OR UPDATE OF status ON claims
    FOR EACH ROW EXECUTE FUNCTION notify_claim_change();

CREATE FUNCTION notify_application_change() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    v_plan text;
BEGIN
    SELECT name INTO v_plan FROM insurance_plans WHERE id = NEW.plan_id;
    IF TG_OP = 'INSERT' THEN
        PERFORM notify_role('CLAIMS_OFFICER', format('New application %s for %s.', NEW.application_number, v_plan), 'applications');
    ELSIF NEW.status = 'APPROVED' AND OLD.status = 'PENDING' THEN
        PERFORM notify_holder(NEW.holder_id, format('Your %s policy has been issued.', v_plan), 'policies');
    ELSIF NEW.status = 'REJECTED' AND OLD.status = 'PENDING' THEN
        PERFORM notify_holder(NEW.holder_id, format('Application %s was rejected: %s', NEW.application_number, NEW.reason), 'applications');
    END IF;
    RETURN NULL;
END $$;
CREATE TRIGGER trg_application_notify AFTER INSERT OR UPDATE OF status ON policy_applications
    FOR EACH ROW EXECUTE FUNCTION notify_application_change();

-- ---------------------------------------------------------------- run by the backend once a day
CREATE PROCEDURE expire_policies()
LANGUAGE plpgsql AS $$
BEGIN
    UPDATE policies SET status = 'EXPIRED', version = version + 1
    WHERE status = 'ACTIVE' AND end_date < current_date;
END $$;

-- ---------------------------------------------------------------- views used by the API
CREATE VIEW v_policies AS
SELECT p.id, p.policy_number, p.holder_id, h.full_name AS holder_name, t.name AS policy_type,
       COALESCE(pl.code, (SELECT d.code FROM insurance_plans d WHERE d.policy_type_id = p.policy_type_id
                          ORDER BY d.popularity DESC LIMIT 1)) AS plan_code,
       p.coverage_amount, p.remaining_coverage, p.premium, p.start_date, p.end_date,
       CASE WHEN p.status = 'ACTIVE' AND p.end_date < current_date THEN 'EXPIRED' ELSE p.status END AS status
FROM policies p
JOIN policy_holders h ON h.id = p.holder_id
JOIN policy_types t ON t.id = p.policy_type_id
LEFT JOIN insurance_plans pl ON pl.id = p.plan_id;

CREATE VIEW v_claims AS
SELECT c.id, c.claim_number, c.policy_id, p.holder_id, h.full_name AS holder_name, c.incident_date,
       c.claimed_amount, c.description, c.status, c.duplicate_flag, c.reviewed_by, c.approved_by, c.created_at
FROM claims c
JOIN policies p ON p.id = c.policy_id
JOIN policy_holders h ON h.id = p.holder_id;

CREATE VIEW v_claim_steps AS
SELECT r.id, r.claim_id, p.holder_id, r.reviewer AS username, COALESCE(u.full_name, r.reviewer) AS full_name,
       CASE r.action WHEN 'REVIEW' THEN 'UNDER_REVIEW' WHEN 'APPROVE' THEN 'APPROVED' WHEN 'REJECT' THEN 'REJECTED'
                     WHEN 'ESCALATE' THEN 'ESCALATED' WHEN 'SETTLE' THEN 'SETTLED' ELSE r.action END AS action,
       r.comment AS note, r.created_at
FROM claim_reviews r
JOIN claims c ON c.id = r.claim_id
JOIN policies p ON p.id = c.policy_id
LEFT JOIN app_users u ON u.username = r.reviewer;

CREATE VIEW v_claim_documents AS
SELECT d.id, d.claim_id, p.holder_id, d.file_name, d.content_type, d.size_bytes, d.uploaded_at, d.verified
FROM claim_documents d
JOIN claims c ON c.id = d.claim_id
JOIN policies p ON p.id = c.policy_id;

CREATE VIEW v_applications AS
SELECT a.id, a.application_number, a.holder_id, h.full_name AS holder_name, pl.code AS plan_code,
       a.coverage_amount, a.premium, a.applicant_age, a.nominee_name, a.nominee_relation, a.status, a.reason,
       a.decided_by, u.full_name AS decided_by_name, a.created_at
FROM policy_applications a
JOIN policy_holders h ON h.id = a.holder_id
JOIN insurance_plans pl ON pl.id = a.plan_id
LEFT JOIN app_users u ON u.username = a.decided_by;

CREATE VIEW v_payments AS
SELECT y.id, y.receipt_number, y.policy_id, p.holder_id, y.amount, y.paid_at
FROM payments y JOIN policies p ON p.id = y.policy_id;

CREATE VIEW v_audit AS
SELECT a.id, a.username, COALESCE(u.full_name, a.username) AS full_name, a.action, a.entity_name, a.entity_id,
       COALESCE(c.claim_number, p.policy_number, ap.application_number, a.entity_name) AS reference,
       a.details, a.timestamp
FROM audit_trail a
LEFT JOIN app_users u ON u.username = a.username
LEFT JOIN claims c ON a.entity_name = 'Claim' AND c.id = a.entity_id
LEFT JOIN policies p ON a.entity_name = 'Policy' AND p.id = a.entity_id
LEFT JOIN policy_applications ap ON a.entity_name = 'PolicyApplication' AND ap.id = a.entity_id;

-- One line per officer. Time to next step = from the start of the review to the next action on that claim.
CREATE VIEW v_officers AS
SELECT u.username, u.full_name,
       (SELECT count(*) FROM claims c WHERE c.reviewed_by = u.username) AS reviewed,
       (SELECT count(*) FROM claims c WHERE c.reviewed_by = u.username AND c.status IN ('UNDER_REVIEW', 'ESCALATED')) AS open_now,
       (SELECT count(*) FROM claim_reviews r WHERE r.reviewer = u.username AND r.action IN ('APPROVE', 'REJECT', 'ESCALATE')) AS decisions,
       (SELECT round((avg(extract(epoch FROM n.created_at - r.created_at)) / 86400)::numeric, 1)
          FROM claim_reviews r
          JOIN LATERAL (SELECT x.created_at FROM claim_reviews x WHERE x.claim_id = r.claim_id AND x.id > r.id
                        ORDER BY x.id LIMIT 1) n ON true
         WHERE r.reviewer = u.username AND r.action = 'REVIEW') AS average_days
FROM app_users u
WHERE u.role = 'CLAIMS_OFFICER';
