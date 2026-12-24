package com.revanth.insurance.dto;

import java.time.LocalDateTime;

public record ClaimDocumentView(Long id, Long claimId, String fileName, String contentType, Long sizeBytes,
                                LocalDateTime uploadedAt, Boolean verified) {
}
