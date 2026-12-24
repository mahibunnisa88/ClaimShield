package com.revanth.insurance.repository;

import com.revanth.insurance.dto.ClaimSummaryRow;
import com.revanth.insurance.entity.Claim;
import com.revanth.insurance.enums.ClaimStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    /** Used to flag duplicate claims for the same incident. */
    boolean existsByPolicyIdAndIncidentDateAndStatusNot(Long policyId, LocalDate incidentDate, ClaimStatus status);

    /** Claims summary report: count and total amount grouped by status and policy type. */
    @Query("""
            select new com.revanth.insurance.dto.ClaimSummaryRow(c.status, t.name, count(c), sum(c.claimedAmount))
            from Claim c
            join c.policy p
            join p.policyType t
            group by c.status, t.name
            order by t.name, c.status
            """)
    List<ClaimSummaryRow> claimsSummary();
}
