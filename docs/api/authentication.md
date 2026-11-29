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

## Discovery

`{KEYCLOAK_ISSUER_URI}/.well-known/openid-configuration` — em dev: `http://localhost:8180/realms/nepher/.well-known/openid-configuration`.
