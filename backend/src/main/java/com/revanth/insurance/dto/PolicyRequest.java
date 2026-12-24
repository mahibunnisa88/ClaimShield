package com.revanth.insurance.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PolicyRequest(
        @NotNull Long holderId,
        @NotBlank String policyType,
        @NotNull @DecimalMin("1.00") @Digits(integer = 13, fraction = 2) BigDecimal coverageAmount,
        @NotNull @DecimalMin("1.00") @Digits(integer = 13, fraction = 2) BigDecimal premium,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        /* optional product code, for example motor-shield */
        String planCode) {
}
