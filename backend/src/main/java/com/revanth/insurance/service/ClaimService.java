package com.revanth.insurance.service;

import com.revanth.insurance.exception.InvalidStatusTransitionException;
import com.revanth.insurance.dto.ClaimRequest;
import com.revanth.insurance.dto.ClaimResponse;
import com.revanth.insurance.dto.DtoMapper;
import com.revanth.insurance.entity.Claim;
import com.revanth.insurance.entity.ClaimReview;
import com.revanth.insurance.entity.Policy;
import com.revanth.insurance.enums.ClaimStatus;
import com.revanth.insurance.enums.ReviewAction;
import com.revanth.insurance.exception.BusinessRuleException;
import com.revanth.insurance.exception.ResourceNotFoundException;
import com.revanth.insurance.repository.ClaimRepository;
import com.revanth.insurance.repository.ClaimReviewRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Claim registration and the simple workflow steps (review, reject, escalate). */
@Service
public class ClaimService {

    private static final Logger log = LoggerFactory.getLogger(ClaimService.class);

    private final ClaimRepository claimRepository;
    private final ClaimReviewRepository reviewRepository;
    private final PolicyService policyService;
    private final ClaimRuleValidator ruleValidator;
    private final AuditService auditService;
    private final AccessGuard accessGuard;
    private final NumberService numbers;
    private final NotificationService notifications;

    public ClaimService(ClaimRepository claimRepository, ClaimReviewRepository reviewRepository,
                        PolicyService policyService, ClaimRuleValidator ruleValidator,
                        AuditService auditService, AccessGuard accessGuard,
                        NumberService numbers, NotificationService notifications) {
        this.claimRepository = claimRepository;
        this.reviewRepository = reviewRepository;
        this.policyService = policyService;
        this.ruleValidator = ruleValidator;
        this.auditService = auditService;
        this.accessGuard = accessGuard;
        this.numbers = numbers;
        this.notifications = notifications;
    }

    @Transactional
    public ClaimResponse registerClaim(ClaimRequest request, String username) {
        Policy policy = policyService.findPolicy(request.policyId());
        accessGuard.checkCanAccess(policy);

        List<String> violations = ruleValidator.validate(policy, request.incidentDate(), request.claimedAmount());
        if (!violations.isEmpty()) {
            auditService.record(username, "CLAIM_RULE_VIOLATION", "Policy", policy.getId(),
                    String.join("; ", violations));
            throw new BusinessRuleException(violations);
        }

        Claim claim = new Claim();
        claim.setClaimNumber(numbers.next("CLM"));
        claim.setPolicy(policy);
        claim.setIncidentDate(request.incidentDate());
        claim.setClaimedAmount(request.claimedAmount());
        claim.setDescription(request.description());
        claim.setStatus(ClaimStatus.SUBMITTED);
        claim.setDuplicateFlag(ruleValidator.isDuplicate(policy, request.incidentDate()));
        claim.setCreatedBy(username);
        claim.setCreatedAt(LocalDateTime.now());
        claim = claimRepository.save(claim);

        log.info("Claim {} submitted on policy {} (duplicate={})",
                claim.getClaimNumber(), policy.getPolicyNumber(), claim.isDuplicateFlag());
        auditService.record(username, "CLAIM_SUBMITTED", "Claim", claim.getId(),
                claim.isDuplicateFlag() ? "Flagged as possible duplicate" : null);
        return DtoMapper.toResponse(claim);
    }

    @Transactional(readOnly = true)
    public ClaimResponse getClaim(Long id) {
        Claim claim = findClaim(id);
        accessGuard.checkCanAccess(claim.getPolicy());
        return DtoMapper.toResponse(claim);
    }

    /** SUBMITTED -> UNDER_REVIEW. The user doing this becomes the claim's reviewer. */
    @Transactional
    public ClaimResponse startReview(Long id, String username, String comment) {
        Claim claim = findClaim(id);
        claim.moveTo(ClaimStatus.UNDER_REVIEW);
        claim.setReviewedBy(username);
        return saveAction(claim, username, ReviewAction.REVIEW, comment, "CLAIM_REVIEW_STARTED");
    }

    @Transactional
    public ClaimResponse reject(Long id, String username, String comment) {
        Claim claim = findClaim(id);
        claim.moveTo(ClaimStatus.REJECTED);
        return saveAction(claim, username, ReviewAction.REJECT, comment, "CLAIM_REJECTED");
    }

    @Transactional
    public ClaimResponse escalate(Long id, String username, String comment) {
        Claim claim = findClaim(id);
        claim.moveTo(ClaimStatus.ESCALATED);
        return saveAction(claim, username, ReviewAction.ESCALATE, comment, "CLAIM_ESCALATED");
    }

    /** Asks the customer for another document. The claim status does not change. */
    @Transactional
    public void requestDocument(Long id, String username, String comment) {
        Claim claim = findClaim(id);
        if (isClosed(claim)) {
            throw new InvalidStatusTransitionException("Claim " + claim.getClaimNumber() + " is already closed");
        }
        notifications.sendToHolder(claim.getPolicy().getHolder().getId(),
                claim.getClaimNumber() + ": please add a document. " + comment, "claim-" + id);
        auditService.record(username, "DOCUMENT_REQUESTED", "Claim", id, comment);
    }

    public static boolean isClosed(Claim claim) {
        return claim.getStatus() == ClaimStatus.SETTLED || claim.getStatus() == ClaimStatus.REJECTED;
    }

    public Claim findClaim(Long id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim " + id + " not found"));
    }

    private ClaimResponse saveAction(Claim claim, String username, ReviewAction action,
                                     String comment, String auditAction) {
        claimRepository.save(claim);
        reviewRepository.save(new ClaimReview(claim, username, action, comment));
        auditService.record(username, auditAction, "Claim", claim.getId(), comment);
        return DtoMapper.toResponse(claim);
    }
}
