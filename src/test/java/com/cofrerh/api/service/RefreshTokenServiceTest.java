package com.cofrerh.api.service;

import com.cofrerh.api.exception.UnauthorizedException;
import com.cofrerh.api.model.RefreshToken;
import com.cofrerh.api.model.UserAccount;
import com.cofrerh.api.model.UserAccountStatus;
import com.cofrerh.api.model.UserRole;
import com.cofrerh.api.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, 7);
    }

    @Test
    void shouldCreateRefreshToken() {
        UserAccount user = activeUser();
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String raw = refreshTokenService.createToken(user);

        assertNotNull(raw);
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken saved = captor.getValue();
        assertEquals(user, saved.getUserAccount());
        assertNotNull(saved.getTokenHash());
        assertTrue(saved.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    @Test
    void shouldRotateValidToken() {
        UserAccount user = activeUser();
        RefreshToken current = tokenFor(user, false, false);

        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(current));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RefreshTokenService.RotatedRefreshToken rotated = refreshTokenService.rotate("raw-token");

        assertEquals(user, rotated.userAccount());
        assertNotNull(rotated.rawRefreshToken());
        assertNotNull(current.getRevokedAt());
        assertEquals("ROTATED", current.getRevokeReason());
        assertNotNull(current.getReplacedByToken());
    }

    @Test
    void shouldRejectUnknownToken() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> refreshTokenService.rotate("unknown"));
    }

    @Test
    void shouldRejectExpiredToken() {
        UserAccount user = activeUser();
        RefreshToken expired = tokenFor(user, false, true);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(expired));

        assertThrows(UnauthorizedException.class, () -> refreshTokenService.rotate("expired"));
    }

    @Test
    void shouldRejectRevokedTokenAndRevokeActiveSessions() {
        UserAccount user = activeUser();
        RefreshToken revoked = tokenFor(user, true, false);
        RefreshToken otherActive = tokenFor(user, false, false);

        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(revoked));
        when(refreshTokenRepository.findAllByUserAccountIdAndRevokedAtIsNull(1L)).thenReturn(List.of(otherActive));

        assertThrows(UnauthorizedException.class, () -> refreshTokenService.rotate("reused"));

        assertNotNull(otherActive.getRevokedAt());
        assertEquals("REUSE_DETECTED", otherActive.getRevokeReason());
    }

    @Test
    void shouldRevokeTokenOnLogout() {
        UserAccount user = activeUser();
        RefreshToken token = tokenFor(user, false, false);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));

        refreshTokenService.revoke("raw-token");

        assertNotNull(token.getRevokedAt());
        assertEquals("LOGOUT", token.getRevokeReason());
    }

    private UserAccount activeUser() {
        UserAccount user = new UserAccount();
        user.setEmail("admin@cofrerh.local");
        user.setPasswordHash("hash");
        user.setRole(UserRole.ADMIN);
        user.setStatus(UserAccountStatus.ACTIVE);
        // id is null in unit test; set via reflection-free approach not available.
        // For revoke-all query we only need the ID passed around; use a real token's user mock-like behavior.
        // Simpler: set ID through a subclass is overkill. We'll use a helper.
        setId(user, 1L);
        return user;
    }

    private RefreshToken tokenFor(UserAccount user, boolean revoked, boolean expired) {
        RefreshToken token = new RefreshToken();
        token.setUserAccount(user);
        token.setTokenHash("hash");
        token.setExpiresAt(expired ? LocalDateTime.now().minusMinutes(1) : LocalDateTime.now().plusDays(7));
        if (revoked) {
            token.setRevokedAt(LocalDateTime.now().minusMinutes(5));
            token.setRevokeReason("ROTATED");
        }
        return token;
    }

    private void setId(UserAccount user, Long id) {
        try {
            var field = UserAccount.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
