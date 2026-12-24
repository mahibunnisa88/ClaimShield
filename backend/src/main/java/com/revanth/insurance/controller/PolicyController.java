package com.revanth.insurance.controller;

import com.revanth.insurance.dto.PolicyHolderRequest;
import com.revanth.insurance.dto.PolicyHolderResponse;
import com.revanth.insurance.dto.PolicyRequest;
import com.revanth.insurance.dto.PolicyResponse;
import com.revanth.insurance.security.CurrentUser;
import com.revanth.insurance.service.PolicyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PolicyController {

    private final PolicyService policyService;

    public PolicyController(PolicyService policyService) {
        this.policyService = policyService;
    }

    @PostMapping("/policy-holders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public PolicyHolderResponse createHolder(@Valid @RequestBody PolicyHolderRequest request) {
        return policyService.createHolder(request, CurrentUser.username());
    }

    @GetMapping("/policy-holders/{id}")
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER','AUDITOR')")
    public PolicyHolderResponse getHolder(@PathVariable Long id) {
        return policyService.getHolder(id);
    }

    @PostMapping("/policies")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public PolicyResponse issuePolicy(@Valid @RequestBody PolicyRequest request) {
        return policyService.issuePolicy(request, CurrentUser.username());
    }

    /** One more year of cover. A customer can renew only their own policy. */
    @PostMapping("/policies/{id}/renew")
    @PreAuthorize("hasRole('POLICY_HOLDER')")
    public PolicyResponse renew(@PathVariable Long id) {
        return policyService.renew(id, CurrentUser.username());
    }

    /** Policy holders can read only their own policies (checked in the service). */
    @GetMapping("/policies/{id}")
    public PolicyResponse getPolicy(@PathVariable Long id) {
        return policyService.getPolicy(id);
    }
}
