package com.revanth.insurance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PolicyResponse(
        Long id,
        String policyNumber,
        Long holderId,
        String holderName,
        String policyType,
        String planCode,
        BigDecimal coverageAmount,
        BigDecimal remainingCoverage,
        BigDecimal premium,
        LocalDate startDate,
        LocalDate endDate,
        String status) {
}
