package com.cofrerh.api.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        Long userId,
        String email,
        String role,
        Long employeeId
) {
}
