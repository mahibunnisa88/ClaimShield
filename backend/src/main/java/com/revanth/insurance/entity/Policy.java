package com.revanth.insurance.entity;

import org.hibernate.envers.RelationTargetAuditMode;
import com.revanth.insurance.enums.PolicyStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "policies", indexes = {
        @Index(name = "idx_policy_holder", columnList = "holder_id")
})
@Audited
@Getter
@Setter
@NoArgsConstructor
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String policyNumber;

    @ManyToOne(optional = false)
    @JoinColumn(name = "holder_id")
    private PolicyHolder holder;

    @ManyToOne(optional = false)
    @JoinColumn(name = "policy_type_id")
    private PolicyType policyType;

    /** The product this policy was sold as. Empty only for policies issued without one. */
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    @ManyToOne
    @JoinColumn(name = "plan_id")
    private InsurancePlan plan;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal coverageAmount;

    /** Coverage left after settled claims. Reduced only when a claim is SETTLED. */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal remainingCoverage;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal premium;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PolicyStatus status;

    /** Optimistic locking: two settlements cannot overwrite each other's coverage update. */
    @Version
    private Long version;
}
