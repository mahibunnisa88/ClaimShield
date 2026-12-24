package com.revanth.insurance.controller;

import com.revanth.insurance.dto.ClaimSummaryResponse;
import com.revanth.insurance.service.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** Count and total claimed amount, grouped by claim status and policy type. */
    @GetMapping("/claims-summary")
    @PreAuthorize("hasAnyRole('AUDITOR','CLAIMS_MANAGER')")
    public ClaimSummaryResponse claimsSummary() {
        return reportService.claimsSummary();
    }
}
