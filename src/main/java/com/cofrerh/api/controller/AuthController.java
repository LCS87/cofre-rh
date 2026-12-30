package com.cofrerh.api.controller;

import com.cofrerh.api.dto.LoginRequest;
import com.cofrerh.api.dto.LoginResponse;
import com.cofrerh.api.dto.MfaConfirmRequest;
import com.cofrerh.api.dto.MfaSetupRequest;
import com.cofrerh.api.dto.MfaSetupResponse;
import com.cofrerh.api.dto.MfaVerifyRequest;
import com.cofrerh.api.dto.RefreshTokenRequest;
import com.cofrerh.api.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/mfa/setup")
    public ResponseEntity<MfaSetupResponse> setupMfa(@Valid @RequestBody MfaSetupRequest request) {
        return ResponseEntity.ok(authService.setupMfa(request));
    }

    @PostMapping("/mfa/confirm")
    public ResponseEntity<Map<String, String>> confirmMfa(@Valid @RequestBody MfaConfirmRequest request) {
        authService.confirmMfa(request);
        return ResponseEntity.ok(Map.of("message", "MFA habilitado com sucesso."));
    }

    @PostMapping("/mfa/verify")
    public ResponseEntity<LoginResponse> verifyMfa(@Valid @RequestBody MfaVerifyRequest request) {
        return ResponseEntity.ok(authService.verifyMfa(request));
    }
}
