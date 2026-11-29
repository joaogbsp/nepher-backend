# Keycloak

Versão fixada: **quay.io/keycloak/keycloak:26.8.2** (lançada em 05/11/2026, com correções de CVE). Um realm `nepher` por ambiente (dev, test, staging, prod), em instâncias ou bancos separados. **Não** existe realm por estabelecimento.

## Divisão de responsabilidades

| Keycloak | Backend NEPHER |
|---|---|
| Credenciais, política de senha, brute force | Validar access token (assinatura JWKS, `iss`, `aud`, `exp`) |
| Emissão de access/refresh token, sessões, logout | Ligar `iss`+`sub` a `usuarios` (provisionamento idempotente) |
| Verificação de e-mail, recuperação de senha (RF05) | Verificação de **telefone** (RF02) — não é do Keycloak |
| MFA, login social (Google/Apple), eventos de login | Papéis e permissões **por tenant** no PostgreSQL |
| Role global `ADMIN_PLATAFORMA` | Regras de negócio, auditoria operacional, propriedade de recursos |

O Keycloak não guarda dados de negócio (pedidos, agendamentos, comissões) em atributos de usuário.

## Clients do realm

| Client ID | Uso | Tipo | Fluxo | Observações |
|---|---|---|---|---|
| `nepher-client-mobile` | App do cliente | Público | Authorization Code + PKCE S256, navegador do sistema | Sem secret; redirect por scheme `br.com.nepher.client:/oauth2redirect` |
| `nepher-provider-mobile` | App do prestador | Público | idem | `br.com.nepher.provider:/oauth2redirect` |
| `nepher-provider-web` | Painel do prestador | Confidencial (BFF) | Authorization Code + PKCE | Secret em variável de ambiente; tokens ficam no servidor Next.js |
| `nepher-admin-web` | Painel admin | Confidencial (BFF) | Authorization Code + PKCE + MFA | idem |
| `nepher-api` | Backend | Sem login (`bearerOnly`) | — | Representa a **audiência** dos tokens |
| `nepher-provisioning` | Integração administrativa | Service account | Client credentials | **Sem nenhuma role atribuída.** Receber roles mínimas de `realm-management` só quando um caso de uso justificar |
| `nepher-swagger-dev` | Swagger UI local | Público | Authorization Code + PKCE | **Somente no realm de desenvolvimento** |

Direct Access Grants (ROPC) desabilitado em todos os clients. Implicit flow desabilitado.

## Audiência

Cada client de frontend tem um protocol mapper `oidc-audience-mapper` (`nepher-api-audience`) que inclui `nepher-api` em `aud` do access token. O mapper fica no próprio client, e não num client scope customizado, porque declarar `clientScopes` no JSON de importação impede o Keycloak de criar os scopes padrão (`profile`, `email`, `roles`...). O backend rejeita tokens cujo `aud` não contenha `nepher-api` (`AudienceValidator`), o que impede o uso de tokens emitidos para outras aplicações do mesmo realm.

## Issuer e JWKS em desenvolvimento

O navegador acessa o Keycloak em `http://localhost:8180`, e o backend em Docker acessa por `http://keycloak:8080`. Para manter um issuer único:

- `KC_HOSTNAME=http://localhost:8180` fixa o `iss` dos tokens em `http://localhost:8180/realms/nepher`;
- `KC_HOSTNAME_BACKCHANNEL_DYNAMIC=true` permite que o backend busque o JWKS pelo nome interno;
- o backend valida `iss` contra `KEYCLOAK_ISSUER_URI` e baixa chaves de `KEYCLOAK_JWKS_URI` — por isso são duas variáveis.

## Configurações do realm de desenvolvimento (`docker/keycloak/realm-nepher.json`)

- Cadastro aberto com e-mail como usuário, verificação de e-mail obrigatória, recuperação de senha habilitada.
- Política de senha: `length(10) and notUsername and notEmail and passwordHistory(3)` (proposta; validar com produto).
- Brute force: bloqueio temporário progressivo após 5 falhas.
- Access token de 5 min; sessão SSO ociosa de 30 min, máxima de 10 h; refresh token rotativo (`revokeRefreshToken`).
- SMTP apontando para o Mailpit local (`mailpit:1025`).
- Secrets dos clients confidenciais por placeholder de ambiente (`${NEPHER_PROVIDER_WEB_SECRET}` etc.), nunca no JSON.
- `sslRequired=external` (em produção, `all`).

## Pendências (Fase 2)

| Item | Situação |
|---|---|
| MFA obrigatório para `ADMIN_PLATAFORMA` | Planejado: fluxo de browser condicional por role + `CONFIGURE_TOTP` como required action. O backend passará a exigir `acr` de nível MFA nas rotas `/api/v1/admin/**`. **Não configurado ainda** |
| Step-up para operações críticas (Q-MFA-CRITICO) | Pendente |
| Login com Google e Apple | Identity brokering; depende de credenciais dos provedores. A Apple exige conta de desenvolvedor e chave privada |
| Realm de produção | Gerado a partir do de dev **sem** `nepher-swagger-dev`, com redirect URIs reais, `sslRequired=all` e SMTP real |
| Teste de contrato OIDC | Keycloak via Testcontainers emitindo token real para o backend |
| Exclusão de conta (LGPD) | Coordenar remoção/desativação no Keycloak com anonimização local |

## Keycloak Admin API

Só para operações administrativas justificadas (ex.: desativar identidade a pedido do titular), com a service account `nepher-provisioning` e privilégios mínimos. Nunca com o admin global, nunca exposta ao consumidor.
