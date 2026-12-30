package com.cofrerh.api.service;

import com.cofrerh.api.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordServiceTest {

    private final PasswordService passwordService = new PasswordService(Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8());

    @Test
    void shouldHashAndVerifyPassword() {
        String raw = "Senha@123";
        String hash = passwordService.hash(raw);

        assertNotEquals(raw, hash);
        assertTrue(passwordService.matches(raw, hash));
        assertFalse(passwordService.matches("senha-errada", hash));
    }

    @Test
    void shouldRejectWeakPassword() {
        assertThrows(BusinessException.class, () -> passwordService.hash("123"));
        assertThrows(BusinessException.class, () -> passwordService.hash("somente-letras"));
        assertThrows(BusinessException.class, () -> passwordService.hash("12345678"));
    }
}
