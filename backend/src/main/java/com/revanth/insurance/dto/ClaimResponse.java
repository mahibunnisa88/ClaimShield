package com.revanth.insurance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ClaimResponse(
        Long id,
        String claimNumber,
        Long policyId,
        String policyNumber,
        LocalDate incidentDate,
        BigDecimal claimedAmount,
        String description,
        String status,
        boolean duplicateFlag,
        String reviewedBy,
        String approvedBy,
        LocalDateTime createdAt) {
}
