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

## Semana 2 — Refresh token rotativo e logout (item 4)

### 12. Refresh token opaco armazenado por hash
- **Decisão:** gerar refresh token aleatório (alta entropia), devolver o valor bruto ao cliente apenas uma vez e persistir somente o hash SHA-256 no banco.
- **Risco reduzido:** vazamento de tokens reutilizáveis caso o banco seja exposto (OWASP A02/A07).
- **Evidência:** `V4__create_refresh_tokens.sql`, `RefreshTokenService`.

### 13. Rotação de refresh token
- **Decisão:** a cada `POST /api/auth/refresh`, o token atual é revogado e substituído por um novo; o token antigo não pode ser reutilizado.
- **Risco reduzido:** reuso de refresh token roubado (OWASP A07).
- **Evidência:** `AuthService.refresh()`, `RefreshTokenService.rotate()`, testes de rotação e rejeição.

### 14. Revogação em caso de reuso detectado
- **Decisão:** se um refresh token já revogado for apresentado novamente, o serviço revoga os tokens ativos do usuário (sinal de possível roubo/replay).
- **Risco reduzido:** continuidade de sessão comprometida após roubo (OWASP A07).
- **Evidência:** `RefreshTokenService.rotate()` + teste `shouldRejectRevokedTokenAndRevokeActiveSessions`.
- **Limite:** estratégia simples por usuário; uma evolução seria família de tokens por dispositivo/sessão.

### 15. Logout por revogação
- **Decisão:** `POST /api/auth/logout` revoga o refresh token informado.
- **Risco reduzido:** sessões ativas após saída do usuário (OWASP A07).
- **Evidência:** `AuthController.logout()`, `AuthService.logout()`.

## Semana 3 — Proteção do login (MFA, lockout e rate limit)

### 16. MFA com TOTP
- **Decisão:** suportar TOTP (RFC 6238) com setup/confirm/verify; quando MFA está habilitado, o login com senha retorna desafio MFA e só emite tokens após código válido.
- **Risco reduzido:** tomada de conta por senha comprometida (OWASP A07).
- **Evidência:** `TotpService`, endpoints `/api/auth/mfa/setup|confirm|verify`, testes de MFA.
- **Limite:** segredo TOTP fica armazenado no banco (base de estudo); em produção, criptografar em repouso.

### 17. Bloqueio por tentativas inválidas
- **Decisão:** contabilizar falhas de autenticação por conta e bloquear temporariamente após limite configurável (`max-failed-attempts`, `lock-minutes`).
- **Risco reduzido:** força bruta/credential stuffing (OWASP A07).
- **Evidência:** campos `failed_login_attempts`/`locked_until` em `user_accounts`, `AuthService`, testes de lockout.

### 18. Rate limiting no login
- **Decisão:** limitar requisições por IP para `/api/auth/login` e `/api/auth/mfa/verify` (janela em memória).
- **Risco reduzido:** automação de tentativas de login (OWASP A07).
- **Evidência:** `LoginRateLimitFilter`.
- **Limite:** in-memory (instância única); para produção usar rate limit distribuído/gateway.

## Semana 4 — Autorização por perfil e dono

### 19. RBAC por rota
- **Decisão:** exigir autenticação JWT para rotas de negócio e restringir operações administrativas de funcionários aos perfis `ADMIN` e `RH`.
- **Risco reduzido:** acesso não autenticado e privilégio excessivo (OWASP A01/A07).
- **Evidência:** `SecurityConfig`, `JwtAuthenticationFilter`.

### 20. Regra de dono no servidor (anti-IDOR)
- **Decisão:** validar no servidor se o usuário autenticado pode acessar o recurso solicitado; `FUNCIONARIO`/`GESTOR` só acessam o próprio holerite (e funcionário só o próprio cadastro).
- **Risco reduzido:** IDOR/troca de ID para acessar salário de outro funcionário (OWASP A01).
- **Evidência:** `AccessControlService`, checagem em `PayrollService`/`EmployeeController`, testes `AccessControlServiceTest` e `PayrollServiceTest`.

### 21. Matriz de permissões explícita
- **Decisão:** documentar matriz de acesso por perfil e manter testes cobrindo cenários negados.
- **Risco reduzido:** regressão de autorização e ambiguidade de regra (OWASP A01).
- **Evidência:** seção "Matriz de permissões" no README e testes automatizados.

## Semana 5 — Endurecimento e testes

### 22. Headers de segurança
- **Decisão:** configurar headers defensivos (CSP restritiva, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, Referrer-Policy, Permissions-Policy, HSTS).
- **Risco reduzido:** hardening insuficiente/configuração insegura (OWASP A05).
- **Evidência:** `SecurityConfig`.

### 23. Testes de autorização na camada web
- **Decisão:** testar a matriz de permissões com MockMvc + JWT real, cobrindo 401/403/200.
- **Risco reduzido:** regressão de controle de acesso (OWASP A01).
- **Evidência:** `EmployeeAuthorizationTest`.

## Pipeline DevSecOps (base)

### 24. Automação de segurança no CI
- **Decisão:** adicionar GitHub Actions para build/testes, CodeQL (SAST), Gitleaks (segredos) e dependency review/Dependabot.
- **Risco reduzido:** regressões, segredos versionados e dependências vulneráveis (OWASP A06/A05).
- **Evidência:** `.github/workflows/ci.yml`, `codeql.yml`, `security.yml`, `.github/dependabot.yml`.
- **Limite:** sem DAST e sem política de bloqueio avançada; pipeline é ponto de partida.

## Relatórios de falha

- `docs/failure-reports/01-idor-holerite.md` (A01, branch `lab/01-idor-holerite`)
- `docs/failure-reports/02-segredo-jwt-hardcoded.md` (A02/A05, branch `lab/02-jwt-secret-hardcoded`)
- `docs/failure-reports/03-refresh-token-sem-rotacao.md` (A07, branch `lab/03-refresh-sem-rotacao`)

## Pendências (próximas semanas)

- Front simples (Semana 6) e material de apresentação.
- Aprofundar pipeline (DAST, política de merge, SBOM).
- Opcional: criptografar segredo TOTP em repouso.
