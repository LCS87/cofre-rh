package com.cofrerh.api.service;

import com.cofrerh.api.config.JwtAuthenticationFilter.AuthenticatedUser;
import com.cofrerh.api.exception.ForbiddenException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccessControlServiceTest {

    private final AccessControlService accessControlService = new AccessControlService();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void adminCanAccessAnyPayroll() {
        authenticate(1L, "admin@cofrerh.local", "ADMIN", null);

        assertDoesNotThrow(() -> accessControlService.requirePayrollAccess(99L));
    }

    @Test
    void rhCanAccessAnyPayroll() {
        authenticate(2L, "rh@cofrerh.local", "RH", 5L);

        assertDoesNotThrow(() -> accessControlService.requirePayrollAccess(99L));
    }

    @Test
    void employeeCanAccessOwnPayroll() {
        authenticate(3L, "user@cofrerh.local", "FUNCIONARIO", 10L);

        assertDoesNotThrow(() -> accessControlService.requirePayrollAccess(10L));
    }

    @Test
    void employeeCannotAccessOtherPayroll() {
        authenticate(3L, "user@cofrerh.local", "FUNCIONARIO", 10L);

        assertThrows(ForbiddenException.class, () -> accessControlService.requirePayrollAccess(11L));
    }

    @Test
    void gestorCannotAccessOtherPayroll() {
        authenticate(4L, "gestor@cofrerh.local", "GESTOR", 4L);

        assertThrows(ForbiddenException.class, () -> accessControlService.requirePayrollAccess(2L));
    }

    @Test
    void employeeCannotReadOtherEmployeeRecord() {
        authenticate(3L, "user@cofrerh.local", "FUNCIONARIO", 10L);

        assertThrows(ForbiddenException.class, () -> accessControlService.requireEmployeeReadAccess(11L));
        assertDoesNotThrow(() -> accessControlService.requireEmployeeReadAccess(10L));
    }

    @Test
    void gestorCanReadEmployeeRecords() {
        authenticate(4L, "gestor@cofrerh.local", "GESTOR", 4L);

        assertDoesNotThrow(() -> accessControlService.requireEmployeeReadAccess(99L));
    }

    private void authenticate(Long userId, String email, String role, Long employeeId) {
        AuthenticatedUser principal = new AuthenticatedUser(userId, email, role, employeeId);
        var auth = new UsernamePasswordAuthenticationToken(principal, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
