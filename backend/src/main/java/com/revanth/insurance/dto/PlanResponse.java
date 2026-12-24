package com.revanth.insurance.dto;

import java.math.BigDecimal;
import java.util.List;

public record PlanResponse(String code, String category, String name, String description, BigDecimal coverageAmount,
                           BigDecimal premium, int termYears, int minAge, int maxAge, int popularity,
                           List<String> benefits, List<String> exclusions, List<String> documents,
                           List<String> claimConditions) {
}
