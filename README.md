# Cofre RH

API de gestão de funcionários e folha de pagamento, construída com Java e Spring Boot, com foco em **Segurança de Aplicações (AppSec)**.

O projeto simula um sistema de RH com dados sensíveis (cadastro de funcionários e holerites). Esse contexto permite demonstrar, de forma prática, controles de segurança comuns em sistemas reais: autenticação forte, autorização por perfil e por dono do registro, proteção contra abuso de login, validação de entrada e rastreabilidade de decisões técnicas.

> **Status:** Semanas 1–5 (base técnica) implementadas: API, autenticação (JWT + refresh rotativo + MFA), proteção de login, autorização por perfil/dono e endurecimento inicial com testes de autorização.

## Objetivos do projeto

- Construir uma API Java/Spring Boot com boas práticas de segurança desde a base.
- Demonstrar raciocínio de AppSec, não apenas código funcionando.
- Documentar controles, riscos, decisões e limites de forma transparente.
- Evoluir o projeto em etapas pequenas, com testes e evidências.

## O que já existe

- Projeto Spring Boot (Java 21, Maven).
- PostgreSQL via Docker Compose.
- Migrações de banco com Flyway.
- Entidades e API inicial de funcionários e holerites.
- Dados fictícios para desenvolvimento local.
- Configuração por variáveis de ambiente (sem segredos no repositório).
- Tratamento de erros sem exposição de stack trace.
- Modelagem de credenciais (`user_accounts`) com perfis (`ADMIN`, `RH`, `GESTOR`, `FUNCIONARIO`) e vínculo opcional com funcionário.
- Hash de senha com **Argon2id** (`spring-security-crypto` + BouncyCastle) e política mínima de senha.
- Login com **JWT** (access token curto) em `POST /api/auth/login`.
- **Refresh token rotativo** (`POST /api/auth/refresh`) e **logout** (`POST /api/auth/logout`) com invalidação do token anterior.
- **MFA (TOTP)**: setup, confirmação e verificação de segundo fator no login.
- **Proteção contra força bruta**: bloqueio temporário por tentativas inválidas e rate limiting no endpoint de login.
- **Autorização por perfil e dono**: RBAC por rota + verificação de ownership para impedir acesso a dados de outro funcionário (anti-IDOR).
- **Headers de segurança** e testes automatizados de autorização (MockMvc) cobrindo cenários da matriz.

## Roadmap (nível júnior)

| Semana | Foco | Entrega prevista | Status |
|---|---|---|---|
| 1 | Base | Projeto, PostgreSQL, Flyway, entidades, dados fictícios e segredos em variáveis de ambiente | Concluída |
| 2 | Autenticação | Senhas com Argon2/BCrypt, login com JWT, refresh token rotativo e logout | Concluída |
| 3 | Proteção do login | MFA com TOTP, bloqueio por tentativas e rate limiting | Concluída |
| 4 | Autorização | Perfis admin/RH/gestor/funcionário, regra por dono do registro e matriz de permissões | Concluída (base) |
| 5 | Endurecimento e testes | Validação, erros seguros, headers de segurança e testes de acesso indevido | Concluída (base) |
| 6 | Front e apresentação | Telas de login/MFA/holerite, README final, diagrama e vídeo de demonstração | Planejada |

## Arquitetura (base atual)

```text
Cliente (HTTP)
   |
   v
Controllers (API REST)
   |
   v
Services (regras de negócio)
   |
   v
Repositories (Spring Data JPA)
   |
   v
PostgreSQL (Docker) + Flyway (migrações)
```

### Estrutura do projeto

```text
src/main/java/com/cofrerh/api
├── controller/   # Endpoints REST
├── service/      # Regras de negócio
├── repository/   # Acesso a dados (JPA)
├── model/        # Entidades
├── dto/          # Contratos de entrada/saída
└── exception/    # Erros de negócio e handler global

src/main/resources
├── application.yml
└── db/migration/ # Scripts Flyway (schema + seed)
```

## Como executar localmente

### Pré-requisitos

- Java 21
- Maven 3.9+
- Docker e Docker Compose

### 1) Configurar variáveis de ambiente

Copie o arquivo de exemplo e ajuste a senha local:

```bash
cp .env.example .env
```

No Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

Edite o `.env` e defina uma senha para o banco. O `docker-compose.yml` exige `POSTGRES_PASSWORD`.

