package com.revanth.insurance.dto;

import java.time.LocalDateTime;

public record AuditTrailResponse(Long id, String username, String action, String entityName,
                                 Long entityId, String details, LocalDateTime timestamp) {
}
