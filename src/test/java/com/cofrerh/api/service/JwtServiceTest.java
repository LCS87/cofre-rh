package com.cofrerh.api.service;

import com.cofrerh.api.model.UserAccount;
import com.cofrerh.api.model.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "segredo-de-teste-com-pelo-menos-32-bytes-123456",
            15
    );

    @Test
    void shouldGenerateAndValidateToken() {
        UserAccount user = new UserAccount();
        user.setEmail("admin@cofrerh.local");
        user.setRole(UserRole.ADMIN);

        String token = jwtService.generateAccessToken(user);
        Claims claims = jwtService.parseAndValidate(token);

        assertEquals("admin@cofrerh.local", claims.getSubject());
        assertEquals("ADMIN", claims.get("role"));
        assertNotNull(claims.getExpiration());
    }

    @Test
    void shouldRejectTamperedToken() {
        UserAccount user = new UserAccount();
        user.setEmail("admin@cofrerh.local");
        user.setRole(UserRole.ADMIN);

        String token = jwtService.generateAccessToken(user);
        String tampered = token + "x";

        assertThrows(JwtException.class, () -> jwtService.parseAndValidate(tampered));
    }

    @Test
    void shouldRejectMissingSecretConfiguration() {
        assertThrows(IllegalStateException.class, () -> new JwtService("", 15));
        assertThrows(IllegalStateException.class, () -> new JwtService("curto", 15));
    }
}
