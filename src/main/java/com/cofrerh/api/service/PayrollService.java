package com.cofrerh.api.service;

import com.cofrerh.api.dto.PayrollResponse;
import com.cofrerh.api.exception.ResourceNotFoundException;
import com.cofrerh.api.repository.PayrollRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PayrollService {

    private final PayrollRepository payrollRepository;
    private final EmployeeService employeeService;

    public PayrollService(PayrollRepository payrollRepository, EmployeeService employeeService) {
        this.payrollRepository = payrollRepository;
        this.employeeService = employeeService;
    }

    @Transactional(readOnly = true)
    public List<PayrollResponse> findByEmployee(Long employeeId) {
        employeeService.getEmployeeOrThrow(employeeId);
        return payrollRepository.findByEmployeeIdOrderByReferenceMonthDesc(employeeId).stream()
                .map(PayrollResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PayrollResponse findById(Long id) {
        return payrollRepository.findById(id)
                .map(PayrollResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Holerite não encontrado."));
    }
}
