package com.cofrerh.api.service;

import com.cofrerh.api.dto.LoginRequest;
import com.cofrerh.api.dto.LoginResponse;
import com.cofrerh.api.exception.UnauthorizedException;
import com.cofrerh.api.model.UserAccount;
import com.cofrerh.api.model.UserAccountStatus;
import com.cofrerh.api.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Credenciais inválidas.";
    // Hash dummy para reduzir diferença de tempo quando o e-mail não existe.
    private static final String DUMMY_PASSWORD_HASH =
            "$argon2id$v=19$m=16384,t=2,p=1$YnfYIEOHinzHoPHarKs4Rw$RnMOgrIpUf10EEdDDAXkJ217jeQpTVZkKwZ5y+lbbFI";

    private final UserAccountRepository userAccountRepository;
    private final PasswordService passwordService;
    private final JwtService jwtService;

    public AuthService(UserAccountRepository userAccountRepository,
                       PasswordService passwordService,
                       JwtService jwtService) {
        this.userAccountRepository = userAccountRepository;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        UserAccount user = userAccountRepository.findByEmail(email).orElse(null);

        String hashToCheck = user != null ? user.getPasswordHash() : DUMMY_PASSWORD_HASH;
        boolean passwordMatches = passwordService.matches(request.password(), hashToCheck);

        if (user == null || !passwordMatches) {
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }

        if (user.getStatus() != UserAccountStatus.ACTIVE) {
            throw new UnauthorizedException("Conta não está ativa. Contate o administrador.");
        }

        String token = jwtService.generateAccessToken(user);
        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds(),
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                user.getEmployee() != null ? user.getEmployee().getId() : null
        );
    }
}
