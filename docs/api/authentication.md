# Autenticação para consumidores da API

A API **não tem** endpoints de login, cadastro de senha, emissão ou renovação de token. Tudo isso é feito diretamente no Keycloak (ADR-002). Os frontends:

1. Obtêm o access token no Keycloak (Authorization Code + PKCE; detalhes em `docs/security/authentication-flows.md`).
2. Enviam `Authorization: Bearer <access_token>` em toda chamada à API.
3. Renovam o token no Keycloak com o refresh token quando receberem 401.

O token precisa ter `nepher-api` em `aud`. Os clients do realm já incluem isso por mapper.

## Endpoints disponíveis nesta fase

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/v1/me` | Perfil do usuário. No primeiro acesso, cria o usuário local |
| PATCH | `/api/v1/me` | Atualiza `name` e/ou `phone` (E.164). Telefone novo fica não verificado |
| GET | `/api/v1/marketplace/categories` | Categorias ativas (**público**) |
| POST | `/api/v1/tenants` | Cadastra prestador; o criador vira `ADMIN` (+ `PROFISSIONAL` se autônomo) |
| GET | `/api/v1/tenants/me` | Estabelecimentos do usuário, com papéis e permissões |
| GET / PATCH | `/api/v1/tenants/{tenantId}` | Dados do prestador (membros) / edição (admin) |
| POST | `/api/v1/tenants/{tenantId}/resubmit` | Reenvia para aprovação após pedido de complementação (admin) |
| GET | `/api/v1/tenants/{tenantId}/members` | Equipe (admin) |
| GET | `/api/v1/tenants/{tenantId}/members/me` | Próprio vínculo |
| PUT | `/api/v1/tenants/{tenantId}/members/{memberId}/permissions` | Permissões granulares (admin) |
| PUT | `/api/v1/tenants/{tenantId}/members/{memberId}/roles` | Papéis (admin; protege o último admin) |
| POST | `/api/v1/tenants/{tenantId}/members/{memberId}/deactivate` | Desliga membro (admin) |
| POST / GET | `/api/v1/tenants/{tenantId}/invitations` | Cria (token só nesta resposta) / lista convites (admin) |
| POST | `/api/v1/tenants/{tenantId}/invitations/{id}/revoke` | Revoga convite pendente (admin) |
| POST | `/api/v1/invitations/accept` | Aceita convite com `{"token": "..."}` |
| GET / POST / PATCH | `/api/v1/admin/categories[/{id}]` | Categorias (admin da plataforma) |
| GET | `/api/v1/admin/providers[?status=]` | Lista prestadores (admin da plataforma) |
| POST | `/api/v1/admin/providers/{id}/approve \| request-changes \| suspend \| block \| reactivate` | Moderação; justificativa `{"reason": "..."}` obrigatória exceto em `approve` |

## Discovery

`{KEYCLOAK_ISSUER_URI}/.well-known/openid-configuration` — em dev: `http://localhost:8180/realms/nepher/.well-known/openid-configuration`.
