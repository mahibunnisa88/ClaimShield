package com.revanth.insurance.dto;

import java.time.LocalDateTime;

public record ClaimStep(Long claimId, String username, String fullName, String action, String note,
                        LocalDateTime createdAt) {
}
