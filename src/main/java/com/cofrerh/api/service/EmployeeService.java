package com.cofrerh.api.service;

import com.cofrerh.api.dto.EmployeeRequest;
import com.cofrerh.api.dto.EmployeeResponse;
import com.cofrerh.api.exception.BusinessException;
import com.cofrerh.api.exception.ResourceNotFoundException;
import com.cofrerh.api.model.Employee;
import com.cofrerh.api.model.EmployeeStatus;
import com.cofrerh.api.repository.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> findAll() {
        return employeeRepository.findAll().stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse findById(Long id) {
        return EmployeeResponse.from(getEmployeeOrThrow(id));
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        validateUniqueness(request.email(), request.cpf(), null);

        Employee employee = new Employee();
        applyRequest(employee, request);
        Employee saved = employeeRepository.save(employee);
        return EmployeeResponse.from(saved);
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = getEmployeeOrThrow(id);
        validateUniqueness(request.email(), request.cpf(), id);
        applyRequest(employee, request);
        return EmployeeResponse.from(employee);
    }

    @Transactional
    public void delete(Long id) {
        Employee employee = getEmployeeOrThrow(id);
        employeeRepository.delete(employee);
    }

    public Employee getEmployeeOrThrow(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Funcionário não encontrado."));
    }

    private void applyRequest(Employee employee, EmployeeRequest request) {
        employee.setName(request.name().trim());
        employee.setEmail(request.email().trim().toLowerCase());
        employee.setCpf(request.cpf().trim());
        employee.setDepartment(request.department().trim());
        employee.setPosition(request.position().trim());
        employee.setHireDate(request.hireDate());
        employee.setStatus(request.status() != null ? request.status() : EmployeeStatus.ACTIVE);
    }

    private void validateUniqueness(String email, String cpf, Long currentId) {
        String normalizedEmail = email.trim().toLowerCase();
        String normalizedCpf = cpf.trim();

        boolean emailExists = currentId == null
                ? employeeRepository.existsByEmail(normalizedEmail)
                : employeeRepository.existsByEmailAndIdNot(normalizedEmail, currentId);
        if (emailExists) {
            throw new BusinessException("Já existe um funcionário cadastrado com este e-mail.");
        }

        boolean cpfExists = currentId == null
                ? employeeRepository.existsByCpf(normalizedCpf)
                : employeeRepository.existsByCpfAndIdNot(normalizedCpf, currentId);
        if (cpfExists) {
            throw new BusinessException("Já existe um funcionário cadastrado com este CPF.");
        }
    }
}
