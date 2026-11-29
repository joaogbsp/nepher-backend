# Exemplos de integração

## Swagger UI (desenvolvimento)

1. `docker compose up -d` e suba a aplicação (`./mvnw spring-boot:run`).
2. Abra `http://localhost:8080/swagger-ui.html`, clique em **Authorize** e use o client `nepher-swagger-dev` (já preenchido). O login abre o Keycloak; crie uma conta pelo link "Register". O e-mail de verificação chega no Mailpit (`http://localhost:8025`).
3. Chame `GET /api/v1/me`.

## curl com um token já obtido

```bash
TOKEN="<access_token>"

curl -s http://localhost:8080/api/v1/me \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Correlation-Id: teste-local-0001"

curl -s -X PATCH http://localhost:8080/api/v1/me \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "Maria Souza", "phone": "+5598981234567"}'
```

## React Native (Expo) — esboço

Com `expo-auth-session`: `issuer = http://<host>:8180/realms/nepher`, `clientId = nepher-client-mobile`, `usePKCE: true`, `redirectUri` com o scheme `br.com.nepher.client`. Guarde os tokens com `expo-secure-store`.

## Next.js (BFF) — esboço

Com Auth.js (provider Keycloak): `issuer`, `clientId = nepher-provider-web`, `clientSecret` do ambiente, callback `/api/auth/callback/keycloak`. O access token fica na sessão do servidor e é anexado às chamadas à API por um route handler.
