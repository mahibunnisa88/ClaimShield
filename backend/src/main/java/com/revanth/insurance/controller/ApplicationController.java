package com.revanth.insurance.controller;

import com.revanth.insurance.dto.ApplicationRequest;
import com.revanth.insurance.dto.ApplicationView;
import com.revanth.insurance.dto.ReasonRequest;
import com.revanth.insurance.security.CurrentUser;
import com.revanth.insurance.service.PolicyApplicationService;
import com.revanth.insurance.service.QueryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

    private final PolicyApplicationService applicationService;
    private final QueryService queryService;

    public ApplicationController(PolicyApplicationService applicationService, QueryService queryService) {
        this.applicationService = applicationService;
        this.queryService = queryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('POLICY_HOLDER','CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public List<ApplicationView> list() {
        return queryService.applications();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('POLICY_HOLDER')")
    public Map<String, String> submit(@Valid @RequestBody ApplicationRequest request) {
        return Map.of("applicationNumber", applicationService.submit(request, CurrentUser.username()));
    }

    /** Approving issues the policy. */
    @PostMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public void approve(@PathVariable Long id, @Valid @RequestBody ReasonRequest body) {
        applicationService.approve(id, CurrentUser.username(), body.comment());
    }

    @PostMapping("/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('CLAIMS_OFFICER','CLAIMS_MANAGER')")
    public void reject(@PathVariable Long id, @Valid @RequestBody ReasonRequest body) {
        applicationService.reject(id, CurrentUser.username(), body.comment());
    }
}
