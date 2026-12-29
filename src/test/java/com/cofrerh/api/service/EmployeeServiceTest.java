package com.cofrerh.api.service;

import com.cofrerh.api.dto.EmployeeRequest;
import com.cofrerh.api.exception.BusinessException;
import com.cofrerh.api.model.EmployeeStatus;
import com.cofrerh.api.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private EmployeeService employeeService;

    @Test
    void shouldRejectDuplicateEmailOnCreate() {
        EmployeeRequest request = new EmployeeRequest(
                "Ana Souza",
                "ana.souza@cofrerh.local",
                "000.000.001-91",
                "RH",
                "Analista",
                LocalDate.of(2024, 1, 10),
                EmployeeStatus.ACTIVE
        );

        when(employeeRepository.existsByEmail("ana.souza@cofrerh.local")).thenReturn(true);

        assertThrows(BusinessException.class, () -> employeeService.create(request));
    }
}
