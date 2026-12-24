package com.revanth.insurance.service;

import com.revanth.insurance.entity.Claim;
import com.revanth.insurance.enums.ClaimStatus;
import com.revanth.insurance.exception.InvalidStatusTransitionException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClaimStatusTest {

    @Test
    void allowedTransitions() {
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.UNDER_REVIEW)).isTrue();
        assertThat(ClaimStatus.UNDER_REVIEW.canMoveTo(ClaimStatus.APPROVED)).isTrue();
        assertThat(ClaimStatus.UNDER_REVIEW.canMoveTo(ClaimStatus.ESCALATED)).isTrue();
        assertThat(ClaimStatus.ESCALATED.canMoveTo(ClaimStatus.APPROVED)).isTrue();
        assertThat(ClaimStatus.APPROVED.canMoveTo(ClaimStatus.SETTLED)).isTrue();
    }

    @Test
    void blockedTransitions() {
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.APPROVED)).isFalse();
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.SETTLED)).isFalse();
        assertThat(ClaimStatus.REJECTED.canMoveTo(ClaimStatus.APPROVED)).isFalse();
        assertThat(ClaimStatus.SETTLED.canMoveTo(ClaimStatus.UNDER_REVIEW)).isFalse();
    }

    @Test
    void claimMoveToThrowsOnInvalidTransition() {
        Claim claim = new Claim();
        claim.setStatus(ClaimStatus.SUBMITTED);
        assertThatThrownBy(() -> claim.moveTo(ClaimStatus.SETTLED))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.SUBMITTED);
    }
}
