package com.cofrerh.api.service;

import com.cofrerh.api.dto.PayrollResponse;
import com.cofrerh.api.exception.ResourceNotFoundException;
import com.cofrerh.api.model.Payroll;
import com.cofrerh.api.repository.PayrollRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PayrollService {

    private final PayrollRepository payrollRepository;
    private final EmployeeService employeeService;
    private final AccessControlService accessControlService;

    public PayrollService(PayrollRepository payrollRepository, EmployeeService employeeService, AccessControlService accessControlService) {
        this.payrollRepository = payrollRepository;
        this.employeeService = employeeService;
        this.accessControlService = accessControlService;
    }

    @Transactional(readOnly = true)
    public List<PayrollResponse> findByEmployee(Long employeeId) {
        employeeService.getEmployeeOrThrow(employeeId);
        // VULNERABILIDADE (demo): sem validação de dono/ perfil -> IDOR (A01)
        return payrollRepository.findByEmployeeIdOrderByReferenceMonthDesc(employeeId).stream()
                .map(PayrollResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PayrollResponse findById(Long id) {
        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Holerite não encontrado."));
        // VULNERABILIDADE (demo): sem validação de dono/ perfil -> IDOR (A01)
        return PayrollResponse.from(payroll);
    }
}
