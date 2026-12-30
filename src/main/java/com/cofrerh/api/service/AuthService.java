package com.cofrerh.api.service;

import com.cofrerh.api.dto.LoginRequest;
import com.cofrerh.api.dto.LoginResponse;
import com.cofrerh.api.dto.MfaConfirmRequest;
import com.cofrerh.api.dto.MfaSetupRequest;
import com.cofrerh.api.dto.MfaSetupResponse;
import com.cofrerh.api.dto.MfaVerifyRequest;
import com.cofrerh.api.dto.RefreshTokenRequest;
import com.cofrerh.api.exception.UnauthorizedException;
import com.cofrerh.api.model.UserAccount;
import com.cofrerh.api.model.UserAccountStatus;
import com.cofrerh.api.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Credenciais inválidas.";
    // Hash dummy para reduzir diferença de tempo quando o e-mail não existe.
    private static final String DUMMY_PASSWORD_HASH =
            "$argon2id$v=19$m=16384,t=2,p=1$YnfYIEOHinzHoPHarKs4Rw$RnMOgrIpUf10EEdDDAXkJ217jeQpTVZkKwZ5y+lbbFI";

    private final UserAccountRepository userAccountRepository;
    private final PasswordService passwordService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final TotpService totpService;
    private final int maxFailedAttempts;
    private final int lockMinutes;

    public AuthService(UserAccountRepository userAccountRepository,
                       PasswordService passwordService,
                       JwtService jwtService,
                       RefreshTokenService refreshTokenService,
                       TotpService totpService,
                       @Value("${app.security.login.max-failed-attempts:5}") int maxFailedAttempts,
                       @Value("${app.security.login.lock-minutes:15}") int lockMinutes) {
        this.userAccountRepository = userAccountRepository;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.totpService = totpService;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockMinutes = lockMinutes;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        UserAccount user = userAccountRepository.findByEmail(email).orElse(null);

        String hashToCheck = user != null ? user.getPasswordHash() : DUMMY_PASSWORD_HASH;
        boolean passwordMatches = passwordService.matches(request.password(), hashToCheck);

        if (user == null || !passwordMatches) {
            if (user != null) {
                registerFailedAttempt(user);
            }
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }

        validateAccountActive(user);
        validateNotLocked(user);
        resetFailedAttempts(user);

        if (user.isMfaEnabled()) {
            String challenge = jwtService.generateMfaChallengeToken(user);
            return LoginResponse.mfaChallenge(challenge);
        }

        return issueTokens(user);
    }

    @Transactional
    public LoginResponse verifyMfa(MfaVerifyRequest request) {
        String email;
        try {
            email = jwtService.extractMfaChallengeEmail(request.challengeToken());
        } catch (Exception e) {
            throw new UnauthorizedException("Desafio MFA inválido ou expirado.");
        }

        UserAccount user = userAccountRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));

        validateAccountActive(user);
        validateNotLocked(user);

        if (!user.isMfaEnabled() || user.getMfaSecret() == null) {
            throw new UnauthorizedException("MFA não está habilitado para esta conta.");
        }

        if (!totpService.verifyCode(user.getMfaSecret(), request.code())) {
            registerFailedAttempt(user);
            throw new UnauthorizedException("Código MFA inválido.");
        }

        resetFailedAttempts(user);
        return issueTokens(user);
    }

    @Transactional
    public MfaSetupResponse setupMfa(MfaSetupRequest request) {
        UserAccount user = authenticateWithPassword(request.email(), request.password());
        String secret = totpService.generateSecret();
        String otpauthUri = totpService.generateOtpAuthUri(secret, user.getEmail());
        return new MfaSetupResponse(secret, otpauthUri, "CofreRH");
    }

    @Transactional
    public void confirmMfa(MfaConfirmRequest request) {
        UserAccount user = authenticateWithPassword(request.email(), request.password());
        if (!totpService.verifyCode(request.secret(), request.code())) {
            throw new UnauthorizedException("Código MFA inválido.");
        }
        user.setMfaSecret(request.secret());
        user.setMfaEnabled(true);
    }

    @Transactional
    public LoginResponse refresh(RefreshTokenRequest request) {
        RefreshTokenService.RotatedRefreshToken rotated = refreshTokenService.rotate(request.refreshToken());
        UserAccount user = rotated.userAccount();

        validateAccountActive(user);

        String accessToken = jwtService.generateAccessToken(user);
        return buildResponse(user, accessToken, rotated.rawRefreshToken());
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        refreshTokenService.revoke(request.refreshToken());
    }

    private UserAccount authenticateWithPassword(String rawEmail, String rawPassword) {
        String email = normalizeEmail(rawEmail);
        UserAccount user = userAccountRepository.findByEmail(email).orElse(null);
        String hashToCheck = user != null ? user.getPasswordHash() : DUMMY_PASSWORD_HASH;
        boolean passwordMatches = passwordService.matches(rawPassword, hashToCheck);

        if (user == null || !passwordMatches) {
            if (user != null) {
                registerFailedAttempt(user);
            }
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        validateAccountActive(user);
        validateNotLocked(user);
        resetFailedAttempts(user);
        return user;
    }

    private LoginResponse issueTokens(UserAccount user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.createToken(user);
        return buildResponse(user, accessToken, refreshToken);
    }

    private void validateAccountActive(UserAccount user) {
        if (user.getStatus() != UserAccountStatus.ACTIVE) {
            throw new UnauthorizedException("Conta não está ativa. Contate o administrador.");
        }
    }

    private void validateNotLocked(UserAccount user) {
        if (user.isLocked()) {
            throw new UnauthorizedException("Conta temporariamente bloqueada por tentativas inválidas. Tente mais tarde.");
        }
    }

    private void registerFailedAttempt(UserAccount user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= maxFailedAttempts) {
            user.setLockedUntil(LocalDateTime.now().plusMinutes(lockMinutes));
        }
    }

    private void resetFailedAttempts(UserAccount user) {
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private LoginResponse buildResponse(UserAccount user, String accessToken, String refreshToken) {
        return LoginResponse.authenticated(
                accessToken,
                refreshToken,
                jwtService.getAccessTokenExpirationSeconds(),
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                user.getEmployee() != null ? user.getEmployee().getId() : null
        );
    }
}
