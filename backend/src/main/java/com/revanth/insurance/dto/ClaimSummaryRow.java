package com.revanth.insurance.dto;

import com.revanth.insurance.enums.ClaimStatus;

import java.math.BigDecimal;

/** One line of the claims summary report (filled directly by a JPQL constructor query). */
public record ClaimSummaryRow(ClaimStatus status, String policyType, Long claimCount, BigDecimal totalClaimedAmount) {
}
