package com.revanth.insurance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Used where a reason is required. */
public record ReasonRequest(@NotBlank(message = "Write a reason") @Size(max = 500) String comment) {
}
