package com.revanth.insurance.controller;

import com.revanth.insurance.dto.OfficerView;
import com.revanth.insurance.dto.PaymentView;
import com.revanth.insurance.dto.PolicyHolderResponse;
import com.revanth.insurance.dto.PolicyView;
import com.revanth.insurance.service.QueryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Lists used by the dashboards. */
@RestController
@RequestMapping("/api/v1")
public class RecordsController {

    private final QueryService queryService;

    public RecordsController(QueryService queryService) {
        this.queryService = queryService;
    }

    /** A customer gets their own policies; staff get all of them. */
    @GetMapping("/policies")
    public List<PolicyView> policies() {
        return queryService.policies();
    }

    @GetMapping("/payments")
    @PreAuthorize("hasRole('POLICY_HOLDER')")
    public List<PaymentView> payments() {
        return queryService.payments();
    }

    @GetMapping("/policy-holders")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','AUDITOR')")
    public List<PolicyHolderResponse> customers() {
        return queryService.customers();
    }

    @GetMapping("/officers")
    @PreAuthorize("hasRole('CLAIMS_MANAGER')")
    public List<OfficerView> officers() {
        return queryService.officers();
    }
}
