package com.cofrerh.api.service;

import com.cofrerh.api.exception.ForbiddenException;
import com.cofrerh.api.model.Employee;
import com.cofrerh.api.model.Payroll;
import com.cofrerh.api.repository.PayrollRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PayrollServiceTest {

    @Mock
    private PayrollRepository payrollRepository;

    @Mock
    private EmployeeService employeeService;

    @Mock
    private AccessControlService accessControlService;

    @InjectMocks
    private PayrollService payrollService;

    @Test
    void shouldRejectPayrollAccessWhenOwnerCheckFails() {
        Employee employee = new Employee();
        setId(employee, 20L);
        employee.setName("Outro");

        Payroll payroll = new Payroll();
        setId(payroll, 99L);
        payroll.setEmployee(employee);
        payroll.setReferenceMonth("2026-01");
        payroll.setGrossSalary(new BigDecimal("1000.00"));
        payroll.setDeductions(new BigDecimal("100.00"));
        payroll.setNetSalary(new BigDecimal("900.00"));
        payroll.setPaymentDate(LocalDate.of(2026, 1, 31));

        when(payrollRepository.findById(99L)).thenReturn(Optional.of(payroll));
        doThrow(new ForbiddenException("Acesso negado.")).when(accessControlService).requirePayrollAccess(20L);

        assertThrows(ForbiddenException.class, () -> payrollService.findById(99L));
        verify(accessControlService).requirePayrollAccess(20L);
    }

    private void setId(Object target, Long id) {
        try {
            var field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
