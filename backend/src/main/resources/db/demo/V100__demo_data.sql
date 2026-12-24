-- Demo accounts and records. Loaded only when the demo location is switched on (see application.yml).
-- Password for every account: Password@123
INSERT INTO policy_holders (full_name, email, national_id, phone, address, date_of_birth) VALUES
('Ravi Kumar', 'ravi@example.com', 'ABCDE1234F', '9876543210', 'Banjara Hills, Hyderabad', '1990-04-12'),
('Priya Sharma', 'priya@example.com', 'PQRST5678K', '9123456780', 'Kothrud, Pune', '1993-09-30');

INSERT INTO app_users (username, full_name, email, phone, role, password, policy_holder_id) VALUES
('holder1',  'Ravi Kumar',   'ravi@example.com',     '9876543210', 'POLICY_HOLDER',  '$2a$10$jJGUh5jXSWXfecxh95pSLeVo7wsTN4wUGIq3MisbiiI/1SrhBMbMu', (SELECT id FROM policy_holders WHERE email = 'ravi@example.com')),
('holder2',  'Priya Sharma', 'priya@example.com',    '9123456780', 'POLICY_HOLDER',  '$2a$10$jJGUh5jXSWXfecxh95pSLeVo7wsTN4wUGIq3MisbiiI/1SrhBMbMu', (SELECT id FROM policy_holders WHERE email = 'priya@example.com')),
('officer1', 'Anil Reddy',   'officer1@example.com', '9000000001', 'CLAIMS_OFFICER', '$2a$10$jJGUh5jXSWXfecxh95pSLeVo7wsTN4wUGIq3MisbiiI/1SrhBMbMu', NULL),
('officer2', 'Meera Joshi',  'officer2@example.com', '9000000002', 'CLAIMS_OFFICER', '$2a$10$jJGUh5jXSWXfecxh95pSLeVo7wsTN4wUGIq3MisbiiI/1SrhBMbMu', NULL),
('manager1', 'Kavitha Rao',  'manager1@example.com', '9000000003', 'CLAIMS_MANAGER', '$2a$10$jJGUh5jXSWXfecxh95pSLeVo7wsTN4wUGIq3MisbiiI/1SrhBMbMu', NULL),
('auditor1', 'Suresh Iyer',  'auditor1@example.com', '9000000004', 'AUDITOR',        '$2a$10$jJGUh5jXSWXfecxh95pSLeVo7wsTN4wUGIq3MisbiiI/1SrhBMbMu', NULL);

INSERT INTO policies (policy_number, holder_id, policy_type_id, plan_id, coverage_amount, remaining_coverage, premium, start_date, end_date, status)
SELECT v.num, h.id, p.policy_type_id, p.id, p.coverage_amount, p.coverage_amount - v.used, p.premium,
       current_date - v.ago, current_date - v.ago + 365, CASE WHEN v.ago > 365 THEN 'EXPIRED' ELSE 'ACTIVE' END
FROM (VALUES ('POL-2026-000104', 'ravi@example.com',  'motor-shield',         200, 18000),
             ('POL-2026-000118', 'ravi@example.com',  'family-health-secure', 320, 0),
             ('POL-2025-000067', 'ravi@example.com',  'travel-world',         500, 0),
             ('POL-2026-000121', 'priya@example.com', 'health-care-plus',     150, 0),
             ('POL-2026-000133', 'priya@example.com', 'home-protect',          90, 0)) AS v (num, email, plan, ago, used)
JOIN policy_holders h ON h.email = v.email
JOIN insurance_plans p ON p.code = v.plan;

INSERT INTO payments (receipt_number, policy_id, amount, paid_at)
SELECT 'PAY-' || substr(policy_number, 5), id, premium, start_date + time '10:15' FROM policies;

-- Triggers would send a notification for each old record, so they are off while the history is loaded.
ALTER TABLE claims DISABLE TRIGGER trg_claim_notify;
ALTER TABLE policy_applications DISABLE TRIGGER trg_application_notify;

