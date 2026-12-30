package com.cofrerh.api.service;

import com.cofrerh.api.dto.LoginRequest;
import com.cofrerh.api.dto.LoginResponse;
import com.cofrerh.api.dto.MfaVerifyRequest;
import com.cofrerh.api.dto.RefreshTokenRequest;
import com.cofrerh.api.exception.UnauthorizedException;
import com.cofrerh.api.model.UserAccount;
import com.cofrerh.api.model.UserAccountStatus;
import com.cofrerh.api.model.UserRole;
import com.cofrerh.api.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private PasswordService passwordService;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private TotpService totpService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userAccountRepository, passwordService, jwtService, refreshTokenService, totpService, 3, 15);
    }

    @Test
    void shouldLoginWithValidCredentials() {
        UserAccount user = activeUser();

        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(passwordService.matches("Senha@123", "hash")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("token.jwt");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);
        when(refreshTokenService.createToken(user)).thenReturn("refresh.raw");

        LoginResponse response = authService.login(new LoginRequest("admin@cofrerh.local", "Senha@123"));

        assertFalse(response.mfaRequired());
        assertEquals("token.jwt", response.accessToken());
        assertEquals("refresh.raw", response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("ADMIN", response.role());
    }

    @Test
    void shouldRejectUnknownEmail() {
        when(userAccountRepository.findByEmail("naoexiste@cofrerh.local")).thenReturn(Optional.empty());
        when(passwordService.matches(any(), any())).thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("naoexiste@cofrerh.local", "Senha@123")));

        verify(jwtService, never()).generateAccessToken(any());
        verify(refreshTokenService, never()).createToken(any());
    }

    @Test
    void shouldRejectWrongPassword() {
        UserAccount user = activeUser();
        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(passwordService.matches("errada", "hash")).thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("admin@cofrerh.local", "errada")));
    }

    @Test
    void shouldLockAccountAfterMaxFailedAttempts() {
        UserAccount user = activeUser();
        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(passwordService.matches("errada", "hash")).thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("admin@cofrerh.local", "errada")));
        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("admin@cofrerh.local", "errada")));
        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("admin@cofrerh.local", "errada")));

        assertEquals(3, user.getFailedLoginAttempts());
        assertNotNull(user.getLockedUntil());
        assertTrue(user.isLocked());
    }

    @Test
    void shouldRejectLockedAccount() {
        UserAccount user = activeUser();
        user.setLockedUntil(LocalDateTime.now().plusMinutes(10));
        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(passwordService.matches("Senha@123", "hash")).thenReturn(true);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("admin@cofrerh.local", "Senha@123")));
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void shouldReturnMfaChallengeWhenMfaEnabled() {
        UserAccount user = activeUser();
        user.setMfaEnabled(true);
        user.setMfaSecret("SECRET");

        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(passwordService.matches("Senha@123", "hash")).thenReturn(true);
        when(jwtService.generateMfaChallengeToken(user)).thenReturn("challenge.jwt");

        LoginResponse response = authService.login(new LoginRequest("admin@cofrerh.local", "Senha@123"));

        assertTrue(response.mfaRequired());
        assertEquals("challenge.jwt", response.challengeToken());
        assertNull(response.accessToken());
        verify(refreshTokenService, never()).createToken(any());
    }

    @Test
    void shouldVerifyMfaAndIssueTokens() {
        UserAccount user = activeUser();
        user.setMfaEnabled(true);
        user.setMfaSecret("SECRET");

        when(jwtService.extractMfaChallengeEmail("challenge.jwt")).thenReturn("admin@cofrerh.local");
        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(totpService.verifyCode("SECRET", "123456")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("token.jwt");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);
        when(refreshTokenService.createToken(user)).thenReturn("refresh.raw");

        LoginResponse response = authService.verifyMfa(new MfaVerifyRequest("challenge.jwt", "123456"));

        assertFalse(response.mfaRequired());
        assertEquals("token.jwt", response.accessToken());
        assertEquals("refresh.raw", response.refreshToken());
    }

    @Test
    void shouldRejectInvalidMfaCode() {
        UserAccount user = activeUser();
        user.setMfaEnabled(true);
        user.setMfaSecret("SECRET");

        when(jwtService.extractMfaChallengeEmail("challenge.jwt")).thenReturn("admin@cofrerh.local");
        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(totpService.verifyCode("SECRET", "000000")).thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.verifyMfa(new MfaVerifyRequest("challenge.jwt", "000000")));
        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void shouldRotateRefreshToken() {
        UserAccount user = activeUser();
        when(refreshTokenService.rotate("refresh.old"))
                .thenReturn(new RefreshTokenService.RotatedRefreshToken(user, "refresh.new"));
        when(jwtService.generateAccessToken(user)).thenReturn("access.new");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        LoginResponse response = authService.refresh(new RefreshTokenRequest("refresh.old"));

        assertEquals("access.new", response.accessToken());
        assertEquals("refresh.new", response.refreshToken());
    }

    @Test
    void shouldLogoutByRevokingRefreshToken() {
        authService.logout(new RefreshTokenRequest("refresh.raw"));

        verify(refreshTokenService).revoke("refresh.raw");
    }

    private UserAccount activeUser() {
        UserAccount user = new UserAccount();
        user.setEmail("admin@cofrerh.local");
        user.setPasswordHash("hash");
        user.setRole(UserRole.ADMIN);
        user.setStatus(UserAccountStatus.ACTIVE);
        return user;
    }
}
