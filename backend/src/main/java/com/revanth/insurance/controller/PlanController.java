package com.revanth.insurance.controller;

import com.revanth.insurance.dto.DtoMapper;
import com.revanth.insurance.dto.PlanResponse;
import com.revanth.insurance.exception.ResourceNotFoundException;
import com.revanth.insurance.repository.InsurancePlanRepository;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Insurance products. Open to visitors. */
@RestController
@RequestMapping("/api/v1/plans")
public class PlanController {

    private final InsurancePlanRepository planRepository;

    public PlanController(InsurancePlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    @GetMapping
    public List<PlanResponse> list() {
        return planRepository.findByActiveTrueOrderByPopularityDesc().stream().map(DtoMapper::toResponse).toList();
    }

    @GetMapping("/{code}/quote")
    public Map<String, BigDecimal> quote(@PathVariable String code, @RequestParam BigDecimal cover,
                                         @RequestParam int age) {
        BigDecimal premium = planRepository.calculatePremium(code, cover, age);
        if (premium == null) {
            throw new ResourceNotFoundException("Plan " + code + " not found");
        }
        return Map.of("premium", premium);
    }
}
