package com.revanth.insurance.dto;

import java.time.LocalDateTime;

public record AuditView(Long id, String username, String fullName, String action, String reference, String details,
                        LocalDateTime timestamp) {
}
