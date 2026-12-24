package com.revanth.insurance.dto;

import java.time.LocalDateTime;

public record DocumentResponse(Long id, Long claimId, String fileName, String contentType,
                               long sizeBytes, LocalDateTime uploadedAt) {
}
