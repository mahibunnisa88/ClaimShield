package com.revanth.insurance.dto;

import java.time.LocalDateTime;

public record NotificationView(Long id, String message, String link, Boolean isRead, LocalDateTime createdAt) {
}
