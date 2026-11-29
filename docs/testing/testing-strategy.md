# Estratégia de testes

| Tipo | Ferramenta | Convenção | Fase Maven | Exemplos existentes |
|---|---|---|---|---|
| Unitário | JUnit 5, AssertJ, Mockito quando necessário | `*Test`, `*Tests` | `test` (surefire) | `JwtValidationTest`, `KeycloakJwtAuthenticationConverterTest`, `CorrelationIdTest` |
| Arquitetura | Spring Modulith, ArchUnit | `*Tests`, `*Test` | `test` | `ModularityTests`, `ArchitectureRulesTest` |
| Integração | Spring Boot Test, MockMvc, Testcontainers (PostgreSQL/PostGIS real) | `*IT` | `integration-test` (failsafe) | `IdentityProvisioningIT` |
| Contrato OIDC | Keycloak em Testcontainers emitindo token real | `*IT` | `integration-test` | Pendente (Fase 2) |
| Concorrência | Threads reais + transações distintas | `*IT` | `integration-test` | `IdentityProvisioningIT#concurrentFirstAccessCreatesExactlyOneUser` |
| Carga | A definir (k6 ou Gatling) | — | fora do build | Fase 10 |

## Regras

- H2 é proibido: constraints de exclusão, tipos PostgreSQL, locks e PostGIS só são verificáveis no banco real.
- Teste de integração herda de `PostgresIntegrationTest` (um contêiner por JVM).
- Dados de teste com identificadores aleatórios (ex.: `sub` UUID), para os testes não dependerem de ordem nem de limpeza.
- Teste de segurança por endpoint novo: sem token (401), papel insuficiente (403), tenant alheio (404).
- Não desativar nem apagar teste para "passar o build".

## Comando

```bash
./mvnw clean verify          # Linux/macOS (Docker necessário para *IT)
.\mvnw.cmd clean verify      # Windows
./mvnw test                  # só unitários e arquitetura, sem Docker
```
