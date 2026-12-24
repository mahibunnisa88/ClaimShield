package com.revanth.insurance.entity;

import com.revanth.insurance.enums.ClaimStatus;
import com.revanth.insurance.exception.InvalidStatusTransitionException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "claims", indexes = {
        @Index(name = "idx_claim_policy_incident", columnList = "policy_id, incident_date"),
        @Index(name = "idx_claim_status", columnList = "status")
})
@Audited
@Getter
@Setter
@NoArgsConstructor
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String claimNumber;

    @ManyToOne(optional = false)
    @JoinColumn(name = "policy_id")
    private Policy policy;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal claimedAmount;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClaimStatus status;

    /** true when another claim already exists for the same policy and incident date. */
    @Column(nullable = false)
    private boolean duplicateFlag;

    private String createdBy;

    /** Username of the person who reviewed the claim (cannot give final approval). */
    private String reviewedBy;

    private String approvedBy;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Version
    private Long version;

    /** Moves the claim to the next status, or throws if the move is not allowed. */
    public void moveTo(ClaimStatus next) {
        if (!status.canMoveTo(next)) {
            throw new InvalidStatusTransitionException(
                    "Claim cannot move from " + status + " to " + next);
        }
        this.status = next;
    }
}
