package com.revanth.insurance.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Pattern(regexp = "[0-9]{10}", message = "must be 10 digits") String phone,
        @NotNull @PastOrPresent LocalDate dateOfBirth,
        @NotBlank @Size(max = 255) String address,
        @NotBlank @Pattern(regexp = PasswordRule.REGEX, message = PasswordRule.MESSAGE) String password) {
}