INSERT INTO claims (claim_number, policy_id, incident_date, claimed_amount, description, status, created_by, reviewed_by, approved_by, created_at)
SELECT v.num, p.id, current_date - v.ago - 3, v.amount, v.txt, v.status, v.by, v.rev, v.app, localtimestamp - make_interval(days => v.ago)
FROM (VALUES
 ('CLM-2026-000001', 'POL-2026-000104', 120,  18000, 'Rear bumper and tail lamp damaged in a parking lot.', 'SETTLED', 'holder1', 'officer1', 'officer2'),
 ('CLM-2026-000002', 'POL-2026-000118',   4,  45000, 'Three-day hospital stay for dengue treatment.', 'UNDER_REVIEW', 'holder1', 'officer1', NULL),
 ('CLM-2026-000003', 'POL-2026-000121',   9, 200000, 'Knee surgery and follow-up physiotherapy.', 'ESCALATED', 'holder2', 'officer1', NULL),
 ('CLM-2026-000004', 'POL-2026-000133',   1,  30000, 'Water damage to the kitchen ceiling after heavy rain.', 'SUBMITTED', 'holder2', NULL, NULL),
 ('CLM-2026-000005', 'POL-2026-000121',  60,  12500, 'Teeth whitening treatment.', 'REJECTED', 'holder2', 'officer2', NULL),
 ('CLM-2026-000006', 'POL-2026-000104',   2,  72000, 'Front collision at a junction, radiator and bonnet damaged.', 'SUBMITTED', 'holder1', NULL, NULL)
) AS v (num, pol, ago, amount, txt, status, by, rev, app)
JOIN policies p ON p.policy_number = v.pol ORDER BY v.num;

INSERT INTO claim_reviews (claim_id, reviewer, action, comment, created_at)
SELECT c.id, v.who, v.act, v.txt, localtimestamp - make_interval(days => v.ago)
FROM (VALUES
 (1, 1, 'officer1', 'REVIEW',   'Bill matches the damage photos.', 119),
 (2, 1, 'officer2', 'APPROVE',  'Within cover.', 117),
 (3, 1, 'officer2', 'SETTLE',   'Paid to registered account.', 115),
 (4, 5, 'officer2', 'REVIEW',   'Checking the plan exclusions.', 59),
 (5, 5, 'officer1', 'REJECT',   'Cosmetic treatment is not covered.', 58),
 (6, 3, 'officer1', 'REVIEW',   'Documents complete.', 8),
 (7, 3, 'officer1', 'ESCALATE', 'Above the officer limit. I recommend approval.', 7),
 (8, 2, 'officer1', 'REVIEW',   'Checking the hospital bill.', 3)
) AS v (n, claim, who, act, txt, ago)
JOIN claims c ON c.claim_number = 'CLM-2026-00000' || v.claim ORDER BY v.n;

INSERT INTO audit_trail (username, action, entity_name, entity_id, details, timestamp)
SELECT created_by, 'CLAIM_SUBMITTED', 'Claim', id, NULL, created_at FROM claims
UNION ALL
SELECT reviewer, CASE action WHEN 'REVIEW' THEN 'CLAIM_REVIEW_STARTED' WHEN 'APPROVE' THEN 'CLAIM_APPROVED' WHEN 'REJECT' THEN 'CLAIM_REJECTED'
       WHEN 'ESCALATE' THEN 'CLAIM_ESCALATED' ELSE 'CLAIM_SETTLED' END, 'Claim', claim_id, comment, created_at FROM claim_reviews
ORDER BY 6;

INSERT INTO policy_applications (application_number, holder_id, plan_id, coverage_amount, premium, applicant_age, nominee_name, nominee_relation, created_at)
SELECT v.num, h.id, p.id, p.coverage_amount, p.premium, v.age, v.nom, v.rel, localtimestamp - make_interval(days => v.ago)
FROM (VALUES ('APP-2026-000031', 'ravi@example.com',  'home-protect', 36, 'Lakshmi Kumar', 'Parent', 2),
             ('APP-2026-000032', 'priya@example.com', 'motor-shield', 33, 'Arun Sharma',   'Sibling', 1)) AS v (num, email, plan, age, nom, rel, ago)
JOIN policy_holders h ON h.email = v.email JOIN insurance_plans p ON p.code = v.plan ORDER BY v.num;

ALTER TABLE claims ENABLE TRIGGER trg_claim_notify;
ALTER TABLE policy_applications ENABLE TRIGGER trg_application_notify;

