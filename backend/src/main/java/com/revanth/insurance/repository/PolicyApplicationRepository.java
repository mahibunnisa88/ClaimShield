package com.revanth.insurance.repository;

import com.revanth.insurance.entity.PolicyApplication;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicyApplicationRepository extends JpaRepository<PolicyApplication, Long> {
}
