package com.revanth.insurance.dto;

import java.time.LocalDateTime;

public record ContactView(Long id, String fullName, String email, String topic, String message,
                          LocalDateTime createdAt, String answeredBy) {
}