INSERT INTO notifications (username, message, link, created_at)
SELECT 'holder1', 'Claim CLM-2026-000002 is now: under review.', 'claim-' || id, localtimestamp - interval '3 days' FROM claims WHERE claim_number = 'CLM-2026-000002'
UNION ALL SELECT 'holder1', 'Your Family Health Secure policy ends in 45 days. You can renew it now.', 'policies', localtimestamp - interval '1 day'
UNION ALL SELECT u, m, 'claim-' || id, localtimestamp - interval '7 days' FROM claims,
  (VALUES ('manager1', 'Claim CLM-2026-000003 needs your decision.'), ('holder2', 'Claim CLM-2026-000003 is now: with a manager.')) AS x (u, m) WHERE claim_number = 'CLM-2026-000003';

WITH f AS (SELECT decode('JVBERi0xLjQKMSAwIG9iajw8L1R5cGUvQ2F0YWxvZy9QYWdlcyAyIDAgUj4+ZW5kb2JqCjIgMCBvYmo8PC9UeXBlL1BhZ2VzL0tpZHNbMyAwIFJdL0NvdW50IDE+PmVuZG9iagozIDAgb2JqPDwvVHlwZS9QYWdlL1BhcmVudCAyIDAgUi9NZWRpYUJveFswIDAgNTk1IDg0Ml0vQ29udGVudHMgNCAwIFIvUmVzb3VyY2VzPDwvRm9udDw8L0YxIDUgMCBSPj4+Pj4+ZW5kb2JqCjQgMCBvYmo8PC9MZW5ndGggMTYxPj5zdHJlYW0KQlQgL0YxIDI0IFRmIDYwIDc2MCBUZCAoR2FyYWdlIGJpbGwpIFRqIC9GMSAxMyBUZiAwIC0zNCBUZCAoUmVhciBidW1wZXIgYW5kIHRhaWwgbGFtcDogUnMgMTgsMDAwKSBUaiAwIC0yMiBUZCAoU2FtcGxlIGRvY3VtZW50IGZvciB0aGUgUmV2YW50aEFzc3VyZSBkZW1vLikgVGogRVQKZW5kc3RyZWFtZW5kb2JqCjUgMCBvYmo8PC9UeXBlL0ZvbnQvU3VidHlwZS9UeXBlMS9CYXNlRm9udC9IZWx2ZXRpY2E+PmVuZG9iagp4cmVmCjAgNgowMDAwMDAwMDAwIDY1NTM1IGYgCjAwMDAwMDAwMDkgMDAwMDAgbiAKMDAwMDAwMDA1MiAwMDAwMCBuIAowMDAwMDAwMTAxIDAwMDAwIG4gCjAwMDAwMDAyMTEgMDAwMDAgbiAKMDAwMDAwMDQxOCAwMDAwMCBuIAp0cmFpbGVyPDwvU2l6ZSA2L1Jvb3QgMSAwIFI+PgpzdGFydHhyZWYKNDc5CiUlRU9G', 'base64') AS bytes),
     d AS (INSERT INTO claim_documents (claim_id, file_name, content_type, size_bytes, uploaded_by, uploaded_at, verified, verified_by)
           SELECT c.id, 'garage-bill.pdf', 'application/pdf', length(f.bytes), 'holder1', localtimestamp - interval '120 days', true, 'officer1' FROM claims c, f WHERE c.claim_number = 'CLM-2026-000001' RETURNING id)
