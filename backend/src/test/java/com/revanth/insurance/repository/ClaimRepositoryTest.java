package com.revanth.insurance.repository;

import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import com.revanth.insurance.dto.ClaimSummaryRow;
import com.revanth.insurance.entity.Claim;
import com.revanth.insurance.entity.Policy;
import com.revanth.insurance.entity.PolicyHolder;
import com.revanth.insurance.entity.PolicyType;
import com.revanth.insurance.enums.ClaimStatus;
import com.revanth.insurance.enums.PolicyStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** TC-03-07: exact counts and totals of the JPQL summary query for its own policy types. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class ClaimRepositoryTest {

    @Autowired
    private PolicyTypeRepository typeRepository;
    @Autowired
    private PolicyHolderRepository holderRepository;
    @Autowired
    private PolicyRepository policyRepository;
    @Autowired
    private ClaimRepository claimRepository;

    @Test
    void summaryGroupsByStatusAndPolicyType() {
        PolicyHolder holder = new PolicyHolder();
        holder.setFullName("Test Holder");
        holder.setEmail("t@example.com");
        holder.setNationalId("NID00001");
        holder.setPhone("9000000000");
        holderRepository.save(holder);

        Policy motor = policy(holder, typeRepository.save(new PolicyType("TEST_MOTOR", null)));
        Policy health = policy(holder, typeRepository.save(new PolicyType("TEST_HEALTH", null)));

        claim(motor, "10000", ClaimStatus.SUBMITTED);
        claim(motor, "20000", ClaimStatus.SUBMITTED);
        claim(motor, "5000", ClaimStatus.APPROVED);
        claim(health, "7000", ClaimStatus.SUBMITTED);

        List<ClaimSummaryRow> rows = claimRepository.claimsSummary();

        assertThat(rows.stream().filter(r -> r.policyType().startsWith("TEST_")).toList()).hasSize(3);
        ClaimSummaryRow motorSubmitted = find(rows, ClaimStatus.SUBMITTED, "TEST_MOTOR");
        assertThat(motorSubmitted.claimCount()).isEqualTo(2);
        assertThat(motorSubmitted.totalClaimedAmount()).isEqualByComparingTo("30000");

        ClaimSummaryRow motorApproved = find(rows, ClaimStatus.APPROVED, "TEST_MOTOR");
        assertThat(motorApproved.claimCount()).isEqualTo(1);
        assertThat(motorApproved.totalClaimedAmount()).isEqualByComparingTo("5000");

        ClaimSummaryRow healthSubmitted = find(rows, ClaimStatus.SUBMITTED, "TEST_HEALTH");
        assertThat(healthSubmitted.claimCount()).isEqualTo(1);
        assertThat(healthSubmitted.totalClaimedAmount()).isEqualByComparingTo("7000");
    }

    @Test
    void duplicateCheckIgnoresRejectedClaims() {
        PolicyHolder holder = new PolicyHolder();
        holder.setFullName("Dup Holder");
        holder.setEmail("d@example.com");
        holder.setNationalId("NID00002");
        holder.setPhone("9000000001");
        holderRepository.save(holder);
        Policy policy = policy(holder, typeRepository.save(new PolicyType("TEST_MOTOR", null)));

        Claim rejected = claim(policy, "1000", ClaimStatus.REJECTED);

        assertThat(claimRepository.existsByPolicyIdAndIncidentDateAndStatusNot(
                policy.getId(), rejected.getIncidentDate(), ClaimStatus.REJECTED)).isFalse();

        claim(policy, "1000", ClaimStatus.SUBMITTED);
        assertThat(claimRepository.existsByPolicyIdAndIncidentDateAndStatusNot(
                policy.getId(), rejected.getIncidentDate(), ClaimStatus.REJECTED)).isTrue();
    }

    private Policy policy(PolicyHolder holder, PolicyType type) {
        Policy p = new Policy();
        p.setPolicyNumber("POL-" + UUID.randomUUID().toString().substring(0, 8));
        p.setHolder(holder);
        p.setPolicyType(type);
        p.setCoverageAmount(new BigDecimal("500000"));
        p.setRemainingCoverage(new BigDecimal("500000"));
        p.setPremium(new BigDecimal("5000"));
        p.setStartDate(LocalDate.now().minusMonths(1));
        p.setEndDate(LocalDate.now().plusMonths(11));
        p.setStatus(PolicyStatus.ACTIVE);
        return policyRepository.save(p);
    }

    private Claim claim(Policy policy, String amount, ClaimStatus status) {
        Claim c = new Claim();
        c.setClaimNumber("CLM-" + UUID.randomUUID().toString().substring(0, 8));
        c.setPolicy(policy);
        c.setIncidentDate(LocalDate.now().minusDays(1));
        c.setClaimedAmount(new BigDecimal(amount));
        c.setDescription("test");
        c.setStatus(status);
        c.setCreatedAt(LocalDateTime.now());
        return claimRepository.save(c);
    }

    private ClaimSummaryRow find(List<ClaimSummaryRow> rows, ClaimStatus status, String type) {
        return rows.stream()
                .filter(r -> r.status() == status && r.policyType().equals(type))
                .findFirst()
                .orElseThrow();
    }
}
