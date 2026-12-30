package com.cofrerh.api.dto;

public record LoginResponse(
        boolean mfaRequired,
        String challengeToken,
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        Long userId,
        String email,
        String role,
        Long employeeId
) {
    public static LoginResponse mfaChallenge(String challengeToken) {
        return new LoginResponse(true, challengeToken, null, null, "Bearer", 0, null, null, null, null);
    }

    public static LoginResponse authenticated(String accessToken, String refreshToken, long expiresInSeconds,
                                              Long userId, String email, String role, Long employeeId) {
        return new LoginResponse(false, null, accessToken, refreshToken, "Bearer", expiresInSeconds, userId, email, role, employeeId);
    }
}
