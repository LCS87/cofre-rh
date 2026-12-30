# Relatório de Falha 02 — Segredo JWT hardcoded (A02/A05)

## Resumo
O segredo de assinatura do JWT foi colocado diretamente no código/configuração versionada, permitindo que qualquer pessoa com acesso ao repositório assinasse tokens válidos.

## Classificação
- **OWASP Top 10:** A02:2021 — Cryptographic Failures; A05:2021 — Security Misconfiguration
- **Severidade (contexto do projeto):** Alta (compromete a confiança dos tokens)

## Branch de demonstração
- `lab/02-jwt-secret-hardcoded` (vulnerabilidade introduzida intencionalmente para estudo)

## Como reproduzir (ambiente de estudo)
1. Encontrar o segredo no código versionado (ex.: `application.yml`/classe de configuração).
2. Gerar um JWT assinado com o mesmo segredo, com claims `sub`, `role=ADMIN`, `purpose=access`.
3. Chamar endpoint protegido (ex.: `GET /api/employees`) com o token forjado.
4. **Resultado vulnerável:** API aceita o token e retorna dados.
5. **Resultado corrigido:** segredo vem de variável de ambiente; segredo hardcoded não existe no repositório.

## Causa raiz
Uso de segredo estático e versionado para assinatura de token, sem separação de segredo por ambiente.

## Impacto
- Falsificação de access tokens.
- Escalada de privilégio (forjar `role=ADMIN`).
- Comprometimento total da autorização da API.

## Correção aplicada
- Segredo lido de variável de ambiente (`JWT_SECRET`).
- `.env.example` versionado sem valor real sensível.
- `.env` ignorado pelo Git.
- Aplicação falha ao iniciar sem segredo válido (fail-fast).

## Evidências
- `application.yml` usa `${JWT_SECRET:}`.
- `JwtService` valida presença/tamanho mínimo do segredo.
- `.gitignore` contém `.env`.

## Lições
- Segredo não é configuração pública.
- Segredos devem ser rotacionáveis e externos ao código.
- Falhar cedo é melhor do que iniciar inseguro.
