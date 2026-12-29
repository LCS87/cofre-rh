package com.cofrerh.api.repository;

import com.cofrerh.api.model.Payroll;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {
    List<Payroll> findByEmployeeIdOrderByReferenceMonthDesc(Long employeeId);
}
