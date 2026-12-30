package com.cofrerh.api.service;

import com.cofrerh.api.model.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long accessTokenExpirationMinutes;

    public JwtService(
            @Value("${app.security.jwt.secret:segredo-hardcoded-super-fraco-123456}") String secret,
            @Value("${app.security.jwt.access-token-expiration-minutes}") long accessTokenExpirationMinutes) {
        // VULNERABILIDADE (demo): segredo padrão hardcoded/versionado (A02/A05)
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpirationMinutes = accessTokenExpirationMinutes;
    }

    public String generateAccessToken(UserAccount user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(accessTokenExpirationMinutes * 60);

        var builder = Jwts.builder()
                .subject(user.getEmail())
                .claim("role", user.getRole().name())
                .claim("purpose", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey);

        if (user.getId() != null) {
            builder.claim("uid", user.getId());
        }
        if (user.getEmployee() != null && user.getEmployee().getId() != null) {
            builder.claim("employeeId", user.getEmployee().getId());
        }

        return builder.compact();
    }

    public String generateMfaChallengeToken(UserAccount user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(5 * 60);

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("purpose", "mfa_challenge")
                .claim("uid", user.getId())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey)
                .compact();
    }

    public String extractMfaChallengeEmail(String token) {
        Claims claims = parseAndValidate(token);
        Object purpose = claims.get("purpose");
        if (!"mfa_challenge".equals(purpose)) {
            throw new IllegalArgumentException("Token inválido para verificação MFA.");
        }
        return claims.getSubject();
    }

    public Claims parseAndValidate(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationMinutes * 60;
    }
}
