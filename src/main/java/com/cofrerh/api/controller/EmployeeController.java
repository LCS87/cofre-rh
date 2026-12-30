package com.cofrerh.api.controller;

import com.cofrerh.api.dto.EmployeeRequest;
import com.cofrerh.api.dto.EmployeeResponse;
import com.cofrerh.api.dto.PayrollResponse;
import com.cofrerh.api.service.AccessControlService;
import com.cofrerh.api.service.EmployeeService;
import com.cofrerh.api.service.PayrollService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final PayrollService payrollService;
    private final AccessControlService accessControlService;

    public EmployeeController(EmployeeService employeeService, PayrollService payrollService, AccessControlService accessControlService) {
        this.employeeService = employeeService;
        this.payrollService = payrollService;
        this.accessControlService = accessControlService;
    }

    @GetMapping
    public ResponseEntity<List<EmployeeResponse>> list() {
        return ResponseEntity.ok(employeeService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getById(@PathVariable Long id) {
        accessControlService.requireEmployeeReadAccess(id);
        return ResponseEntity.ok(employeeService.findById(id));
    }

    @GetMapping("/{id}/payrolls")
    public ResponseEntity<List<PayrollResponse>> listPayrolls(@PathVariable Long id) {
        return ResponseEntity.ok(payrollService.findByEmployee(id));
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request,
                                                   UriComponentsBuilder uriBuilder) {
        EmployeeResponse created = employeeService.create(request);
        URI location = uriBuilder.path("/api/employees/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> update(@PathVariable Long id,
                                                   @Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.ok(employeeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
