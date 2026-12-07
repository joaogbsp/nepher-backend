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

## 2026-12-07 — decisões do produto e mudança de escopo

- Commit `7cc5c05` (feito pelo responsável) com a Fase 0 e a fundação.
- Decisões registradas no **ADR-009**: sem gateway, sem vendas, duração em múltiplos de 15 min, preço/duração por profissional, balcão só do administrador, regra de permissões granulares de agenda.
- Atualizados: matriz de permissões (v2), rastreabilidade (RF24–RF27, RF32, RF33, RF42, RNF02, RN05, RN07, RN08 → `DEFERRED`; RN02 aprovado), questões em aberto (seções 4 e 5), regras de negócio, módulos, ER, constraints, plano de migrações, ADR-005 (emenda), ADR-006 (adiado), eventos, backlog, critérios de aceitação e `CLAUDE.md`.
- Nenhum código alterado; o build de 29/11 continua válido.
- Pendentes desta fase: diagramas de sequência (agendamento) e máquinas de estado em Mermaid; ER e dicionário do estoque/financeiro; respostas para as novas questões da seção 5 de `open-questions.md`.

## 2026-12-07 (2) — regra v3 do profissional

- Matriz de permissões v3: permissões padrão (todas, exceto jornada), `SERVICOS_AJUSTAR` e `FINANCEIRO_PROPRIO`, criar agendamento sempre permitido na própria agenda, estoque e cadastro de serviço só do admin, confirmação automática.
- Financeiro redefinido como **controle pessoal por profissional**; RF38, RF41, RN09, RN13 → `DEFERRED`.
- Resolvidas: Q-PERM-PADRAO, Q-SERVICO-CRIAR, Q-ESTOQUE-PROF, Q-COMISSAO-PROF, Q-CONFIRMACAO, Q-SEGMENTO. Abertas: Q-FIN-ADMIN, Q-FIN-ESTAB, Q-FIN-ORIGEM, Q-ATENDIMENTO-PERM.

## 2026-12-07 (3) — definições finais do financeiro

- RN-NEPHER-01 a 04 em `business-rules.md`: admin vê finanças dos profissionais com `FINANCEIRO_EQUIPE_VISUALIZAR` + auditoria; financeiro do estabelecimento separado e exclusivo do admin; lançamentos manuais no MVP; iniciar/concluir/falta livres. Q-FIN-ADMIN, Q-FIN-ESTAB, Q-FIN-ORIGEM, Q-ATENDIMENTO-PERM resolvidas.

## 2026-12-07 (4) — Fase 3 escrita

- **Migração V2** (`V2__tenants_team_and_audit.sql`): auditoria append-only, categorias, prestadores, equipe, papéis, permissões granulares, convites.
- **Módulo `audit`**: `AuditRecorder` (`record` exige transação; `recordIndependently` para negações).
- **Módulo `tenant`** (absorveu `team`; justificativa em `docs/architecture/modules.md`):
  - cadastro de prestador com CPF/CNPJ validado (inclusive **CNPJ alfanumérico**, vigente desde jul/2026), categoria ativa, fuso IANA; criador vira `ADMIN` (+`PROFISSIONAL` se autônomo);
  - moderação pela plataforma: aprovar, pedir complementação, suspender, bloquear, reativar — com justificativa, trava de linha e auditoria; reenvio pelo prestador;
  - equipe: listagem (admin), próprio vínculo, permissões granulares, papéis, desligamento; proteção do último administrador com trava do tenant;
  - convites: token de 256 bits guardado como SHA-256, 7 dias, uso único, papel fixo, restrição opcional por e-mail verificado, revogação; aceite concorrente serializado por `SELECT ... FOR UPDATE`;
  - `TenantAccess`: vínculo lido do banco a cada requisição; não membro → 404; profissional em recurso alheio → 404 + auditoria; sem permissão → 403; tenant bloqueado → 403, exceto leitura do próprio cadastro.
- **`identity`**: `UserDirectory`/`UserSummary` para exibir nome e e-mail na lista da equipe.
- **`shared`**: `PageResponse`; `DataIntegrityViolationException` → 409 `DATA_CONFLICT`.
- **Testes novos**: `DocumentNumberTest`, `TenantStatusTransitionTest`, `MemberTest`, `CategoryTest`, `InvitationTest`, `AuditRecorderJsonTest`, `TenantTeamIT` (14 cenários, inclusive aceite concorrente).
- **Validado**: sintaxe Java (47 arquivos). **Não compilado** — rodar `./mvnw clean verify`.
- **Mudanças de plano**: `enderecos` → Fase 4 (com PostGIS); `clientes` → Fase 5 (agenda/balcão).

## 2026-12-07 (5) — DTOs separados

- Convenção adotada (decisão do responsável): **um DTO por arquivo** em `internal/api/dto/`. `TenantDtos.java` virou 16 arquivos + `ApiPatterns`; `ProfileResponse` e `UpdateProfileRequest` movidos para `identity/internal/api/dto/` (`git mv`). Sem mudança de comportamento. Convenção em `docs/api/conventions.md` e `CLAUDE.md`.

## 2026-12-07 (6) — build da Fase 3

- `./mvnw clean verify` (Maven 3.10.2 do wrapper): **compilação OK**; **49 testes unitários e de arquitetura passaram**, incluindo `ModularityTests` com os módulos `audit` e `tenant`.
- Testes de integração não executados: Docker Desktop fora do ar ("Could not find a valid Docker environment"). Reexecutar com o Docker ligado.
- Erro anterior `No implementation for ArtifactHandlerManager`: build disparado fora do wrapper (Maven do sistema/IDE). Usar sempre `.\mvnw.cmd`.
- Segunda execução com Docker: **BUILD SUCCESS — 72 testes, 0 falhas** (49 unitários/arquitetura; 23 de integração: `IdentityProvisioningIT` 9, `TenantTeamIT` 14). Fase 3 concluída.
- Próximo: Fase 4 (catálogo, endereço com PostGIS, marketplace público) — ver `docs/backlog.md`.
