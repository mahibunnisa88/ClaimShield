package com.revanth.insurance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** A product shown on the website. List fields hold one item per line. */
@Entity
@Table(name = "insurance_plans")
@Getter
@Setter
@NoArgsConstructor
public class InsurancePlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @ManyToOne(optional = false)
    @JoinColumn(name = "policy_type_id")
    private PolicyType policyType;

    private String name;
    private String description;

    @Column(precision = 15, scale = 2)
    private BigDecimal coverageAmount;

    @Column(precision = 15, scale = 2)
    private BigDecimal premium;

    private int termYears;
    private int minAge;
    private int maxAge;
    private int popularity;

    @Column(columnDefinition = "text")
    private String benefits;

    @Column(columnDefinition = "text")
    private String exclusions;

    @Column(columnDefinition = "text")
    private String documents;

    @Column(columnDefinition = "text")
    private String claimConditions;

    private boolean active;
}
