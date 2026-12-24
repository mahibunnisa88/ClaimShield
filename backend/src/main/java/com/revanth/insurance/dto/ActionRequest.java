package com.revanth.insurance.dto;

import jakarta.validation.constraints.Size;

/** Optional comment sent with review / approve / reject / escalate / settle. */
public record ActionRequest(@Size(max = 500) String comment) {
}
