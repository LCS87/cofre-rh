# Relatório de Falha 01 — IDOR em holerite (A01)

## Resumo
Um usuário autenticado com perfil `FUNCIONARIO` conseguia consultar o holerite de outro funcionário ao trocar o `id` na URL.

## Classificação
- **OWASP Top 10:** A01:2021 — Broken Access Control (IDOR)
- **Severidade (contexto do projeto):** Alta (exposição de dados salariais)

## Branch de demonstração
- `lab/01-idor-holerite` (vulnerabilidade introduzida intencionalmente para estudo)

## Como reproduzir (ambiente de estudo)
1. Autenticar como `bruno.lima@cofrerh.local` (FUNCIONARIO, employeeId=2).
2. Chamar `GET /api/payrolls/1` (holerite de outro funcionário) com o Bearer token.
3. **Resultado vulnerável:** API retorna `200` com dados salariais de outro funcionário.
4. **Resultado corrigido:** API retorna `403` (`Acesso negado.`).

Exemplo:

```bash
curl -H "Authorization: Bearer <TOKEN_FUNCIONARIO>" http://localhost:8080/api/payrolls/1
```

## Causa raiz
O endpoint validava apenas autenticação, mas não validava **autorização por dono do recurso**. O serviço buscava o holerite pelo ID e retornava sem confirmar se `payroll.employee.id` pertencia ao usuário autenticado.

## Impacto
- Vazamento de dados sensíveis (salário, descontos, líquido).
- Quebra de confidencialidade e privacidade.
- Possibilidade de enumeração de holerites por incremento de ID.

## Correção aplicada
- Validação de ownership no servidor (`AccessControlService.requirePayrollAccess(employeeId)`).
- Checagem aplicada no `PayrollService` antes de retornar holerite/holerites.
- Regra documentada na matriz de permissões.

## Evidências de teste
- `AccessControlServiceTest` cobre acesso negado para funcionário/gestor em holerite alheio.
- `PayrollServiceTest` garante que o serviço bloqueia quando o owner check falha.

## Lições
- Autenticação não é autorização.
- IDs previsíveis exigem controle de acesso por objeto (BOLA/IDOR).
- A checagem deve ficar no servidor, próxima da recuperação do recurso.
