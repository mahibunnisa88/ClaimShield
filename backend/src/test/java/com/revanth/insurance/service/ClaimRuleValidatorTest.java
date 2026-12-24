package com.revanth.insurance.service;

import com.revanth.insurance.entity.Policy;
import com.revanth.insurance.enums.ClaimStatus;
import com.revanth.insurance.enums.PolicyStatus;
import com.revanth.insurance.repository.ClaimRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** One test group per automatic claim rule. */
@ExtendWith(MockitoExtension.class)
class ClaimRuleValidatorTest {

    @Mock
    private ClaimRepository claimRepository;

    private ClaimRuleValidator validator;
    private Policy policy;

    @BeforeEach
    void setUp() {
        validator = new ClaimRuleValidator(claimRepository);
        policy = new Policy();
        policy.setId(1L);
        policy.setPolicyNumber("POL-TEST");
        policy.setStatus(PolicyStatus.ACTIVE);
        policy.setStartDate(LocalDate.of(2026, 1, 1));
        policy.setEndDate(LocalDate.of(2026, 12, 31));
        policy.setRemainingCoverage(new BigDecimal("100000.00"));
    }

    // ---- Rule 1: policy active on incident date ----

    @Test
    void activeOnDateInsideRange() {
        assertThat(validator.isPolicyActiveOn(policy, LocalDate.of(2026, 6, 1))).isTrue();
        assertThat(validator.isPolicyActiveOn(policy, LocalDate.of(2026, 1, 1))).isTrue();   // first day
        assertThat(validator.isPolicyActiveOn(policy, LocalDate.of(2026, 12, 31))).isTrue(); // last day
    }

    @Test
    void notActiveBeforeStartOrAfterEnd() {
        assertThat(validator.isPolicyActiveOn(policy, LocalDate.of(2025, 12, 31))).isFalse();
        assertThat(validator.isPolicyActiveOn(policy, LocalDate.of(2027, 1, 1))).isFalse();
    }

    @Test
    void cancelledPolicyIsNeverActive() {
        policy.setStatus(PolicyStatus.CANCELLED);
        assertThat(validator.isPolicyActiveOn(policy, LocalDate.of(2026, 6, 1))).isFalse();
    }

    // ---- Rule 2: remaining coverage ----

    @Test
    void amountWithinCoverage() {
        assertThat(validator.isWithinRemainingCoverage(policy, new BigDecimal("30000"))).isTrue();
        assertThat(validator.isWithinRemainingCoverage(policy, new BigDecimal("100000.00"))).isTrue();
    }

    @Test
    void amountAboveCoverage() {
        assertThat(validator.isWithinRemainingCoverage(policy, new BigDecimal("100000.01"))).isFalse();
    }

    // ---- Rule 3: duplicate detection ----

    @Test
    void duplicateWhenClaimExistsForSameIncident() {
        LocalDate date = LocalDate.of(2026, 6, 1);
        when(claimRepository.existsByPolicyIdAndIncidentDateAndStatusNot(1L, date, ClaimStatus.REJECTED))
                .thenReturn(true);
        assertThat(validator.isDuplicate(policy, date)).isTrue();
    }

    @Test
    void notDuplicateForNewIncident() {
        LocalDate date = LocalDate.of(2026, 6, 2);
        when(claimRepository.existsByPolicyIdAndIncidentDateAndStatusNot(1L, date, ClaimStatus.REJECTED))
                .thenReturn(false);
        assertThat(validator.isDuplicate(policy, date)).isFalse();
    }

    // ---- validate(): combines the blocking rules ----

    @Test
    void validClaimHasNoViolations() {
        List<String> violations = validator.validate(policy, LocalDate.of(2026, 6, 1), new BigDecimal("30000"));
        assertThat(violations).isEmpty();
    }

    @Test
    void reportsEveryBrokenRule() {
        List<String> violations = validator.validate(policy, LocalDate.of(2027, 2, 1), new BigDecimal("200000"));
        assertThat(violations).hasSize(2);
        assertThat(violations.get(0)).startsWith("POLICY_NOT_ACTIVE");
        assertThat(violations.get(1)).startsWith("COVERAGE_EXCEEDED");
    }
}
