package com.cofrerh.api.service;

import com.cofrerh.api.exception.UnauthorizedException;
import com.cofrerh.api.model.RefreshToken;
import com.cofrerh.api.model.UserAccount;
import com.cofrerh.api.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshTokenExpirationDays;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               @Value("${app.security.jwt.refresh-token-expiration-days}") long refreshTokenExpirationDays) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenExpirationDays = refreshTokenExpirationDays;
    }

    @Transactional
    public String createToken(UserAccount user) {
        String rawToken = generateRawToken();
        RefreshToken entity = new RefreshToken();
        entity.setUserAccount(user);
        entity.setTokenHash(hashToken(rawToken));
        entity.setExpiresAt(LocalDateTime.now().plusDays(refreshTokenExpirationDays));
        refreshTokenRepository.save(entity);
        return rawToken;
    }

    @Transactional
    public RotatedRefreshToken rotate(String rawRefreshToken) {
        RefreshToken current = refreshTokenRepository.findByTokenHash(hashToken(rawRefreshToken))
                .orElseThrow(() -> new UnauthorizedException("Refresh token inválido."));

        if (current.isRevoked()) {
            // Reuso de token revogado: invalida tokens ativos do usuário por segurança.
            revokeAllActiveTokensForUser(current.getUserAccount().getId());
            throw new UnauthorizedException("Refresh token inválido.");
        }

        if (current.isExpired()) {
            throw new UnauthorizedException("Refresh token inválido.");
        }

        String newRawToken = generateRawToken();
        RefreshToken next = new RefreshToken();
        next.setUserAccount(current.getUserAccount());
        next.setTokenHash(hashToken(newRawToken));
        next.setExpiresAt(LocalDateTime.now().plusDays(refreshTokenExpirationDays));
        RefreshToken savedNext = refreshTokenRepository.save(next);

        current.setRevokedAt(LocalDateTime.now());
        current.setRevokeReason("ROTATED");
        current.setReplacedByToken(savedNext);

        return new RotatedRefreshToken(current.getUserAccount(), newRawToken);
    }

    @Transactional
    public void revoke(String rawRefreshToken) {
        refreshTokenRepository.findByTokenHash(hashToken(rawRefreshToken)).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevokedAt(LocalDateTime.now());
                token.setRevokeReason("LOGOUT");
            }
        });
    }

    private void revokeAllActiveTokensForUser(Long userAccountId) {
        LocalDateTime now = LocalDateTime.now();
        refreshTokenRepository.findAllByUserAccountIdAndRevokedAtIsNull(userAccountId).forEach(token -> {
            token.setRevokedAt(now);
            token.setRevokeReason("REUSE_DETECTED");
        });
    }

    private String generateRawToken() {
        byte[] bytes = new byte[64];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível.", e);
        }
    }

    public record RotatedRefreshToken(UserAccount userAccount, String rawRefreshToken) {
    }
}
