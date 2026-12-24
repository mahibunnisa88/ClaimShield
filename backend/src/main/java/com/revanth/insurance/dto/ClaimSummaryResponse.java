package com.revanth.insurance.dto;

import java.math.BigDecimal;
import java.util.List;

public record ClaimSummaryResponse(List<ClaimSummaryRow> rows, long totalClaims, BigDecimal totalClaimedAmount) {
}
