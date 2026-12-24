package com.revanth.insurance.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentView(Long id, String receiptNumber, Long policyId, Long holderId, BigDecimal amount,
                          LocalDateTime paidAt) {
}