INSERT INTO document_files (document_id, content) SELECT d.id, f.bytes FROM d, f;
WITH f AS (SELECT decode('JVBERi0xLjQKMSAwIG9iajw8L1R5cGUvQ2F0YWxvZy9QYWdlcyAyIDAgUj4+ZW5kb2JqCjIgMCBvYmo8PC9UeXBlL1BhZ2VzL0tpZHNbMyAwIFJdL0NvdW50IDE+PmVuZG9iagozIDAgb2JqPDwvVHlwZS9QYWdlL1BhcmVudCAyIDAgUi9NZWRpYUJveFswIDAgNTk1IDg0Ml0vQ29udGVudHMgNCAwIFIvUmVzb3VyY2VzPDwvRm9udDw8L0YxIDUgMCBSPj4+Pj4+ZW5kb2JqCjQgMCBvYmo8PC9MZW5ndGggMTU5Pj5zdHJlYW0KQlQgL0YxIDI0IFRmIDYwIDc2MCBUZCAoRGlzY2hhcmdlIHN1bW1hcnkpIFRqIC9GMSAxMyBUZiAwIC0zNCBUZCAoRGVuZ3VlIHRyZWF0bWVudCwgdGhyZWUgZGF5cykgVGogMCAtMjIgVGQgKFNhbXBsZSBkb2N1bWVudCBmb3IgdGhlIFJldmFudGhBc3N1cmUgZGVtby4pIFRqIEVUCmVuZHN0cmVhbWVuZG9iago1IDAgb2JqPDwvVHlwZS9Gb250L1N1YnR5cGUvVHlwZTEvQmFzZUZvbnQvSGVsdmV0aWNhPj5lbmRvYmoKeHJlZgowIDYKMDAwMDAwMDAwMCA2NTUzNSBmIAowMDAwMDAwMDA5IDAwMDAwIG4gCjAwMDAwMDAwNTIgMDAwMDAgbiAKMDAwMDAwMDEwMSAwMDAwMCBuIAowMDAwMDAwMjExIDAwMDAwIG4gCjAwMDAwMDA0MTYgMDAwMDAgbiAKdHJhaWxlcjw8L1NpemUgNi9Sb290IDEgMCBSPj4Kc3RhcnR4cmVmCjQ3NwolJUVPRg==', 'base64') AS bytes),
     d AS (INSERT INTO claim_documents (claim_id, file_name, content_type, size_bytes, uploaded_by, uploaded_at, verified, verified_by)
           SELECT c.id, 'discharge-summary.pdf', 'application/pdf', length(f.bytes), 'holder1', localtimestamp - interval '4 days', true, 'officer1' FROM claims c, f WHERE c.claim_number = 'CLM-2026-000002' RETURNING id)
INSERT INTO document_files (document_id, content) SELECT d.id, f.bytes FROM d, f;
WITH f AS (SELECT decode('JVBERi0xLjQKMSAwIG9iajw8L1R5cGUvQ2F0YWxvZy9QYWdlcyAyIDAgUj4+ZW5kb2JqCjIgMCBvYmo8PC9UeXBlL1BhZ2VzL0tpZHNbMyAwIFJdL0NvdW50IDE+PmVuZG9iagozIDAgb2JqPDwvVHlwZS9QYWdlL1BhcmVudCAyIDAgUi9NZWRpYUJveFswIDAgNTk1IDg0Ml0vQ29udGVudHMgNCAwIFIvUmVzb3VyY2VzPDwvRm9udDw8L0YxIDUgMCBSPj4+Pj4+ZW5kb2JqCjQgMCBvYmo8PC9MZW5ndGggMTQzPj5zdHJlYW0KQlQgL0YxIDI0IFRmIDYwIDc2MCBUZCAoSG9zcGl0YWwgYmlsbCkgVGogL0YxIDEzIFRmIDAgLTM0IFRkIChUb3RhbDogUnMgNDUsMDAwKSBUaiAwIC0yMiBUZCAoU2FtcGxlIGRvY3VtZW50IGZvciB0aGUgUmV2YW50aEFzc3VyZSBkZW1vLikgVGogRVQKZW5kc3RyZWFtZW5kb2JqCjUgMCBvYmo8PC9UeXBlL0ZvbnQvU3VidHlwZS9UeXBlMS9CYXNlRm9udC9IZWx2ZXRpY2E+PmVuZG9iagp4cmVmCjAgNgowMDAwMDAwMDAwIDY1NTM1IGYgCjAwMDAwMDAwMDkgMDAwMDAgbiAKMDAwMDAwMDA1MiAwMDAwMCBuIAowMDAwMDAwMTAxIDAwMDAwIG4gCjAwMDAwMDAyMTEgMDAwMDAgbiAKMDAwMDAwMDQwMCAwMDAwMCBuIAp0cmFpbGVyPDwvU2l6ZSA2L1Jvb3QgMSAwIFI+PgpzdGFydHhyZWYKNDYxCiUlRU9G', 'base64') AS bytes),
     d AS (INSERT INTO claim_documents (claim_id, file_name, content_type, size_bytes, uploaded_by, uploaded_at, verified, verified_by)
           SELECT c.id, 'hospital-bill.pdf', 'application/pdf', length(f.bytes), 'holder1', localtimestamp - interval '4 days', false, NULL FROM claims c, f WHERE c.claim_number = 'CLM-2026-000002' RETURNING id)
