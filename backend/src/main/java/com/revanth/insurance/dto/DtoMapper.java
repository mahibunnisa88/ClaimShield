package com.revanth.insurance.dto;

import com.revanth.insurance.entity.*;
import com.revanth.insurance.util.MaskingUtil;

/** Entity -> DTO conversion. Entities are never returned from controllers. */
public final class DtoMapper {

    private DtoMapper() {
    }

    public static PolicyHolderResponse toResponse(PolicyHolder h) {
        return new PolicyHolderResponse(h.getId(), h.getFullName(), h.getEmail(),
                MaskingUtil.mask(h.getNationalId()), MaskingUtil.mask(h.getPhone()));
    }

    public static PlanResponse toResponse(InsurancePlan p) {
        return new PlanResponse(p.getCode(), p.getPolicyType().getName(), p.getName(), p.getDescription(),
                p.getCoverageAmount(), p.getPremium(), p.getTermYears(), p.getMinAge(), p.getMaxAge(),
                p.getPopularity(), p.getBenefits().lines().toList(), p.getExclusions().lines().toList(),
                p.getDocuments().lines().toList(), p.getClaimConditions().lines().toList());
    }

    public static PolicyResponse toResponse(Policy p) {
        return new PolicyResponse(p.getId(), p.getPolicyNumber(), p.getHolder().getId(),
                p.getHolder().getFullName(), p.getPolicyType().getName(),
                p.getPlan() == null ? null : p.getPlan().getCode(), p.getCoverageAmount(),
                p.getRemainingCoverage(), p.getPremium(), p.getStartDate(), p.getEndDate(),
                p.getStatus().name());
    }

    public static ClaimResponse toResponse(Claim c) {
        return new ClaimResponse(c.getId(), c.getClaimNumber(), c.getPolicy().getId(),
                c.getPolicy().getPolicyNumber(), c.getIncidentDate(), c.getClaimedAmount(),
                c.getDescription(), c.getStatus().name(), c.isDuplicateFlag(), c.getReviewedBy(),
                c.getApprovedBy(), c.getCreatedAt());
    }

    public static DocumentResponse toResponse(ClaimDocument d) {
        return new DocumentResponse(d.getId(), d.getClaim().getId(), d.getFileName(),
                d.getContentType(), d.getSizeBytes(), d.getUploadedAt());
    }

    public static AuditTrailResponse toResponse(AuditTrail a) {
        return new AuditTrailResponse(a.getId(), a.getUsername(), a.getAction(), a.getEntityName(),
                a.getEntityId(), a.getDetails(), a.getTimestamp());
    }
}
