package com.cofrerh.api.service;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TotpServiceTest {

    private final TotpService totpService = new TotpService();

    @Test
    void shouldGenerateAndVerifyCode() {
        String secret = totpService.generateSecret();
        long window = Instant.now().getEpochSecond() / 30;
        String code = totpService.generateCode(secret, window);

        assertNotNull(secret);
        assertTrue(code.matches("\\d{6}"));
        assertTrue(totpService.verifyCode(secret, code));
    }

    @Test
    void shouldRejectInvalidCode() {
        String secret = totpService.generateSecret();

        assertFalse(totpService.verifyCode(secret, "000000"));
        assertFalse(totpService.verifyCode(secret, "abc123"));
        assertFalse(totpService.verifyCode(secret, null));
    }

    @Test
    void shouldGenerateOtpAuthUri() {
        String uri = totpService.generateOtpAuthUri("ABCDEF234567", "admin@cofrerh.local");

        assertTrue(uri.startsWith("otpauth://totp/CofreRH:admin@cofrerh.local"));
        assertTrue(uri.contains("secret=ABCDEF234567"));
    }
}
