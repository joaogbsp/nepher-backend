# Desenvolvimento local

## Pré-requisitos

- JDK 21 (Temurin recomendado)
- Docker Desktop (ou Docker Engine + Compose v2)
- Acesso ao Maven Central (o Maven Wrapper baixa o Maven na primeira execução)

## Subir

```bash
cp .env.example .env            # troque as senhas
docker compose up -d            # Postgres+PostGIS, Keycloak, Redis, Mailpit
./mvnw spring-boot:run          # perfil dev é o padrão
```

No Windows: `copy .env.example .env` e `.\mvnw.cmd spring-boot:run`.

| Serviço | Endereço |
|---|---|
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Keycloak (admin) | http://localhost:8180/admin (credenciais de bootstrap do `.env`) |
| Mailpit | http://localhost:8025 |
| PostgreSQL | localhost:5432 (bancos `nepher` e `keycloak`) |
| Redis | localhost:6379 |

As portas são publicadas só em `127.0.0.1`.

## Primeiro usuário e admin

1. No Swagger UI, **Authorize** → "Register" no Keycloak → confirme o e-mail pelo Mailpit.
2. Para virar admin da plataforma em dev: console do Keycloak → realm `nepher` → Users → usuário → Role mapping → `ADMIN_PLATAFORMA`. Em produção, isso exige processo aprovado e MFA.

## Recriar do zero

```bash
docker compose down -v   # apaga os volumes (banco da aplicação e do Keycloak)
```

O realm é reimportado do `docker/keycloak/realm-nepher.json` quando o banco do Keycloak está vazio. Alterações feitas pelo console **não** voltam para o arquivo: exporte e versione o que precisar ser permanente.

## Problemas comuns

| Sintoma | Causa provável |
|---|---|
| 401 com token válido | `iss` do token diferente de `KEYCLOAK_ISSUER_URI` (acessou o Keycloak por outro host) |
| 401 "audiência" | Token de um client sem o mapper `nepher-api-audience` |
| Testes `*IT` falham ao iniciar | Docker não está rodando |
| `postgis/postgis` lento em Mac M1/M2 | Imagem amd64 em emulação (ADR-004) |
