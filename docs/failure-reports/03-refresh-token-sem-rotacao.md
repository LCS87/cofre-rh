# Relatório de Falha 03 — Refresh token sem rotação (A07)

## Resumo
O refresh token podia ser reutilizado várias vezes porque o sistema não invalidava o token antigo ao emitir um novo.

## Classificação
- **OWASP Top 10:** A07:2021 — Identification and Authentication Failures
- **Severidade (contexto do projeto):** Alta (sequestro de sessão persistente)

## Branch de demonstração
- `lab/03-refresh-sem-rotacao` (vulnerabilidade introduzida intencionalmente para estudo)

## Como reproduzir (ambiente de estudo)
1. Fazer login e capturar o `refreshToken`.
2. Chamar `POST /api/auth/refresh` com esse refresh token e obter um novo par.
3. Repetir o `POST /api/auth/refresh` com o **refresh token antigo**.
4. **Resultado vulnerável:** API aceita o token antigo e emite novos tokens.
5. **Resultado corrigido:** API rejeita o token antigo (401) e registra revogação/reuso.

Exemplo:

```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken":"<TOKEN_ANTIGO>"}'
```

## Causa raiz
Falta de rotação e revogação no servidor. O refresh token era tratado como válido enquanto não expirasse, sem estado de uso/revogação.

## Impacto
- Se um atacante roubar um refresh token, consegue manter acesso mesmo após a vítima renovar sessão.
- Dificulta detecção de roubo/replay.

## Correção aplicada
- Refresh token opaco, com hash SHA-256 persistido no banco.
- Rotação a cada refresh: token atual é revogado e substituído.
- Reuso de token revogado é rejeitado e aciona revogação de sessões ativas do usuário.
- Logout revoga o refresh token.

## Evidências de teste
- `RefreshTokenServiceTest.shouldRotateValidToken`
- `RefreshTokenServiceTest.shouldRejectRevokedTokenAndRevokeActiveSessions`
- `AuthServiceTest.shouldRotateRefreshToken`

## Lições
- Refresh token precisa de estado no servidor (revogação/rotação).
- Token antigo deve morrer no primeiro refresh bem-sucedido.
- Reuso de token revogado é sinal de incidente.
