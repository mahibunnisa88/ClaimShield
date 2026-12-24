package com.revanth.insurance.repository;

import com.revanth.insurance.entity.PolicyHolder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PolicyHolderRepository extends JpaRepository<PolicyHolder, Long> {
    Optional<PolicyHolder> findByEmail(String email);

    boolean existsByEmail(String email);
}
