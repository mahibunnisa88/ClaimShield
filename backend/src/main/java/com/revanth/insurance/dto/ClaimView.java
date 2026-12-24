package com.revanth.insurance.dto;

import java.util.List;

/** A claim with everything its screen shows. */
public record ClaimView(ClaimRow claim, List<ClaimStep> steps, List<ClaimDocumentView> documents) {
}
