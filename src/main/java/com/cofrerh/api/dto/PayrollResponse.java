package com.cofrerh.api.dto;

import com.cofrerh.api.model.Payroll;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PayrollResponse(
        Long id,
        Long employeeId,
        String employeeName,
        String referenceMonth,
        BigDecimal grossSalary,
        BigDecimal deductions,
        BigDecimal netSalary,
        LocalDate paymentDate
) {
    public static PayrollResponse from(Payroll payroll) {
        return new PayrollResponse(
                payroll.getId(),
                payroll.getEmployee().getId(),
                payroll.getEmployee().getName(),
                payroll.getReferenceMonth(),
                payroll.getGrossSalary(),
                payroll.getDeductions(),
                payroll.getNetSalary(),
                payroll.getPaymentDate()
        );
    }
}
