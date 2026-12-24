package com.revanth.insurance.service;

import com.revanth.insurance.dto.ClaimResponse;
import com.revanth.insurance.entity.Claim;
import com.revanth.insurance.entity.Policy;
import com.revanth.insurance.enums.ClaimStatus;
import com.revanth.insurance.exception.ApprovalDeniedException;
import com.revanth.insurance.exception.BusinessRuleException;
import com.revanth.insurance.exception.InvalidStatusTransitionException;
import com.revanth.insurance.repository.ClaimRepository;
import com.revanth.insurance.repository.ClaimReviewRepository;
import com.revanth.insurance.repository.PolicyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClaimApprovalServiceTest {

    @Mock
    private ClaimRepository claimRepository;
    @Mock
    private ClaimReviewRepository reviewRepository;
    @Mock
    private PolicyRepository policyRepository;
    @Mock
    private AuditService auditService;

    private ClaimApprovalService service;

    @BeforeEach
    void setUp() {
        service = new ClaimApprovalService(claimRepository, reviewRepository, policyRepository,
                auditService, new BigDecimal("50000"));
    }

    private Claim claim(String amount, ClaimStatus status, String reviewer) {
        Policy policy = new Policy();
        policy.setId(1L);
        policy.setPolicyNumber("POL-TEST");
        policy.setRemainingCoverage(new BigDecimal("100000"));

        Claim claim = new Claim();
        claim.setId(10L);
        claim.setClaimNumber("CLM-TEST");
        claim.setPolicy(policy);
        claim.setIncidentDate(LocalDate.now());
        claim.setClaimedAmount(new BigDecimal(amount));
        claim.setStatus(status);
        claim.setReviewedBy(reviewer);
        claim.setCreatedAt(LocalDateTime.now());
        when(claimRepository.findById(10L)).thenReturn(Optional.of(claim));
        return claim;
    }

    @Test
    void officerCanApproveUpToLimit() {
        claim("50000", ClaimStatus.UNDER_REVIEW, "officer1");

        ClaimResponse result = service.approve(10L, "officer2", false, "ok");

        assertThat(result.status()).isEqualTo("APPROVED");
        assertThat(result.approvedBy()).isEqualTo("officer2");
        verify(auditService).record(eq("officer2"), eq("CLAIM_APPROVED"), eq("Claim"), eq(10L), any());
    }

    @Test
    void officerCannotApproveAboveLimit() {
        Claim claim = claim("80000", ClaimStatus.UNDER_REVIEW, "officer1");

        assertThatThrownBy(() -> service.approve(10L, "officer2", false, null))
                .isInstanceOf(ApprovalDeniedException.class)
                .hasMessageContaining("CLAIMS_MANAGER");

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
        verify(auditService).record(eq("officer2"), eq("APPROVAL_LIMIT_DENIED"), eq("Claim"), eq(10L), anyString());
    }

    @Test
    void managerCanApproveAboveLimit() {
        claim("80000", ClaimStatus.UNDER_REVIEW, "officer1");

        ClaimResponse result = service.approve(10L, "manager1", true, null);

        assertThat(result.status()).isEqualTo("APPROVED");
    }

    @Test
    void reviewerCannotGiveFinalApproval() {
        Claim claim = claim("30000", ClaimStatus.UNDER_REVIEW, "manager1");

        assertThatThrownBy(() -> service.approve(10L, "manager1", true, null))
                .isInstanceOf(ApprovalDeniedException.class)
                .hasMessageContaining("reviewer");

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
        verify(auditService).record(eq("manager1"), eq("SOD_VIOLATION_DENIED"), eq("Claim"), eq(10L), anyString());
    }

    @Test
    void cannotApproveClaimThatWasNotReviewed() {
        claim("30000", ClaimStatus.SUBMITTED, null);

        assertThatThrownBy(() -> service.approve(10L, "officer2", false, null))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void settleReducesRemainingCoverage() {
        Claim claim = claim("30000", ClaimStatus.APPROVED, "officer1");

        ClaimResponse result = service.settle(10L, "manager1", null);

        assertThat(result.status()).isEqualTo("SETTLED");
        assertThat(claim.getPolicy().getRemainingCoverage()).isEqualByComparingTo("70000");
        verify(policyRepository).save(claim.getPolicy());
    }

    @Test
    void settleFailsWhenCoverageNoLongerEnough() {
        Claim claim = claim("30000", ClaimStatus.APPROVED, "officer1");
        claim.getPolicy().setRemainingCoverage(new BigDecimal("10000"));

        assertThatThrownBy(() -> service.settle(10L, "manager1", null))
                .isInstanceOf(BusinessRuleException.class);
        verify(policyRepository, never()).save(any());
    }
}
