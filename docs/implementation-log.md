# Registro de implementação

Atualize a cada sessão: o que foi feito, o que foi validado de fato e o que ficou pendente.

## 2026-11-27 — Fase 0 + fundação (Fases 1 e 2, parcial)

**Branch:** `feature/fase-0-fundacao` (sem commit; alterações no working tree).

### Diagnóstico do repositório encontrado

- Esqueleto do Spring Initializr em `nepher/` (pacote `com.app.nepher`), Spring Boot 4.2.0, Lombok, sem Flyway.
- Entidade `Usuario` com `senha_hash`, CPF e nascimento obrigatórios.
- `V001__criar_tabela_usuario.db` nunca executável pelo Flyway (extensão `.db`, fora de `db/migration`).
- As 10 "modificações" locais no Git eram só diferenças de fim de linha (CRLF/LF); nenhum trabalho perdido.

### Feito

- Projeto movido para a raiz, pacote `br.com.nepher` (aprovado pelo responsável). `mvnw`, `mvnw.cmd` e `.mvn/` preservados com histórico (`git mv`).
- Fase 0 completa em `docs/`: rastreabilidade de RF01–RF52, RNF01–RNF11 e RN01–RN13; divergências e questões abertas; arquitetura (C4, módulos, dependências, eventos); segurança (Keycloak, fluxos, autorização, matriz de permissões, multi-tenancy, ameaças); banco (evolução do modelo, ER, dicionário, constraints); ADR-001 a ADR-008; testes; ambientes; backlog.
- Fundação: `pom.xml` (Boot 4.1.2, Modulith 2.1.2, springdoc 3.1.1, JaCoCo, failsafe), configuração por ambiente, `compose.yaml` (PostGIS, Keycloak 26.8.2, Redis, Mailpit), realm `nepher` de dev, Dockerfile multi-stage, CI e workflow de segurança.
- Módulos `shared`, `configuration`, `security`, `identity`:
  - Resource Server com validação de issuer, audiência, expiração e assinatura; só `ADMIN_PLATAFORMA` vira authority;
  - Problem Details com `code` e `correlationId`, inclusive em 401/403 dos filtros;
  - bloqueio de usuário desativado localmente com token válido;
  - provisionamento idempotente e seguro sob concorrência; `GET/PATCH /api/v1/me`.
- Migração `V1__initial_identity_schema.sql`.
- Testes: `ModularityTests`, `ArchitectureRulesTest`, `JwtValidationTest`, `KeycloakJwtAuthenticationConverterTest`, `CorrelationIdTest`, `IdentityProvisioningIT`.

### Validado

- JSON do realm, YAMLs do Spring/Compose/CI e `pom.xml` validados sintaticamente.
- **Nada compilado nem testado.** O ambiente da sessão não tinha acesso ao Maven Central nem Docker. Nenhum requisito marcado como `IMPLEMENTED` ou `TESTED`.

### Pontos de atenção para o primeiro build

Itens escritos a partir da documentação de Spring Boot 4 / Testcontainers 2, sem compilação:

- `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc` (pacote novo no Boot 4).
- `org.testcontainers.postgresql.PostgreSQLContainer` e artefatos `testcontainers-postgresql` / `testcontainers-junit-jupiter` (Testcontainers 2).
- `JwtValidators.createDefaultWithIssuer` (Spring Security 7).
- Versões 4.1.2 / 2.1.2 / 3.1.1 / JaCoCo 0.8.13.
- Wrapper herdado aponta para Maven 3.10.2 (gerado pelo Initializr); se não resolver, trocar por 3.9.x.

### Próximo passo

Rodar `.\mvnw.cmd clean verify`, corrigir o que falhar e, com o build verde, marcar os itens tocados e seguir para a Fase 3 (`docs/backlog.md`).

## 2026-11-29 — primeiro build

- `./mvnw clean verify` no Windows: **compilação OK**, unitários e arquitetura (`ModularityTests`, `ArchitectureRulesTest`, `JwtValidationTest`, `KeycloakJwtAuthenticationConverterTest`, `CorrelationIdTest`) **passaram**. As dependências (Boot 4.1.2, Modulith 2.1.2, springdoc 3.1.1, Testcontainers 2) resolveram.
- `IdentityProvisioningIT`: 9 erros, todos da mesma causa — contexto não subia porque `spring.datasource.hikari.connection-timeout: 5s` não é aceito (o Hikari espera milissegundos). Corrigido para `5000`.
- Segunda execução: **BUILD SUCCESS**. 29 testes, 0 falhas: `ArchitectureRulesTest` (4), `ModularityTests` (2), `JwtValidationTest` (8), `KeycloakJwtAuthenticationConverterTest` (4), `CorrelationIdTest` (2), `IdentityProvisioningIT` (9, com PostGIS via Testcontainers).
- RNF01 marcado `TESTED` (lado do backend). RF01 segue `IN_PROGRESS` até o teste de contrato com Keycloak real.
- Próximo: fechar a Fase 2 (contrato OIDC, MFA admin) ou iniciar a Fase 3 (`docs/backlog.md`).
