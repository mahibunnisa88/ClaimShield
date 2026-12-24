package com.revanth.insurance.repository;

import com.revanth.insurance.entity.ClaimReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimReviewRepository extends JpaRepository<ClaimReview, Long> {
    List<ClaimReview> findByClaimIdOrderByCreatedAtAsc(Long claimId);
}