### 2) Subir o PostgreSQL

```bash
docker compose --env-file .env up -d
```

### 3) Rodar a API

Linux/macOS:

```bash
export $(grep -v '^#' .env | xargs)
./mvnw spring-boot:run
```

Windows PowerShell (sessão atual):

```powershell
Get-Content .env | Where-Object { $_ -and $_ -notmatch '^#' } | ForEach-Object {
  $name, $value = $_ -split '=', 2
  [System.Environment]::SetEnvironmentVariable($name, $value, 'Process')
}
mvn spring-boot:run
```

A API sobe por padrão em `http://localhost:8080`.

### 4) Verificação rápida

Contas fictícias (seed local, senha de desenvolvimento: `Senha@123`): `admin@cofrerh.local` (ADMIN), `elisa.rocha@cofrerh.local` (RH), `diego.ferreira@cofrerh.local` (GESTOR), `bruno.lima@cofrerh.local` (FUNCIONARIO).

```bash
curl http://localhost:8080/actuator/health

# login (admin de desenvolvimento)
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@cofrerh.local","password":"Senha@123"}'

# usar o accessToken retornado
curl http://localhost:8080/api/employees \
  -H "Authorization: Bearer <ACCESS_TOKEN>"
```

## Endpoints

| Método | Rota | Descrição | Acesso |
|---|---|---|---|
| GET | `/api/employees` | Lista funcionários | ADMIN, RH, GESTOR |
| GET | `/api/employees/{id}` | Busca funcionário por ID | ADMIN, RH, GESTOR ou o próprio |
| POST | `/api/employees` | Cadastra funcionário | ADMIN, RH |
| PUT | `/api/employees/{id}` | Atualiza funcionário | ADMIN, RH |
| DELETE | `/api/employees/{id}` | Remove funcionário | ADMIN, RH |
| GET | `/api/employees/{id}/payrolls` | Lista holerites do funcionário | ADMIN, RH ou o próprio |
| GET | `/api/payrolls/{id}` | Busca holerite por ID | ADMIN, RH ou o próprio |
| POST | `/api/auth/login` | Autentica usuário e retorna tokens (ou desafio MFA) | Público |
| POST | `/api/auth/refresh` | Rotaciona refresh token e retorna novo par de tokens | Público (token válido) |
| POST | `/api/auth/logout` | Revoga refresh token (logout) | Público (token válido) |
| POST | `/api/auth/mfa/setup` | Gera segredo/otpauth URI para TOTP (requer senha) | Público (requer credenciais) |
| POST | `/api/auth/mfa/confirm` | Confirma código TOTP e habilita MFA | Público (requer credenciais) |
| POST | `/api/auth/mfa/verify` | Valida desafio MFA + código TOTP e emite tokens | Público (challenge válido) |
| GET | `/actuator/health` | Health check | Público |

## Matriz de permissões (Semana 4)

| Ação | ADMIN | RH | GESTOR | FUNCIONARIO |
|---|:---:|:---:|:---:|:---:|
| Listar funcionários | ✅ | ✅ | ✅ | ❌ |
| Ver funcionário por ID | ✅ | ✅ | ✅ | Somente próprio |
| Criar/editar/remover funcionário | ✅ | ✅ | ❌ | ❌ |
| Listar holerites de um funcionário | ✅ | ✅ | Somente próprio | Somente próprio |
| Ver holerite por ID | ✅ | ✅ | Somente próprio | Somente próprio |

**Regra de dono (anti-IDOR):** mesmo autenticado, um usuário `FUNCIONARIO`/`GESTOR` não acessa holerite de outro funcionário ao trocar o ID na URL. A validação é feita no servidor (`AccessControlService`).

### Exemplo de criação de funcionário (perfil ADMIN/RH)

```bash
curl -X POST http://localhost:8080/api/employees \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ACCESS_TOKEN_ADMIN_OU_RH>" \
  -d '{
    "name": "Marina Alves",
    "email": "marina.alves@cofrerh.local",
    "cpf": "000.000.006-04",
    "department": "Financeiro",
    "position": "Assistente",
    "hireDate": "2024-05-02",
    "status": "ACTIVE"
  }'
```

## Modelo de dados (base)

### `employees`
- Dados cadastrais: nome, e-mail, CPF, departamento, cargo, data de admissão.
- `status` controlado (`ACTIVE` / `INACTIVE`).
- E-mail e CPF únicos.

