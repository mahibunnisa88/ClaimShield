package com.revanth.insurance.repository;

import com.revanth.insurance.entity.AuditTrail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditTrailRepository extends JpaRepository<AuditTrail, Long> {
    List<AuditTrail> findByEntityNameAndEntityIdOrderByTimestampAsc(String entityName, Long entityId);
}
