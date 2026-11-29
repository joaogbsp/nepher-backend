# Ambientes

| Ambiente | Perfil Spring | Keycloak | Banco | Observações |
|---|---|---|---|---|
| Desenvolvimento | `dev` (padrão) | Compose, `start-dev`, realm importado | Compose | Swagger ligado; client `nepher-swagger-dev` |
| Teste automatizado | `test` | Simulado (`jwt()`); contrato real pendente | Testcontainers | — |
| Staging | `prod` | Instância própria, modo `start` (produção), HTTPS | Gerenciado | Dados fictícios permitidos, nunca dados reais de clientes |
| Produção | `prod` | Instância própria, HTTPS, MFA admin | Gerenciado com backup | **Infraestrutura pendente (Q-INFRA)**. Sem deploy automático |

## Variáveis obrigatórias em `prod`

`SPRING_PROFILES_ACTIVE=prod`, `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWKS_URI`, `KEYCLOAK_API_AUDIENCE`, `CORS_ALLOWED_ORIGINS`. Opcionais: `DATABASE_POOL_SIZE`, `MANAGEMENT_PORT` (8081).

Variáveis de Redis, storage, gateway, FCM, e-mail e WhatsApp entram no `.env.example` só quando a aplicação passar a usá-las.

## Requisitos de produção já previstos

- TLS no balanceador; a aplicação respeita `X-Forwarded-*`.
- Porta de gerência (`8081`) acessível só pela rede interna (probes e Prometheus).
- Logs em JSON (ECS) no stdout.
- Swagger desligado.
- O usuário do banco da aplicação precisa poder criar as extensões `postgis` e `btree_gist`, ou um DBA as cria antes da primeira migração que as usa.
