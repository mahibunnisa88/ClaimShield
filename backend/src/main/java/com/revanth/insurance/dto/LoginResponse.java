package com.revanth.insurance.dto;

public record LoginResponse(String token, String tokenType, String role, long expiresInSeconds,
                            String username, String fullName) {
}
