# ADR-002 — Keycloak como provedor de identidade

- **Status:** aceito
- **Data:** 2026-11-27
- **Substitui:** RNF01 do DR quanto ao mecanismo (BCrypt e refresh token na própria API)

## Contexto

O DR (RNF01) prevê senhas com BCrypt e JWT com refresh token emitidos pela API, e o MBD tem `senha_hash`. O PM determina o Keycloak como IdP central. Login social (RF01), recuperação de senha (RF05), MFA para admin e proteção contra brute force já existem prontos no Keycloak.

## Decisão

- Keycloak 26.8.x, realm `nepher` por ambiente, banco próprio.
- O backend é **OAuth 2.0 Resource Server** e só valida access tokens: assinatura via JWKS (RS256), `iss`, `aud` contendo `nepher-api`, `exp`/`nbf` com tolerância de 60 s.
- O backend não emite token, não guarda senha nem refresh token. `senha_hash` sai do modelo.
- O usuário local é ligado por `(identity_issuer, identity_subject)`, com provisionamento idempotente no primeiro acesso. Nunca há vínculo por e-mail.
- Só a role global `ADMIN_PLATAFORMA` vem do token. Papéis por tenant ficam no PostgreSQL.
- Sem adaptadores legados do Keycloak para Spring; Spring Security puro.
- Frontends: mobile como client público com PKCE S256; web como BFF confidencial. Sem ROPC.

## Consequências

- O que o RNF01 pede continua atendido (hash forte de senha, tokens de curta duração, refresh), só que no IdP.
- A verificação de telefone (RF02) continua no backend.
- Desativar um usuário exige revogação contextual no banco, porque o access token segue válido até expirar.
- A operação passa a incluir o Keycloak: versão fixada, backup do banco dele e atualização de segurança (houve CVEs em 26.7.x e 26.8.x).
