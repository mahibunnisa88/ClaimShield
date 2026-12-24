package com.revanth.insurance.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ApplicationView(Long id, String applicationNumber, Long holderId, String holderName, String planCode,
                              BigDecimal coverageAmount, BigDecimal premium, Integer applicantAge, String nomineeName,
                              String nomineeRelation, String status, String reason, String decidedBy,
                              String decidedByName, LocalDateTime createdAt) {
}
