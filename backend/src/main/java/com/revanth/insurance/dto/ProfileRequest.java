package com.revanth.insurance.dto;

import jakarta.validation.constraints.*;

/** Leave phone or nationalId empty to keep the saved value. */
public record ProfileRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Email @Size(max = 120) String email,
        @Pattern(regexp = "^$|[0-9]{10}", message = "must be 10 digits") String phone,
        @Pattern(regexp = "^$|[A-Za-z0-9]{8,20}", message = "must be 8-20 letters or digits") String nationalId,
        @Size(max = 255) String address) {
}
