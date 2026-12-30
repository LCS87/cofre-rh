package com.cofrerh.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record MfaConfirmRequest(
        @NotBlank(message = "E-mail é obrigatório")
        @Email(message = "E-mail inválido")
        String email,

        @NotBlank(message = "Senha é obrigatória")
        String password,

        @NotBlank(message = "Segredo MFA é obrigatório")
        String secret,

        @NotBlank(message = "Código MFA é obrigatório")
        @Pattern(regexp = "^\\d{6}$", message = "Código MFA deve ter 6 dígitos")
        String code
) {
}
