package com.revanth.insurance.enums;

import java.util.Map;
import java.util.Set;

/**
 * Claim workflow. Each status lists the statuses it is allowed to move to.
 *
 * SUBMITTED    -> UNDER_REVIEW, REJECTED
 * UNDER_REVIEW -> APPROVED, REJECTED, ESCALATED
 * ESCALATED    -> APPROVED, REJECTED
 * APPROVED     -> SETTLED
 * REJECTED, SETTLED -> (final)
 */
public enum ClaimStatus {
    SUBMITTED,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    SETTLED,
    ESCALATED;

    private static final Map<ClaimStatus, Set<ClaimStatus>> ALLOWED = Map.of(
            SUBMITTED, Set.of(UNDER_REVIEW, REJECTED),
            UNDER_REVIEW, Set.of(APPROVED, REJECTED, ESCALATED),
            ESCALATED, Set.of(APPROVED, REJECTED),
            APPROVED, Set.of(SETTLED),
            REJECTED, Set.of(),
            SETTLED, Set.of()
    );

    public boolean canMoveTo(ClaimStatus next) {
        return ALLOWED.get(this).contains(next);
    }
}
