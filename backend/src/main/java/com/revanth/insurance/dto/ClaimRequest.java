package com.revanth.insurance.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ClaimRequest(
        @NotNull Long policyId,
        @NotNull @PastOrPresent LocalDate incidentDate,
        @NotNull @DecimalMin("1.00") @Digits(integer = 13, fraction = 2) BigDecimal claimedAmount,
        @NotBlank @Size(max = 1000) String description) {
}
