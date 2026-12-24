package com.revanth.insurance.service;

import java.time.Instant;
import com.revanth.insurance.dto.AuditTrailResponse;
import com.revanth.insurance.dto.ClaimHistoryEntry;
import com.revanth.insurance.dto.DtoMapper;
import com.revanth.insurance.entity.AuditRevision;
import com.revanth.insurance.entity.AuditTrail;
import com.revanth.insurance.entity.Claim;
import com.revanth.insurance.repository.AuditTrailRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
public class AuditService {

    private final AuditTrailRepository auditTrailRepository;
    private final EntityManager entityManager;

    public AuditService(AuditTrailRepository auditTrailRepository, EntityManager entityManager) {
        this.auditTrailRepository = auditTrailRepository;
        this.entityManager = entityManager;
    }

    /**
     * Saves an audit entry in its OWN transaction (REQUIRES_NEW), so the entry is kept
     * even when the business action fails and its transaction is rolled back.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String username, String action, String entityName, Long entityId, String details) {
        AuditTrail entry = new AuditTrail();
        entry.setUsername(username);
        entry.setAction(action);
        entry.setEntityName(entityName);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        entry.setTimestamp(LocalDateTime.now());
        auditTrailRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public List<AuditTrailResponse> trailFor(String entityName, Long entityId) {
        return auditTrailRepository.findByEntityNameAndEntityIdOrderByTimestampAsc(entityName, entityId)
                .stream().map(DtoMapper::toResponse).toList();
    }

    /** Field-level change history of a claim, captured automatically by Hibernate Envers. */
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<ClaimHistoryEntry> claimHistory(Long claimId) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        List<Object[]> rows = reader.createQuery()
                .forRevisionsOfEntity(Claim.class, false, true)
                .add(AuditEntity.id().eq(claimId))
                .addOrder(AuditEntity.revisionNumber().asc())
                .getResultList();

        List<ClaimHistoryEntry> history = new ArrayList<>();
        for (Object[] row : rows) {
            Claim claim = (Claim) row[0];
            AuditRevision revision = (AuditRevision) row[1];
            RevisionType type = (RevisionType) row[2];
            LocalDateTime changedAt = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(revision.getRevisionTime()), ZoneId.systemDefault());
            history.add(new ClaimHistoryEntry(revision.getId(), revision.getUsername(), changedAt,
                    type.name(), claim.getStatus().name(), claim.getClaimedAmount()));
        }
        return history;
    }
}
