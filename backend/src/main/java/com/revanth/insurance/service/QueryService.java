package com.revanth.insurance.service;

import com.revanth.insurance.dto.*;
import com.revanth.insurance.util.MaskingUtil;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Lists shown on the screens, read from the database views.
 * A customer gets only their own rows; staff get all rows.
 */
@Service
@Transactional(readOnly = true)
public class QueryService {

    private static final String SCOPE = " where (cast(? as bigint) is null or holder_id = cast(? as bigint)) order by ";

    private final JdbcTemplate jdbc;
    private final AccessGuard accessGuard;

    public QueryService(JdbcTemplate jdbc, AccessGuard accessGuard) {
        this.jdbc = jdbc;
        this.accessGuard = accessGuard;
    }

    public List<PolicyView> policies() {
        return scoped("v_policies", "id desc", PolicyView.class);
    }

    public List<ApplicationView> applications() {
        return scoped("v_applications", "id desc", ApplicationView.class);
    }

    public List<PaymentView> payments() {
        return scoped("v_payments", "paid_at desc, id desc", PaymentView.class);
    }

    public List<ClaimView> claims() {
        Map<Long, List<ClaimStep>> steps = scoped("v_claim_steps", "id", ClaimStep.class).stream()
                .collect(Collectors.groupingBy(ClaimStep::claimId));
        Map<Long, List<ClaimDocumentView>> documents =
                scoped("v_claim_documents", "id", ClaimDocumentView.class).stream()
                        .collect(Collectors.groupingBy(ClaimDocumentView::claimId));
        return scoped("v_claims", "id desc", ClaimRow.class).stream()
                .map(c -> new ClaimView(c, steps.getOrDefault(c.id(), List.of()),
                        documents.getOrDefault(c.id(), List.of())))
                .toList();
    }

    public List<PolicyHolderResponse> customers() {
        return jdbc.query("select id, full_name, email, national_id, phone from policy_holders order by full_name",
                (rs, n) -> new PolicyHolderResponse(rs.getLong("id"), rs.getString("full_name"), rs.getString("email"),
                        MaskingUtil.mask(rs.getString("national_id")), MaskingUtil.mask(rs.getString("phone"))));
    }

    public List<OfficerView> officers() {
        return jdbc.query("select * from v_officers order by full_name", new DataClassRowMapper<>(OfficerView.class));
    }

    public List<AuditView> audit() {
        return jdbc.query("select * from v_audit order by timestamp desc, id desc limit 500",
                new DataClassRowMapper<>(AuditView.class));
    }

    private <T> List<T> scoped(String view, String order, Class<T> type) {
        Long holder = accessGuard.holderScope();
        return jdbc.query("select * from " + view + SCOPE + order, new DataClassRowMapper<>(type), holder, holder);
    }
}
