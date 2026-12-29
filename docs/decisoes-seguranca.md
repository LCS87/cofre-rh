# Decisões de segurança

Registro das decisões de segurança tomadas durante o desenvolvimento. O objetivo é mostrar o raciocínio, não apenas o resultado.

## Semana 1 — Base

### 1. Segredos fora do código
- **Decisão:** credenciais e configurações sensíveis são lidas por variáveis de ambiente (`.env` local, não versionado).
- **Risco reduzido:** vazamento de credenciais em repositório (OWASP A05/A07).
- **Evidência:** `.env.example` versionado, `.env` no `.gitignore`, `docker-compose.yml` exige `POSTGRES_PASSWORD`.
- **Limite:** em produção, o ideal é usar cofre de segredos (ex.: Vault, AWS Secrets Manager, Azure Key Vault).

### 2. Validação de entrada na borda da API
- **Decisão:** DTOs de entrada usam Bean Validation (`@NotBlank`, `@Email`, `@Pattern`, `@Size`).
- **Risco reduzido:** dados malformados e inconsistentes chegando à camada de negócio (OWASP A03/A04).
- **Evidência:** `EmployeeRequest` valida formato de CPF, e-mail, tamanhos e obrigatoriedade.
- **Limite:** validação não substitui autorização; regras de dono/perfil virão nas próximas semanas.

### 3. Erros sem vazamento interno
- **Decisão:** handler global retorna mensagens controladas; stack trace não é exposto.
- **Risco reduzido:** disclosure de informações internas (OWASP A05).
- **Evidência:** `GlobalExceptionHandler` mapeia erros esperados e usa mensagem genérica para falhas inesperadas.
- **Limite:** falta logging estruturado e correlação de requisições (planejado).

### 4. Schema controlado por migração
- **Decisão:** Flyway versiona o schema; Hibernate em modo `validate`.
- **Risco reduzido:** drift de schema e alterações acidentais em banco (OWASP A05).
- **Evidência:** `V1__create_tables.sql`, `V2__seed_fake_data.sql`, `ddl-auto: validate`.

### 5. Dados fictícios
- **Decisão:** seed usa domínio `.local`, CPFs fictícios e salários de exemplo.
- **Risco reduzido:** exposição de dados pessoais reais.
- **Evidência:** `V2__seed_fake_data.sql`.

## Pendências (próximas semanas)

- Hash de senha com Argon2/BCrypt (Semana 2).
- JWT + refresh token rotativo + logout (Semana 2).
- MFA TOTP, bloqueio por tentativas e rate limiting (Semana 3).
- Autorização por perfil e por dono do registro (Semana 4).
- Headers de segurança e testes de acesso indevido (Semana 5).
