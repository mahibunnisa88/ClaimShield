package com.revanth.insurance.service;

import com.revanth.insurance.dto.ClaimResponse;
import com.revanth.insurance.dto.DtoMapper;
import com.revanth.insurance.entity.Claim;
import com.revanth.insurance.entity.ClaimReview;
import com.revanth.insurance.entity.Policy;
import com.revanth.insurance.enums.ClaimStatus;
import com.revanth.insurance.enums.ReviewAction;
import com.revanth.insurance.exception.ApprovalDeniedException;
import com.revanth.insurance.exception.BusinessRuleException;
import com.revanth.insurance.exception.InvalidStatusTransitionException;
import com.revanth.insurance.exception.ResourceNotFoundException;
import com.revanth.insurance.repository.ClaimRepository;
import com.revanth.insurance.repository.ClaimReviewRepository;
import com.revanth.insurance.repository.PolicyRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Final approval and settlement.
 *  - Claims up to the officer limit (default 50,000) can be approved by a CLAIMS_OFFICER.
 *  - Bigger claims need a CLAIMS_MANAGER.
 *  - Segregation of duties: the claim's reviewer can never give the final approval.
 */
@Service
public class ClaimApprovalService {

    private final ClaimRepository claimRepository;
    private final ClaimReviewRepository reviewRepository;
    private final PolicyRepository policyRepository;
    private final AuditService auditService;
    private final BigDecimal officerLimit;

    public ClaimApprovalService(ClaimRepository claimRepository, ClaimReviewRepository reviewRepository,
                                PolicyRepository policyRepository, AuditService auditService,
                                @Value("${app.claims.officer-approval-limit:50000}") BigDecimal officerLimit) {
        this.claimRepository = claimRepository;
        this.reviewRepository = reviewRepository;
        this.policyRepository = policyRepository;
        this.auditService = auditService;
        this.officerLimit = officerLimit;
    }

    @Transactional
    public ClaimResponse approve(Long claimId, String username, boolean isManager, String comment) {
        Claim claim = findClaim(claimId);

        if (!claim.getStatus().canMoveTo(ClaimStatus.APPROVED)) {
            throw new InvalidStatusTransitionException(
                    "Claim in status " + claim.getStatus() + " cannot be approved");
        }

        // Rule 1: segregation of duties
        if (username.equals(claim.getReviewedBy())) {
            auditService.record(username, "SOD_VIOLATION_DENIED", "Claim", claimId,
                    "Reviewer attempted final approval of the same claim");
            throw new ApprovalDeniedException("The reviewer of a claim cannot give final approval");
        }

        // Rule 2: approval limit
        if (!isManager && claim.getClaimedAmount().compareTo(officerLimit) > 0) {
            auditService.record(username, "APPROVAL_LIMIT_DENIED", "Claim", claimId,
                    "Officer attempted to approve amount " + claim.getClaimedAmount());
            throw new ApprovalDeniedException("Claims above " + officerLimit
                    + " require CLAIMS_MANAGER approval");
        }

        claim.moveTo(ClaimStatus.APPROVED);
        claim.setApprovedBy(username);
        claimRepository.save(claim);
        reviewRepository.save(new ClaimReview(claim, username, ReviewAction.APPROVE, comment));
        auditService.record(username, "CLAIM_APPROVED", "Claim", claimId, comment);
        return DtoMapper.toResponse(claim);
    }

    /**
     * APPROVED -> SETTLED and reduce the policy's remaining coverage.
     * Runs in one transaction; Policy has @Version so two parallel settlements
     * cannot both subtract from the same old balance (the second gets HTTP 409).
     */
    @Transactional
    public ClaimResponse settle(Long claimId, String username, String comment) {
        Claim claim = findClaim(claimId);
        claim.moveTo(ClaimStatus.SETTLED);

        Policy policy = claim.getPolicy();
        BigDecimal remaining = policy.getRemainingCoverage();
        if (claim.getClaimedAmount().compareTo(remaining) > 0) {
            throw new BusinessRuleException(List.of("COVERAGE_EXCEEDED: claimed amount "
                    + claim.getClaimedAmount() + " exceeds remaining coverage " + remaining));
        }
        policy.setRemainingCoverage(remaining.subtract(claim.getClaimedAmount()));
        policyRepository.save(policy);

        claimRepository.save(claim);
        reviewRepository.save(new ClaimReview(claim, username, ReviewAction.SETTLE, comment));
        auditService.record(username, "CLAIM_SETTLED", "Claim", claimId,
                "Remaining coverage now " + policy.getRemainingCoverage());
        return DtoMapper.toResponse(claim);
    }

    private Claim findClaim(Long id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim " + id + " not found"));
    }
}
