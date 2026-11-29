# Fluxos de autenticação

## App mobile (público + PKCE)

```mermaid
sequenceDiagram
    autonumber
    participant App as App (React Native)
    participant Browser as Navegador do sistema
    participant KC as Keycloak
    participant API as nepher-backend
    App->>App: gera code_verifier e code_challenge (S256)
    App->>Browser: abre /auth?client_id=nepher-client-mobile&code_challenge=...
    Browser->>KC: login (senha, Google, Apple)
    KC-->>Browser: redirect br.com.nepher.client:/oauth2redirect?code=...
    Browser-->>App: deep link com code
    App->>KC: POST /token (code + code_verifier)
    KC-->>App: access_token (aud inclui nepher-api) + refresh_token
    App->>API: GET /api/v1/me (Authorization: Bearer)
    API->>KC: JWKS (cacheado)
    API->>API: valida assinatura, iss, aud, exp
    API->>API: provisiona usuarios(iss, sub) se não existir
    API-->>App: 200 perfil
```

Tokens no dispositivo ficam em armazenamento seguro (Keychain/Keystore), sob responsabilidade do frontend. WebView embutida não é usada para login.

## Painel web (BFF)

```mermaid
sequenceDiagram
    autonumber
    participant U as Navegador
    participant BFF as Next.js (servidor)
    participant KC as Keycloak
    participant API as nepher-backend
    U->>BFF: acessa painel
    BFF-->>U: redirect para KC (client confidencial + PKCE)
    U->>KC: login (+ MFA para admin)
    KC-->>U: redirect com code para o BFF
    U->>BFF: callback?code=...
    BFF->>KC: POST /token (code + secret + verifier)
    KC-->>BFF: tokens (mantidos no servidor)
    BFF-->>U: cookie de sessão HttpOnly, Secure, SameSite
    U->>BFF: ação no painel (cookie)
    BFF->>API: chamada com Bearer
```

O navegador nunca recebe o access token. A proteção CSRF do painel é responsabilidade do BFF (sessão por cookie). A API é só bearer, por isso a CSRF fica desabilitada nela (ver `authorization.md`).

## Provisionamento no backend

1. `BearerTokenAuthenticationFilter` valida o token.
2. `AccountStatusFilter` consulta o usuário local por `(iss, sub)`; se existir e estiver desativado → `403 ACCOUNT_DISABLED`, mesmo com token válido no Keycloak.
3. No primeiro acesso a um endpoint que precisa do usuário (`CurrentUserProvider.require()`), o backend executa `INSERT ... ON CONFLICT (identity_issuer, identity_subject) DO NOTHING` e relê a linha. Requisições concorrentes produzem uma única linha.
4. O e-mail local é cópia do claim `email`. **Nunca** se vincula uma conta existente por coincidência de e-mail.
5. Nenhum privilégio é atribuído no provisionamento.

## Logout e revogação

Logout encerra a sessão no Keycloak. Um access token já emitido vale até expirar (5 min). Por isso a revogação **contextual** — membro removido de uma equipe, usuário desativado — é verificada no banco a cada requisição, sem depender da expiração do token.
