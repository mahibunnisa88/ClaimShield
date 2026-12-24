package com.revanth.insurance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PolicyHolderRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{8,20}", message = "must be 8-20 letters or digits") String nationalId,
        @NotBlank @Pattern(regexp = "[0-9]{10}", message = "must be 10 digits") String phone) {
}
