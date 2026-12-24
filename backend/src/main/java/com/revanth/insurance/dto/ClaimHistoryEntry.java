package com.revanth.insurance.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One Envers revision of a claim: who changed it, when, and what the status became. */
public record ClaimHistoryEntry(int revision, String changedBy, LocalDateTime changedAt,
                                String revisionType, String status, BigDecimal claimedAmount) {
}
