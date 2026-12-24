package com.revanth.insurance.dto;

import org.slf4j.MDC;

import java.time.LocalDateTime;
import java.util.List;

/** Uniform error body returned by every failing API call. */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String errorCode,
        String message,
        String path,
        String correlationId,
        List<String> details) {

    public static ErrorResponse of(int status, String errorCode, String message, String path, List<String> details) {
        return new ErrorResponse(LocalDateTime.now(), status, errorCode, message, path,
                MDC.get("correlationId"), details);
    }
}
