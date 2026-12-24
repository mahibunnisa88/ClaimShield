package com.revanth.insurance.repository;

import com.revanth.insurance.entity.InsurancePlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface InsurancePlanRepository extends JpaRepository<InsurancePlan, Long> {

    List<InsurancePlan> findByActiveTrueOrderByPopularityDesc();

    Optional<InsurancePlan> findByCodeAndActiveTrue(String code);

    /** Calls the PL/pgSQL function calculate_premium. */
    @Query(value = "select calculate_premium(:code, :cover, :age)", nativeQuery = true)
    BigDecimal calculatePremium(@Param("code") String code, @Param("cover") BigDecimal cover, @Param("age") int age);
}