INSERT INTO document_files (document_id, content) SELECT d.id, f.bytes FROM d, f;
WITH f AS (SELECT decode('JVBERi0xLjQKMSAwIG9iajw8L1R5cGUvQ2F0YWxvZy9QYWdlcyAyIDAgUj4+ZW5kb2JqCjIgMCBvYmo8PC9UeXBlL1BhZ2VzL0tpZHNbMyAwIFJdL0NvdW50IDE+PmVuZG9iagozIDAgb2JqPDwvVHlwZS9QYWdlL1BhcmVudCAyIDAgUi9NZWRpYUJveFswIDAgNTk1IDg0Ml0vQ29udGVudHMgNCAwIFIvUmVzb3VyY2VzPDwvRm9udDw8L0YxIDUgMCBSPj4+Pj4+ZW5kb2JqCjQgMCBvYmo8PC9MZW5ndGggMTU1Pj5zdHJlYW0KQlQgL0YxIDI0IFRmIDYwIDc2MCBUZCAoU3VyZ2VyeSBlc3RpbWF0ZSkgVGogL0YxIDEzIFRmIDAgLTM0IFRkIChLbmVlIHN1cmdlcnk6IFJzIDIsMDAsMDAwKSBUaiAwIC0yMiBUZCAoU2FtcGxlIGRvY3VtZW50IGZvciB0aGUgUmV2YW50aEFzc3VyZSBkZW1vLikgVGogRVQKZW5kc3RyZWFtZW5kb2JqCjUgMCBvYmo8PC9UeXBlL0ZvbnQvU3VidHlwZS9UeXBlMS9CYXNlRm9udC9IZWx2ZXRpY2E+PmVuZG9iagp4cmVmCjAgNgowMDAwMDAwMDAwIDY1NTM1IGYgCjAwMDAwMDAwMDkgMDAwMDAgbiAKMDAwMDAwMDA1MiAwMDAwMCBuIAowMDAwMDAwMTAxIDAwMDAwIG4gCjAwMDAwMDAyMTEgMDAwMDAgbiAKMDAwMDAwMDQxMiAwMDAwMCBuIAp0cmFpbGVyPDwvU2l6ZSA2L1Jvb3QgMSAwIFI+PgpzdGFydHhyZWYKNDczCiUlRU9G', 'base64') AS bytes),
     d AS (INSERT INTO claim_documents (claim_id, file_name, content_type, size_bytes, uploaded_by, uploaded_at, verified, verified_by)
           SELECT c.id, 'surgery-estimate.pdf', 'application/pdf', length(f.bytes), 'holder2', localtimestamp - interval '9 days', true, 'officer1' FROM claims c, f WHERE c.claim_number = 'CLM-2026-000003' RETURNING id)
