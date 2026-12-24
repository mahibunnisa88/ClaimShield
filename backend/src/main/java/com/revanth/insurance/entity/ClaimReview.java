package com.revanth.insurance.entity;

import com.revanth.insurance.enums.ReviewAction;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One row per workflow action taken on a claim (review, approve, reject...). */
@Entity
@Table(name = "claim_reviews")
@Getter
@Setter
@NoArgsConstructor
public class ClaimReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "claim_id")
    private Claim claim;

    @Column(nullable = false)
    private String reviewer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReviewAction action;

    @Column(length = 500)
    private String comment;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public ClaimReview(Claim claim, String reviewer, ReviewAction action, String comment) {
        this.claim = claim;
        this.reviewer = reviewer;
        this.action = action;
        this.comment = comment;
        this.createdAt = LocalDateTime.now();
    }
}
