package com.revanth.insurance.repository;

import com.revanth.insurance.entity.PolicyType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PolicyTypeRepository extends JpaRepository<PolicyType, Long> {
    Optional<PolicyType> findByNameIgnoreCase(String name);
}
