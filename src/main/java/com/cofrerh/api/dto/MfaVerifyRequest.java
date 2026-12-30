package com.cofrerh.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record MfaVerifyRequest(
        @NotBlank(message = "Challenge token é obrigatório")
        String challengeToken,

        @NotBlank(message = "Código MFA é obrigatório")
        @Pattern(regexp = "^\\d{6}$", message = "Código MFA deve ter 6 dígitos")
        String code
) {
}
