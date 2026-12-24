package com.revanth.insurance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ResetPasswordRequest(
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "[0-9]{6}", message = "must be 6 digits") String code,
        @NotBlank @Pattern(regexp = PasswordRule.REGEX, message = PasswordRule.MESSAGE) String newPassword) {
}
