package com.cofrerh.api.service;

import com.cofrerh.api.config.JwtAuthenticationFilter.AuthenticatedUser;
import com.cofrerh.api.exception.ForbiddenException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AccessControlService {

    public AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            throw new ForbiddenException("Acesso negado.");
        }
        return user;
    }

    public void requireEmployeeReadAccess(Long employeeId) {
        AuthenticatedUser user = currentUser();
        if (user.isAdminOrRh() || user.hasRole("GESTOR")) {
            return;
        }
        requireOwner(employeeId, user);
    }

    public void requirePayrollAccess(Long employeeId) {
        AuthenticatedUser user = currentUser();
        if (user.isAdminOrRh()) {
            return;
        }
        requireOwner(employeeId, user);
    }

    private void requireOwner(Long employeeId, AuthenticatedUser user) {
        if (user.employeeId() == null || !user.employeeId().equals(employeeId)) {
            throw new ForbiddenException("Acesso negado.");
        }
    }
}
