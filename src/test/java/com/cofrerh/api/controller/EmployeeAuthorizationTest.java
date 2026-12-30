package com.cofrerh.api.controller;

import com.cofrerh.api.config.JwtAuthenticationFilter;
import com.cofrerh.api.config.SecurityConfig;
import com.cofrerh.api.dto.EmployeeResponse;
import com.cofrerh.api.dto.PayrollResponse;
import com.cofrerh.api.exception.GlobalExceptionHandler;
import com.cofrerh.api.model.EmployeeStatus;
import com.cofrerh.api.model.UserAccount;
import com.cofrerh.api.model.UserRole;
import com.cofrerh.api.service.AccessControlService;
import com.cofrerh.api.service.EmployeeService;
import com.cofrerh.api.service.JwtService;
import com.cofrerh.api.service.PayrollService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = EmployeeController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class, JwtService.class, AccessControlService.class})
@TestPropertySource(properties = {
        "app.security.jwt.secret=test-secret-com-pelo-menos-32-bytes-123456",
        "app.security.jwt.access-token-expiration-minutes=15"
})
class EmployeeAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private EmployeeService employeeService;

    @MockitoBean
    private PayrollService payrollService;

    @Test
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldForbidFuncionarioFromListingEmployees() throws Exception {
        String token = tokenFor(10L, "bruno.lima@cofrerh.local", UserRole.FUNCIONARIO, 2L);

        mockMvc.perform(get("/api/employees").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminToListEmployees() throws Exception {
        when(employeeService.findAll()).thenReturn(List.of(sampleEmployee(1L)));
        String token = tokenFor(1L, "admin@cofrerh.local", UserRole.ADMIN, null);

        mockMvc.perform(get("/api/employees").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void shouldForbidFuncionarioFromReadingOtherEmployee() throws Exception {
        String token = tokenFor(10L, "bruno.lima@cofrerh.local", UserRole.FUNCIONARIO, 2L);

        mockMvc.perform(get("/api/employees/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowFuncionarioToReadOwnEmployee() throws Exception {
        when(employeeService.findById(2L)).thenReturn(sampleEmployee(2L));
        String token = tokenFor(10L, "bruno.lima@cofrerh.local", UserRole.FUNCIONARIO, 2L);

        mockMvc.perform(get("/api/employees/2").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void shouldForbidFuncionarioFromReadingOtherEmployeePayrolls() throws Exception {
        when(payrollService.findByEmployee(1L)).thenThrow(new com.cofrerh.api.exception.ForbiddenException("Acesso negado."));
        String token = tokenFor(10L, "bruno.lima@cofrerh.local", UserRole.FUNCIONARIO, 2L);

        mockMvc.perform(get("/api/employees/1/payrolls").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowAdminToReadAnyPayrollList() throws Exception {
        when(payrollService.findByEmployee(1L)).thenReturn(List.of(samplePayroll(1L, 1L)));
        String token = tokenFor(1L, "admin@cofrerh.local", UserRole.ADMIN, null);

        mockMvc.perform(get("/api/employees/1/payrolls").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String tokenFor(Long userId, String email, UserRole role, Long employeeId) {
        UserAccount user = new UserAccount();
        setField(user, "id", userId);
        user.setEmail(email);
        user.setRole(role);
        if (employeeId != null) {
            com.cofrerh.api.model.Employee employee = new com.cofrerh.api.model.Employee();
            setField(employee, "id", employeeId);
            user.setEmployee(employee);
        }
        return jwtService.generateAccessToken(user);
    }

    private EmployeeResponse sampleEmployee(Long id) {
        return new EmployeeResponse(id, "Nome", "nome@cofrerh.local", "000.000.000-00", "TI", "Dev",
                LocalDate.of(2024, 1, 1), EmployeeStatus.ACTIVE, LocalDateTime.now(), LocalDateTime.now());
    }

    private PayrollResponse samplePayroll(Long id, Long employeeId) {
        return new PayrollResponse(id, employeeId, "Nome", "2026-01",
                new BigDecimal("1000.00"), new BigDecimal("100.00"), new BigDecimal("900.00"), LocalDate.of(2026, 1, 31));
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
