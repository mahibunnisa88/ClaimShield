package com.revanth.insurance.entity;

import com.revanth.insurance.enums.ApplicationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A customer's request for a policy. An officer or manager decides it. */
@Entity
@Table(name = "policy_applications")
@Getter
@Setter
@NoArgsConstructor
public class PolicyApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String applicationNumber;

    @ManyToOne(optional = false)
    @JoinColumn(name = "holder_id")
    private PolicyHolder holder;

    @ManyToOne(optional = false)
    @JoinColumn(name = "plan_id")
    private InsurancePlan plan;

    @Column(precision = 15, scale = 2)
    private BigDecimal coverageAmount;

    @Column(precision = 15, scale = 2)
    private BigDecimal premium;

    private int applicantAge;
    private String nomineeName;
    private String nomineeRelation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    @Column(length = 500)
    private String reason;

    private String decidedBy;
    private LocalDateTime decidedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** Two people cannot decide the same application. */
    @Version
    private Long version;
}
