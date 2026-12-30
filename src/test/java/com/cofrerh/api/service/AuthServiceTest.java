package com.cofrerh.api.service;

import com.cofrerh.api.dto.LoginRequest;
import com.cofrerh.api.dto.LoginResponse;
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

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userAccountRepository, passwordService, jwtService);
    }

    @Test
    void shouldLoginWithValidCredentials() {
        UserAccount user = new UserAccount();
        user.setEmail("admin@cofrerh.local");
        user.setPasswordHash("hash");
        user.setRole(UserRole.ADMIN);
        user.setStatus(UserAccountStatus.ACTIVE);

        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(passwordService.matches("Senha@123", "hash")).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("token.jwt");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);

        LoginResponse response = authService.login(new LoginRequest("admin@cofrerh.local", "Senha@123"));

        assertEquals("token.jwt", response.accessToken());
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
    }

    @Test
    void shouldRejectWrongPassword() {
        UserAccount user = new UserAccount();
        user.setEmail("admin@cofrerh.local");
        user.setPasswordHash("hash");
        user.setRole(UserRole.ADMIN);
        user.setStatus(UserAccountStatus.ACTIVE);

        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(passwordService.matches("errada", "hash")).thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("admin@cofrerh.local", "errada")));
    }

    @Test
    void shouldRejectInactiveAccount() {
        UserAccount user = new UserAccount();
        user.setEmail("admin@cofrerh.local");
        user.setPasswordHash("hash");
        user.setRole(UserRole.ADMIN);
        user.setStatus(UserAccountStatus.BLOCKED);

        when(userAccountRepository.findByEmail("admin@cofrerh.local")).thenReturn(Optional.of(user));
        when(passwordService.matches("Senha@123", "hash")).thenReturn(true);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("admin@cofrerh.local", "Senha@123")));

        verify(jwtService, never()).generateAccessToken(any());
    }
}
