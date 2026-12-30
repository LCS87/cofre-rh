package com.cofrerh.api.dto;

public record MfaSetupResponse(
        String secret,
        String otpauthUri,
        String issuer
) {
}
