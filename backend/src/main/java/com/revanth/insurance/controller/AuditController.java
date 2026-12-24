package com.revanth.insurance.controller;

import com.revanth.insurance.dto.AuditView;
import com.revanth.insurance.service.QueryService;
import com.revanth.insurance.dto.AuditTrailResponse;
import com.revanth.insurance.dto.ClaimHistoryEntry;
import com.revanth.insurance.service.AuditService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/audit")
@PreAuthorize("hasAnyRole('AUDITOR','CLAIMS_MANAGER')")
public class AuditController {

    private final AuditService auditService;
    private final QueryService queryService;

    public AuditController(AuditService auditService, QueryService queryService) {
        this.auditService = auditService;
        this.queryService = queryService;
    }

    /** The latest 500 actions on any record. */
    @GetMapping
    public List<AuditView> latest() {
        return queryService.audit();
    }

    /** Business actions on a claim, including denied attempts. */
    @GetMapping("/claims/{id}/trail")
    public List<AuditTrailResponse> claimTrail(@PathVariable Long id) {
        return auditService.trailFor("Claim", id);
    }

    /** Record-level change history from Hibernate Envers (who changed it and when). */
    @GetMapping("/claims/{id}/history")
    public List<ClaimHistoryEntry> claimHistory(@PathVariable Long id) {
        return auditService.claimHistory(id);
    }
}
