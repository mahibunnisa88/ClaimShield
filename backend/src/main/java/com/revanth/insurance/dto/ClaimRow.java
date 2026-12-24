package com.revanth.insurance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** One row of the v_claims view. */
public record ClaimRow(Long id, String claimNumber, Long policyId, Long holderId, String holderName,
                       LocalDate incidentDate, BigDecimal claimedAmount, String description, String status,
                       Boolean duplicateFlag, String reviewedBy, String approvedBy, LocalDateTime createdAt) {
}