### `payrolls`
- Holerite mensal vinculado a um funcionário.
- Competência (`reference_month`), salário bruto, descontos, líquido e data de pagamento.
- Restrição de unicidade por funcionário + competência.

Os dados carregados pelo Flyway são **fictícios** e existem apenas para desenvolvimento local.

## Decisões de segurança já aplicadas

| Decisão | Por quê | Risco reduzido |
|---|---|---|
| Segredos fora do código (`.env`, variáveis de ambiente) | Evita vazar credenciais no Git e facilita configuração por ambiente | Exposição de segredos (OWASP A02/A05) |
| `.env` ignorado e `.env.example` versionado | Documenta configuração sem publicar valores reais | Vazamento acidental de credenciais |
| Validação de entrada com Bean Validation | Rejeita dados inválidos cedo e padroniza contratos | Entrada malformada/injeção de dados inconsistentes (OWASP A03) |
| Erros sem stack trace para o cliente | Evita expor detalhes internos da aplicação | Exposição de informação sensível (OWASP A05) |
| `ddl-auto: validate` + Flyway | O schema é controlado por migrações, não gerado automaticamente | Mudanças acidentais de schema/configuração insegura |
| Usuário/senha do banco obrigatórios por ambiente | Evita credenciais hardcoded no código | Credenciais embutidas (OWASP A07/A05) |
| Dependência `spring-boot-starter-validation` | Validação declarativa nos DTOs de entrada | Dados inválidos chegando à regra de negócio |
| Hash de senha com Argon2id | Evita armazenar senha em texto ou com hash fraco | Exposição de credenciais em vazamento de banco (OWASP A02/A07) |
| Política mínima de senha (tamanho + letras + números) | Reduz senhas triviais no cadastro/troca | Autenticação fraca (OWASP A07) |
| JWT com expiração curta e segredo externo | Limita janela de uso de token e evita segredo hardcoded | Sessão comprometida / segredo exposto (OWASP A02/A07) |
| Resposta genérica em falha de login + hash dummy | Reduz enumeração de usuários por diferença de resposta/tempo | User enumeration (OWASP A07) |
| Refresh token opaco com hash no banco | Evita expor token reutilizável em caso de vazamento do banco | Roubo/reuso de sessão (OWASP A07) |
| Rotação e revogação de refresh token | Token antigo deixa de valer; reuso revoga sessões ativas do usuário | Reuso de token roubado (OWASP A07) |
| MFA com TOTP | Exige segundo fator para contas habilitadas | Tomada de conta por senha vazada (OWASP A07) |
| Bloqueio por tentativas + rate limiting | Dificulta automação de brute force | Força bruta/credential stuffing (OWASP A07) |
| RBAC por rota + validação de dono no servidor | Restringe ações por perfil e impede troca de ID (IDOR) | Acesso indevido a dados sensíveis (OWASP A01) |

## Mapeamento inicial: controles x OWASP Top 10

> Mapeamento inicial da base. Será expandido conforme autenticação, autorização e pipeline forem implementados.

| Controle | Status | OWASP Top 10 (2021) | Observação |
|---|---|---|---|
| Segredos em variáveis de ambiente / sem senha hardcoded | Implementado (base) | A05 Security Misconfiguration, A07 Identification and Authentication Failures | `.env` fora do Git; `.env.example` sem segredo real |
| Validação de entrada (DTO + Bean Validation) | Implementado (base) | A03 Injection, A04 Insecure Design | Primeira camada; regras de negócio complementam |
| Respostas de erro sem detalhes internos | Implementado (base) | A05 Security Misconfiguration | Handler global retorna mensagens seguras |
| Migrações versionadas (Flyway) | Implementado (base) | A05 Security Misconfiguration | Mudanças de schema rastreáveis |
| Senhas com Argon2id (hash) | Implementado (início Semana 2) | A02 Cryptographic Failures, A07 Identification and Authentication Failures | `PasswordService` + `Argon2PasswordEncoder`; seed local usa hash fictício |
| JWT (access token) no login | Implementado (Semana 2) | A07 Identification and Authentication Failures | Token curto, assinado (HS256), segredo via env |
| Refresh token rotativo + logout | Implementado (Semana 2) | A07 Identification and Authentication Failures | Refresh opaco, hash SHA-256 no banco, rotação e revogação |
| MFA (TOTP) | Implementado (Semana 3) | A07 Identification and Authentication Failures | Setup/confirm/verify com TOTP (RFC 6238) |
| Bloqueio por tentativas + rate limiting | Implementado (Semana 3) | A07 Identification and Authentication Failures | Lockout por falhas no banco + filtro de rate limit no login |
| Controle de acesso por perfil e dono do registro (RBAC + anti-IDOR) | Implementado (Semana 4) | A01 Broken Access Control | SecurityConfig + `AccessControlService` |
| Headers de segurança (CSP, HSTS, no-referrer, frame deny etc.) | Implementado (Semana 5) | A05 Security Misconfiguration | `SecurityConfig.headers()` |
| Testes automatizados de acesso indevido | Implementado (base Semana 4) | A01 Broken Access Control | Testes de `AccessControlService`/`PayrollService` |
| Pipeline DevSecOps (SAST/SCA/segredos) | Implementado (base) | A06 Vulnerable and Outdated Components, A05 Security Misconfiguration | GitHub Actions: CI, CodeQL, Gitleaks, dependency review, Dependabot |

