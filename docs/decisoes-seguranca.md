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

## Semana 2 — Modelagem de credenciais e hash (itens 1 e 2)

### 6. Modelagem de credenciais separada de funcionário
- **Decisão:** criar tabela `user_accounts` para credenciais/perfil, com vínculo opcional (`employee_id`) ao cadastro de funcionário.
- **Risco reduzido:** mistura de responsabilidades entre dados cadastrais e autenticação; facilita controle por perfil e por dono (OWASP A01/A07).
- **Evidência:** `V3__create_user_accounts.sql`, entidade `UserAccount`, enum `UserRole`.
- **Limite:** ainda não há endpoints de autenticação; contas seed são apenas para desenvolvimento local.

### 7. Hash de senha com Argon2id
- **Decisão:** usar `Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()` via `PasswordService`.
- **Risco reduzido:** comprometimento de senhas em caso de vazamento do banco (OWASP A02/A07).
- **Evidência:** `SecurityBeansConfig`, `PasswordService`, teste `PasswordServiceTest`.
- **Limite:** parâmetros padrão são um ponto de partida; calibrar custo conforme ambiente de produção.

### 8. Política mínima de senha
- **Decisão:** exigir mínimo de 8 caracteres, com letras e números.
- **Risco reduzido:** senhas fracas/triviais (OWASP A07).
- **Evidência:** `PasswordService.validatePasswordPolicy()`.
- **Limite:** política simples; pode evoluir para bloqueio de senhas comuns e verificação de comprometimento.

## Semana 2 — Login com JWT (item 3)

### 9. Access token JWT curto
- **Decisão:** emitir JWT assinado (HS256) com expiração curta (padrão 15 min), contendo `sub` (e-mail), `role`, `uid` e `employeeId` quando existir.
- **Risco reduzido:** sessão longa/sem controle e segredo de assinatura exposto (OWASP A02/A07).
- **Evidência:** `JwtService`, `AuthController` (`POST /api/auth/login`), configuração `JWT_SECRET`/`JWT_ACCESS_TOKEN_EXPIRATION_MINUTES`.
- **Limite:** segredo HS256 é compartilhado; em cenários maiores considerar rotação de chave/algoritmo assimétrico.

### 10. Falha de login sem enumeração de usuário
- **Decisão:** retornar mensagem genérica (`Credenciais inválidas`) para e-mail inexistente ou senha incorreta; executar verificação com hash dummy quando usuário não existe.
- **Risco reduzido:** enumeração de contas por resposta/tempo (OWASP A07).
- **Evidência:** `AuthService` + teste de e-mail inexistente.
- **Limite:** mitigação básica; rate limiting e bloqueio por tentativas virão na Semana 3.

### 11. Spring Security em modo stateless (base)
- **Decisão:** habilitar `spring-boot-starter-security` com sessão stateless, CSRF desabilitado para API, e rotas liberadas temporariamente até a Semana 4.
- **Risco reduzido:** configuração padrão acidental (form login/session) e preparação para autorização futura (OWASP A05).
- **Evidência:** `SecurityConfig`.
- **Limite:** rotas de negócio ainda estão `permitAll` até implementação de RBAC/dono (Semana 4).

## Pendências (próximas semanas)

- Refresh token rotativo + logout (Semana 2, item 4).
- MFA TOTP, bloqueio por tentativas e rate limiting (Semana 3).
- Autorização por perfil e por dono do registro (Semana 4).
- Headers de segurança e testes de acesso indevido (Semana 5).
