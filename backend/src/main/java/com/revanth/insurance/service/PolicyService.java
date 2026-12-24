package com.revanth.insurance.service;

import com.revanth.insurance.entity.InsurancePlan;
import com.revanth.insurance.entity.Payment;
import com.revanth.insurance.exception.BusinessRuleException;
import com.revanth.insurance.repository.InsurancePlanRepository;
import com.revanth.insurance.repository.PaymentRepository;
import java.time.LocalDate;
import java.util.List;
import com.revanth.insurance.dto.*;
import com.revanth.insurance.entity.Policy;
import com.revanth.insurance.entity.PolicyHolder;
import com.revanth.insurance.entity.PolicyType;
import com.revanth.insurance.enums.PolicyStatus;
import com.revanth.insurance.exception.ResourceNotFoundException;
import com.revanth.insurance.repository.PolicyHolderRepository;
import com.revanth.insurance.repository.PolicyRepository;
import com.revanth.insurance.repository.PolicyTypeRepository;
import com.revanth.insurance.util.MaskingUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PolicyService {

    private static final Logger log = LoggerFactory.getLogger(PolicyService.class);

    private final PolicyHolderRepository holderRepository;
    private final PolicyRepository policyRepository;
    private final PolicyTypeRepository policyTypeRepository;
    private final AuditService auditService;
    private final AccessGuard accessGuard;
    private final NumberService numbers;
    private final InsurancePlanRepository planRepository;
    private final PaymentRepository paymentRepository;

    public PolicyService(PolicyHolderRepository holderRepository, PolicyRepository policyRepository,
                         PolicyTypeRepository policyTypeRepository, AuditService auditService,
                         AccessGuard accessGuard, NumberService numbers,
                         InsurancePlanRepository planRepository, PaymentRepository paymentRepository) {
        this.holderRepository = holderRepository;
        this.policyRepository = policyRepository;
        this.policyTypeRepository = policyTypeRepository;
        this.auditService = auditService;
        this.accessGuard = accessGuard;
        this.numbers = numbers;
        this.planRepository = planRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public PolicyHolderResponse createHolder(PolicyHolderRequest request, String username) {
        if (holderRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("A policy holder with this email already exists");
        }
        PolicyHolder holder = new PolicyHolder();
        holder.setFullName(request.fullName());
        holder.setEmail(request.email());
        holder.setNationalId(request.nationalId());
        holder.setPhone(request.phone());
        holder = holderRepository.save(holder);

        // never log the raw national ID
        log.info("Policy holder {} created, nationalId={}", holder.getId(), MaskingUtil.mask(holder.getNationalId()));
        auditService.record(username, "HOLDER_CREATED", "PolicyHolder", holder.getId(), null);
        return DtoMapper.toResponse(holder);
    }

    @Transactional(readOnly = true)
    public PolicyHolderResponse getHolder(Long id) {
        return DtoMapper.toResponse(holderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Policy holder " + id + " not found")));
    }

    @Transactional
    public PolicyResponse issuePolicy(PolicyRequest request, String username) {
        PolicyHolder holder = holderRepository.findById(request.holderId())
                .orElseThrow(() -> new ResourceNotFoundException("Policy holder " + request.holderId() + " not found"));
        PolicyType type = policyTypeRepository.findByNameIgnoreCase(request.policyType())
                .orElseThrow(() -> new IllegalArgumentException("Unknown policy type: " + request.policyType()));
        if (!request.endDate().isAfter(request.startDate())) {
            throw new IllegalArgumentException("endDate must be after startDate");
        }

        InsurancePlan plan = null;
        if (request.planCode() != null) {
            plan = planRepository.findByCodeAndActiveTrue(request.planCode())
                    .orElseThrow(() -> new IllegalArgumentException("Unknown plan: " + request.planCode()));
            if (!plan.getPolicyType().getId().equals(type.getId())) {
                throw new IllegalArgumentException("The plan does not belong to policy type " + type.getName());
            }
        }
        Policy policy = new Policy();
        policy.setPolicyNumber(numbers.next("POL"));
        policy.setHolder(holder);
        policy.setPolicyType(type);
        policy.setPlan(plan);
        policy.setCoverageAmount(request.coverageAmount());
        policy.setRemainingCoverage(request.coverageAmount());
        policy.setPremium(request.premium());
        policy.setStartDate(request.startDate());
        policy.setEndDate(request.endDate());
        policy.setStatus(PolicyStatus.ACTIVE);
        policy = policyRepository.save(policy);
        paymentRepository.save(new Payment(numbers.next("PAY"), policy));

        log.info("Policy {} issued", policy.getPolicyNumber());
        auditService.record(username, "POLICY_ISSUED", "Policy", policy.getId(), policy.getPolicyNumber());
        return DtoMapper.toResponse(policy);
    }

    @Transactional(readOnly = true)
    public PolicyResponse getPolicy(Long id) {
        Policy policy = findPolicy(id);
        accessGuard.checkCanAccess(policy);
        return DtoMapper.toResponse(policy);
    }

    /** Adds one year. Possible in the last 60 days of a policy, or after it has expired. */
    @Transactional
    public PolicyResponse renew(Long id, String username) {
        Policy policy = findPolicy(id);
        accessGuard.checkCanAccess(policy);
        LocalDate today = LocalDate.now();
        if (policy.getStatus() == PolicyStatus.CANCELLED) {
            throw new BusinessRuleException(List.of("POLICY_CANCELLED: a cancelled policy cannot be renewed"));
        }
        if (policy.getEndDate().isAfter(today.plusDays(60))) {
            throw new BusinessRuleException(List.of("TOO_EARLY: a policy can be renewed in its last 60 days"));
        }
        boolean expired = policy.getEndDate().isBefore(today);
        if (expired) {
            policy.setStartDate(today);
        }
        policy.setEndDate((expired ? today : policy.getEndDate()).plusYears(1));
        policy.setStatus(PolicyStatus.ACTIVE);
        policy.setRemainingCoverage(policy.getCoverageAmount());
        policyRepository.save(policy);
        paymentRepository.save(new Payment(numbers.next("PAY"), policy));
        auditService.record(username, "POLICY_RENEWED", "Policy", id, "New end date " + policy.getEndDate());
        return DtoMapper.toResponse(policy);
    }

    public Policy findPolicy(Long id) {
        return policyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Policy " + id + " not found"));
    }
}
