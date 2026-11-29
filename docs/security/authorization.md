# Autorização

## Camadas

1. **Rota** (`SecurityFilterChain`): pública, autenticada, admin ou negada (`denyAll` por padrão).
2. **Role global** do token: apenas `ADMIN_PLATAFORMA` é convertida em authority (`ROLE_ADMIN_PLATAFORMA`). Outras roles do realm são ignoradas.
3. **Permissão contextual por tenant** (Fase 3): `TenantAuthorizationService.require(tenantId, Permission)` consulta `membros_equipe` + `membro_papeis` no banco. O header `X-Tenant-Id` ou o `{tenantId}` da rota só **indicam** o contexto solicitado; não provam nada.
4. **Propriedade do recurso**: toda leitura e escrita filtra por tenant e, quando aplicável, pelo dono (cliente, profissional). Recurso de outro tenant responde `404`, para não revelar a existência.

`@PreAuthorize` complementa as camadas 1 e 2, mas não substitui as camadas 3 e 4.

## Rotas

| Padrão | Regra | Situação |
|---|---|---|
| `/actuator/health/**`, `/actuator/info` | Pública | Ativa |
| `/actuator/**` (demais) | `ADMIN_PLATAFORMA`; em produção, porta de gerência separada e não exposta | Ativa |
| `GET /api/v1/marketplace/**` | Pública | Reservada (Fase 4) |
| `/api/v1/webhooks/**` | Pública na camada HTTP, autenticada por assinatura do provedor | Reservada (Fase 7) |
| `/api/v1/admin/**` | `ADMIN_PLATAFORMA` (+ MFA via `acr`, pendente) | Reservada |
| `/api/**` | Autenticada | Ativa |
| `/v3/api-docs/**`, `/swagger-ui/**` | Pública em dev; desligada em produção (`springdoc.*.enabled=false`) | Ativa |
| Qualquer outra | `denyAll` | Ativa |

## CSRF

A API é stateless e aceita apenas `Authorization: Bearer`: nenhum cookie autentica requisições, então CSRF não se aplica e fica desabilitada **somente** nessa cadeia. Os painéis web usam cookies no BFF e devem implementar proteção CSRF lá.

## Respostas de erro

| Situação | Status | `code` |
|---|---|---|
| Sem token, token inválido ou expirado | 401 + `WWW-Authenticate: Bearer` | `UNAUTHORIZED` |
| Token válido sem permissão | 403 | `FORBIDDEN` |
| Usuário local desativado | 403 | `ACCOUNT_DISABLED` |
| Recurso de outro tenant | 404 | `NOT_FOUND` |

Corpo em Problem Details (RFC 9457) com `correlationId`. Nunca inclui stack trace, SQL ou detalhes do token.