## Pipeline DevSecOps (GitHub Actions)

O repositório inclui workflows em `.github/workflows/`:

- **CI** (`ci.yml`): build e testes (`mvn -B verify`) em push/PR.
- **CodeQL** (`codeql.yml`): análise estática (SAST) para Java.
- **Security Checks** (`security.yml`): scan de segredos (Gitleaks) e dependency review em PRs.
- **Dependabot** (`.github/dependabot.yml`): atualizações semanais para Maven e GitHub Actions.

> O pipeline mostra evidências de segurança automatizada. Ele não substitui revisão manual, modelagem de ameaças ou testes de autorização.

## Relatórios de falha (AppSec)

Relatórios controlados (ambiente de estudo) com vulnerabilidade, impacto e correção:

- [`docs/failure-reports/01-idor-holerite.md`](docs/failure-reports/01-idor-holerite.md) — IDOR em holerite (A01). Branch: `lab/01-idor-holerite`.
- [`docs/failure-reports/02-segredo-jwt-hardcoded.md`](docs/failure-reports/02-segredo-jwt-hardcoded.md) — segredo JWT hardcoded (A02/A05). Branch: `lab/02-jwt-secret-hardcoded`.
- [`docs/failure-reports/03-refresh-token-sem-rotacao.md`](docs/failure-reports/03-refresh-token-sem-rotacao.md) — refresh token sem rotação (A07). Branch: `lab/03-refresh-sem-rotacao`.

Cada branch contém um commit de vulnerabilidade (demo) e um commit de correção.

## Limites conhecidos (intencionais nesta etapa)

- **Rate limit em memória:** funciona para instância única; em produção usar armazenamento compartilhado (Redis, gateway etc.).
- **Segredo TOTP armazenado em texto no banco (base de estudo):** evolução recomendada é criptografar em repouso com chave gerenciada.
- **Modelo de "gestor" simplificado:** não há estrutura de time/departamento para escopo de gestão; gestor pode ver funcionários, mas só acessa o próprio holerite.
- **Sem paginação/filtros avançados:** a listagem é simples para manter a base pequena.
- **Sem front-end:** foco inicial na API e nos controles de segurança.
- **Pipeline DevSecOps é base:** há CI/SAST/secret scan/dependency review; falta aprofundar políticas de bloqueio e DAST.
- **Dados fictícios:** CPFs, nomes e salários são exemplos; não usar dados reais.

## Próximos passos

1. Implementar cadastro de credenciais com hash seguro (Argon2/BCrypt).
2. Adicionar login com JWT e refresh token rotativo.
3. Criar testes de autenticação (token inválido, expirado, refresh reutilizado).
4. Implementar MFA (TOTP) e proteções contra força bruta.
5. Fechar autorização por perfil e por dono do registro (anti-IDOR).

## Como este projeto será avaliado (critério pessoal)

O objetivo não é apenas "ter endpoints". O repositório deve mostrar:

- quais riscos foram considerados;
- qual controle foi aplicado;
- como o controle foi testado;
- o que ainda falta e por quê.

## Aviso

Este projeto é para estudo/portfólio. Não publique dados reais, segredos ou vulnerabilidades de sistemas em produção. Os relatórios de falha previstos no cronograma devem ser feitos apenas neste repositório de estudo, em branches separadas.
