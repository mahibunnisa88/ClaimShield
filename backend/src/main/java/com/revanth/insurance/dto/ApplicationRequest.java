package com.revanth.insurance.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ApplicationRequest(
        @NotBlank String planCode,
        @NotNull @DecimalMin("1.00") @Digits(integer = 13, fraction = 2) BigDecimal coverageAmount,
        @NotNull @Min(1) @Max(120) Integer age,
        @NotBlank @Size(max = 100) String nomineeName,
        @NotBlank @Size(max = 30) String nomineeRelation) {
}
