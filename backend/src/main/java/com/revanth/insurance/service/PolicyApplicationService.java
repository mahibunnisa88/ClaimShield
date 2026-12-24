package com.revanth.insurance.service;

import com.revanth.insurance.dto.ApplicationRequest;
import com.revanth.insurance.dto.PolicyRequest;
import com.revanth.insurance.entity.InsurancePlan;
import com.revanth.insurance.entity.PolicyApplication;
import com.revanth.insurance.enums.ApplicationStatus;
import com.revanth.insurance.exception.BusinessRuleException;
import com.revanth.insurance.exception.InvalidStatusTransitionException;
import com.revanth.insurance.exception.ResourceNotFoundException;
import com.revanth.insurance.repository.InsurancePlanRepository;
import com.revanth.insurance.repository.PolicyApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Customer applies, officer or manager decides, and an approved application becomes a policy. */
@Service
public class PolicyApplicationService {

    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    private final PolicyApplicationRepository applicationRepository;
    private final InsurancePlanRepository planRepository;
    private final PolicyService policyService;
    private final AccessGuard accessGuard;
    private final AuditService auditService;
    private final NumberService numbers;

    public PolicyApplicationService(PolicyApplicationRepository applicationRepository,
                                    InsurancePlanRepository planRepository, PolicyService policyService,
                                    AccessGuard accessGuard, AuditService auditService, NumberService numbers) {
        this.applicationRepository = applicationRepository;
        this.planRepository = planRepository;
        this.policyService = policyService;
        this.accessGuard = accessGuard;
        this.auditService = auditService;
        this.numbers = numbers;
    }

    /** Returns the application number. */
    @Transactional
    public String submit(ApplicationRequest request, String username) {
        InsurancePlan plan = planRepository.findByCodeAndActiveTrue(request.planCode())
                .orElseThrow(() -> new ResourceNotFoundException("Plan " + request.planCode() + " not found"));
        List<String> violations = new ArrayList<>();
        if (request.age() < plan.getMinAge() || request.age() > plan.getMaxAge()) {
            violations.add("AGE_NOT_ELIGIBLE: this plan is for ages " + plan.getMinAge() + " to " + plan.getMaxAge());
        }
        // cover may be between half and twice the plan's standard cover
        if (request.coverageAmount().multiply(TWO).compareTo(plan.getCoverageAmount()) < 0
                || request.coverageAmount().compareTo(plan.getCoverageAmount().multiply(TWO)) > 0) {
            violations.add("COVER_NOT_ALLOWED: choose between half and twice the standard cover of "
                    + plan.getCoverageAmount());
        }
        if (!violations.isEmpty()) {
            throw new BusinessRuleException(violations);
        }

        PolicyApplication application = new PolicyApplication();
        application.setApplicationNumber(numbers.next("APP"));
        application.setHolder(accessGuard.currentHolder());
        application.setPlan(plan);
        application.setCoverageAmount(request.coverageAmount());
        application.setPremium(planRepository.calculatePremium(plan.getCode(), request.coverageAmount(), request.age()));
        application.setApplicantAge(request.age());
        application.setNomineeName(request.nomineeName().trim());
        application.setNomineeRelation(request.nomineeRelation());
        application.setStatus(ApplicationStatus.PENDING);
        application.setCreatedAt(LocalDateTime.now());
        application = applicationRepository.save(application);
        auditService.record(username, "APPLICATION_SUBMITTED", "PolicyApplication", application.getId(), plan.getName());
        return application.getApplicationNumber();
    }

    @Transactional
    public void approve(Long id, String username, String reason) {
        PolicyApplication a = decide(id, username, reason, ApplicationStatus.APPROVED);
        LocalDate start = LocalDate.now();
        policyService.issuePolicy(new PolicyRequest(a.getHolder().getId(), a.getPlan().getPolicyType().getName(),
                a.getCoverageAmount(), a.getPremium(), start, start.plusYears(a.getPlan().getTermYears()),
                a.getPlan().getCode()), username);
        auditService.record(username, "APPLICATION_APPROVED", "PolicyApplication", id, reason);
    }

    @Transactional
    public void reject(Long id, String username, String reason) {
        decide(id, username, reason, ApplicationStatus.REJECTED);
        auditService.record(username, "APPLICATION_REJECTED", "PolicyApplication", id, reason);
    }

    private PolicyApplication decide(Long id, String username, String reason, ApplicationStatus status) {
        PolicyApplication a = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Application " + id + " not found"));
        if (a.getStatus() != ApplicationStatus.PENDING) {
            throw new InvalidStatusTransitionException("Application " + a.getApplicationNumber() + " is already decided");
        }
        a.setStatus(status);
        a.setReason(reason);
        a.setDecidedBy(username);
        a.setDecidedAt(LocalDateTime.now());
        return applicationRepository.saveAndFlush(a);
    }
}
