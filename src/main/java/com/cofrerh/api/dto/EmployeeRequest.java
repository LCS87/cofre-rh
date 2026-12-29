package com.cofrerh.api.dto;

import com.cofrerh.api.model.EmployeeStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EmployeeRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 120, message = "Nome deve ter no máximo 120 caracteres")
        String name,

        @NotBlank(message = "E-mail é obrigatório")
        @Email(message = "E-mail inválido")
        @Size(max = 160, message = "E-mail deve ter no máximo 160 caracteres")
        String email,

        @NotBlank(message = "CPF é obrigatório")
        @Pattern(regexp = "^\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}$", message = "CPF deve estar no formato 000.000.000-00")
        String cpf,

        @NotBlank(message = "Departamento é obrigatório")
        @Size(max = 80, message = "Departamento deve ter no máximo 80 caracteres")
        String department,

        @NotBlank(message = "Cargo é obrigatório")
        @Size(max = 80, message = "Cargo deve ter no máximo 80 caracteres")
        String position,

        @NotNull(message = "Data de admissão é obrigatória")
        LocalDate hireDate,

        EmployeeStatus status
) {
}