INSERT INTO document_files (document_id, content) SELECT d.id, f.bytes FROM d, f;
WITH f AS (SELECT decode('JVBERi0xLjQKMSAwIG9iajw8L1R5cGUvQ2F0YWxvZy9QYWdlcyAyIDAgUj4+ZW5kb2JqCjIgMCBvYmo8PC9UeXBlL1BhZ2VzL0tpZHNbMyAwIFJdL0NvdW50IDE+PmVuZG9iagozIDAgb2JqPDwvVHlwZS9QYWdlL1BhcmVudCAyIDAgUi9NZWRpYUJveFswIDAgNTk1IDg0Ml0vQ29udGVudHMgNCAwIFIvUmVzb3VyY2VzPDwvRm9udDw8L0YxIDUgMCBSPj4+Pj4+ZW5kb2JqCjQgMCBvYmo8PC9MZW5ndGggMTYzPj5zdHJlYW0KQlQgL0YxIDI0IFRmIDYwIDc2MCBUZCAoUGx1bWJlciByZXBvcnQpIFRqIC9GMSAxMyBUZiAwIC0zNCBUZCAoV2F0ZXIgZGFtYWdlIHRvIHRoZSBraXRjaGVuIGNlaWxpbmcpIFRqIDAgLTIyIFRkIChTYW1wbGUgZG9jdW1lbnQgZm9yIHRoZSBSZXZhbnRoQXNzdXJlIGRlbW8uKSBUaiBFVAplbmRzdHJlYW1lbmRvYmoKNSAwIG9iajw8L1R5cGUvRm9udC9TdWJ0eXBlL1R5cGUxL0Jhc2VGb250L0hlbHZldGljYT4+ZW5kb2JqCnhyZWYKMCA2CjAwMDAwMDAwMDAgNjU1MzUgZiAKMDAwMDAwMDAwOSAwMDAwMCBuIAowMDAwMDAwMDUyIDAwMDAwIG4gCjAwMDAwMDAxMDEgMDAwMDAgbiAKMDAwMDAwMDIxMSAwMDAwMCBuIAowMDAwMDAwNDIwIDAwMDAwIG4gCnRyYWlsZXI8PC9TaXplIDYvUm9vdCAxIDAgUj4+CnN0YXJ0eHJlZgo0ODEKJSVFT0Y=', 'base64') AS bytes),
     d AS (INSERT INTO claim_documents (claim_id, file_name, content_type, size_bytes, uploaded_by, uploaded_at, verified, verified_by)
           SELECT c.id, 'plumber-report.pdf', 'application/pdf', length(f.bytes), 'holder2', localtimestamp - interval '1 days', false, NULL FROM claims c, f WHERE c.claim_number = 'CLM-2026-000004' RETURNING id)
INSERT INTO document_files (document_id, content) SELECT d.id, f.bytes FROM d, f;
WITH f AS (SELECT decode('JVBERi0xLjQKMSAwIG9iajw8L1R5cGUvQ2F0YWxvZy9QYWdlcyAyIDAgUj4+ZW5kb2JqCjIgMCBvYmo8PC9UeXBlL1BhZ2VzL0tpZHNbMyAwIFJdL0NvdW50IDE+PmVuZG9iagozIDAgb2JqPDwvVHlwZS9QYWdlL1BhcmVudCAyIDAgUi9NZWRpYUJveFswIDAgNTk1IDg0Ml0vQ29udGVudHMgNCAwIFIvUmVzb3VyY2VzPDwvRm9udDw8L0YxIDUgMCBSPj4+Pj4+ZW5kb2JqCjQgMCBvYmo8PC9MZW5ndGggMTU2Pj5zdHJlYW0KQlQgL0YxIDI0IFRmIDYwIDc2MCBUZCAoUG9saWNlIHJlcG9ydCkgVGogL0YxIDEzIFRmIDAgLTM0IFRkIChGcm9udCBjb2xsaXNpb24gYXQgYSBqdW5jdGlvbikgVGogMCAtMjIgVGQgKFNhbXBsZSBkb2N1bWVudCBmb3IgdGhlIFJldmFudGhBc3N1cmUgZGVtby4pIFRqIEVUCmVuZHN0cmVhbWVuZG9iago1IDAgb2JqPDwvVHlwZS9Gb250L1N1YnR5cGUvVHlwZTEvQmFzZUZvbnQvSGVsdmV0aWNhPj5lbmRvYmoKeHJlZgowIDYKMDAwMDAwMDAwMCA2NTUzNSBmIAowMDAwMDAwMDA5IDAwMDAwIG4gCjAwMDAwMDAwNTIgMDAwMDAgbiAKMDAwMDAwMDEwMSAwMDAwMCBuIAowMDAwMDAwMjExIDAwMDAwIG4gCjAwMDAwMDA0MTMgMDAwMDAgbiAKdHJhaWxlcjw8L1NpemUgNi9Sb290IDEgMCBSPj4Kc3RhcnR4cmVmCjQ3NAolJUVPRg==', 'base64') AS bytes),
     d AS (INSERT INTO claim_documents (claim_id, file_name, content_type, size_bytes, uploaded_by, uploaded_at, verified, verified_by)
           SELECT c.id, 'police-report.pdf', 'application/pdf', length(f.bytes), 'holder1', localtimestamp - interval '2 days', false, NULL FROM claims c, f WHERE c.claim_number = 'CLM-2026-000006' RETURNING id)
INSERT INTO document_files (document_id, content) SELECT d.id, f.bytes FROM d, f;
