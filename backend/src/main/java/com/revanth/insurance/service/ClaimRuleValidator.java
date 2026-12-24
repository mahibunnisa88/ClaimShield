package com.revanth.insurance.service;

import com.revanth.insurance.entity.Policy;
import com.revanth.insurance.enums.ClaimStatus;
import com.revanth.insurance.enums.PolicyStatus;
import com.revanth.insurance.repository.ClaimRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Automatic claim rules. Each rule is a small method so it can be unit tested on its own.
 *  1. Policy must be active on the incident date (not cancelled, date inside start..end).
 *  2. Claimed amount must not exceed remaining coverage.
 *  3. A second claim for the same policy + incident date is flagged as a duplicate (not blocked).
 */
@Component
public class ClaimRuleValidator {

    private final ClaimRepository claimRepository;

    public ClaimRuleValidator(ClaimRepository claimRepository) {
        this.claimRepository = claimRepository;
    }

    /** Returns the list of broken rules. Empty list = claim is valid. */
    public List<String> validate(Policy policy, LocalDate incidentDate, BigDecimal claimedAmount) {
        List<String> violations = new ArrayList<>();
        if (!isPolicyActiveOn(policy, incidentDate)) {
            violations.add("POLICY_NOT_ACTIVE: policy " + policy.getPolicyNumber()
                    + " is not active on incident date " + incidentDate);
        }
        if (!isWithinRemainingCoverage(policy, claimedAmount)) {
            violations.add("COVERAGE_EXCEEDED: claimed amount " + claimedAmount
                    + " exceeds remaining coverage " + policy.getRemainingCoverage());
        }
        return violations;
    }

    public boolean isPolicyActiveOn(Policy policy, LocalDate incidentDate) {
        return policy.getStatus() != PolicyStatus.CANCELLED
                && !incidentDate.isBefore(policy.getStartDate())
                && !incidentDate.isAfter(policy.getEndDate());
    }

    public boolean isWithinRemainingCoverage(Policy policy, BigDecimal claimedAmount) {
        return claimedAmount.compareTo(policy.getRemainingCoverage()) <= 0;
    }

    public boolean isDuplicate(Policy policy, LocalDate incidentDate) {
        return claimRepository.existsByPolicyIdAndIncidentDateAndStatusNot(
                policy.getId(), incidentDate, ClaimStatus.REJECTED);
    }
}
