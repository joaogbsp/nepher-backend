# CLAUDE.md — instruções persistentes do backend NEPHER

Leia este arquivo antes de qualquer alteração. Ele resume decisões já tomadas; os detalhes estão em `docs/`.

## Projeto

Backend da NEPHER: marketplace de agendamento (B2C) + SaaS de gestão (B2B) para beleza e bem-estar, com lançamento em São Luís–MA. Quatro frontends (2 apps React Native, 2 painéis Next.js) consomem uma API REST.

Documentos de origem em `docs/requirements/source/` (requisitos e estudo) e `docs/database/source/` (modelo inicial). Precedência: prompt-mestre > Documento de Requisitos (16/11/2026) > Estudo Estratégico (15/10/2026) > modelo inicial de banco. Divergências: `docs/requirements/open-questions.md`.

## Stack e versões (ADR-008)

| Item | Versão |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.2 (**não** 3.x: a linha 3.5 está sem suporte OSS desde 30/06/2026) |
| Spring Modulith | 2.1.2 |
| springdoc-openapi | 3.1.1 |
| PostgreSQL | 16 + PostGIS (`postgis/postgis:16-3.5`) |
| Keycloak | 26.8.2 |
| Redis | 7.4 (só cache/rate limit, nunca fonte de verdade) |
| Build | Maven Wrapper |

Spring Boot 4: starters modulares (`spring-boot-starter-webmvc`, `-flyway`, `-security-oauth2-resource-server`), Jackson 3 (`tools.jackson.*`), `@MockitoBean` em vez de `@MockBean`, anotações de teste web em `org.springframework.boot.webmvc.test.autoconfigure`. Testcontainers 2.x (`org.testcontainers.postgresql.PostgreSQLContainer`).

## Comandos

```bash
docker compose up -d                 # infraestrutura local
./mvnw spring-boot:run               # API em http://localhost:8080 (perfil dev)
./mvnw test                          # unitários + arquitetura (sem Docker)
./mvnw clean verify                  # tudo, inclusive *IT com Testcontainers (Docker necessário)
```

Windows: `.\mvnw.cmd ...`.

## Módulos (ADR-001)

`br.com.nepher.<modulo>`. API pública no pacote raiz do módulo; implementação em `internal/{api,application,domain,persistence}`. Nunca referencie `internal` de outro módulo. `shared` é OPEN e não contém regra de domínio. Lista e estado: `docs/architecture/modules.md`.

## Autorização por tenant (Fase 3)

Todo endpoint com dado de prestador começa com `TenantAccess`:
- `requireMember(tenantId)` / `requireAdmin(tenantId)` / `requireAdminWith(tenantId, permissão)`;
- `requireOwnerOrAdmin(tenantId, membroDono, permissãoDoProfissional)` para agenda, ajuste de serviço e livro financeiro.
Nunca confie no `tenantId` da rota sem chamar `TenantAccess`. Operações críticas gravam `AuditRecorder.record(...)` na mesma transação.

## Regras inegociáveis

**Autenticação (ADR-002)**
- Keycloak emite e gerencia tokens. Não crie endpoint de login, senha, emissão ou refresh de token.
- O backend valida assinatura JWKS, `iss`, `aud=nepher-api` e `exp`.
- Usuário local ligado por `(identity_issuer, identity_subject)`. Nunca vincule por e-mail.
- Só a role global `ADMIN_PLATAFORMA` vem do token. Papéis por tenant vêm do banco.

**Multi-tenant (ADR-003)**
- Toda tabela de prestador tem `tenant_id NOT NULL`, `UNIQUE (tenant_id, id)`, FKs compostas para filhos e índice iniciando por `tenant_id`.
- Repositório de dado privado recebe `tenantId`; não use `findById` puro em entidade de tenant.
- `X-Tenant-Id`/`{tenantId}` indicam contexto, não provam acesso. Valide o vínculo a cada operação.
- Recurso de outro tenant → 404.
- Sem `ThreadLocal` para tenant; passe o contexto explicitamente.

**Dados**
- Flyway é a única forma de mudar o schema; `ddl-auto=validate`. Nunca edite migração já aplicada em ambiente compartilhado.
- Dinheiro em `BIGINT` centavos; `BigDecimal` só em cálculo intermediário; nunca `float`/`double`.
- Instantes em `timestamptz` ↔ `Instant` (UTC). Jornada em `time` + `ZoneId` do prestador.
- Snapshots de preço, política e comissão em registros transacionais.
- Sem exclusão física de registros transacionais.
- Agenda: constraint de exclusão no PostgreSQL (ADR-005). Redis nunca garante integridade.

**Código**
- Injeção por construtor; nunca exponha entidade JPA.
- DTOs: um `record` por arquivo em `internal/api/dto/`, sufixo `Request`/`Response`, response montado por `from(...)` (detalhes em `docs/api/conventions.md`).
- Sem regra de negócio em controller. Sem número mágico: parâmetros em `nepher.*`.
- Operações de domínio específicas, nunca "PATCH status".
- Erros: lance `NepherException.{NotFound,Conflict,Forbidden,BusinessRuleViolation}` com `code` estável.
- Código em inglês; tabelas, colunas e documentação de negócio em português.
- Nada de segredos no repositório. Nada de senha, token, OTP ou cartão em log.

**Escopo (ADR-009, 07/12/2026)**
- Sem gateway de pagamento e sem vendas no MVP: não crie `payments`, `orders`, split, estorno ou repasse. Pagamento é só registrado como recebido no local.
- Estoque sem venda (entrada, ajuste, consumo interno), exclusivo do admin.
- Financeiro = controle pessoal de cada profissional (lançamentos manuais, privados). Nunca calcule comissão automaticamente.
- Duração de serviço sempre múltipla de 15 minutos; preço e duração próprios por profissional.
- Perfis do estabelecimento: `ADMIN` (tudo, inclusive balcão) e `PROFISSIONAL` (só a própria agenda + permissões granulares). Ver `docs/security/permissions-matrix.md` v3.

**Escopo geral**
- Valores entre colchetes no DR são sugestões: implemente como parâmetro e registre.
- Não invente decisões listadas em `open-questions.md` (gateway, taxas, políticas, rateio...).
- Itens Média/Baixa ficam `DEFERRED` até autorização.

## Procedimento para nova funcionalidade

1. Localize o requisito em `docs/requirements/requirements-traceability.md`.
2. Confira `open-questions.md`; se depender de decisão aberta, use parâmetro/abstração e registre.
3. Migração nova (próximo número livre) + entidade + repositório escopado por tenant.
4. Serviço de aplicação transacional + controller fino + DTOs.
5. Testes: unitário da regra, `*IT` com PostgreSQL real, segurança (401/403/404 cross-tenant).
6. `./mvnw clean verify` verde. Sem desativar testes.
7. Atualize a matriz, a documentação afetada e `docs/implementation-log.md`.

## Procedimento para correção de bug

1. Escreva primeiro um teste que reproduz o bug.
2. Corrija; rode `./mvnw clean verify`.
3. Se o bug revelar regra ambígua, registre em `open-questions.md`.
4. Anote no `docs/implementation-log.md`.

## Critério de conclusão

Ver `docs/testing/acceptance-criteria.md`. Um requisito só vira `TESTED` após execução real dos testes. Integração externa só é "homologada" com credenciais reais.

## Onde estão as decisões

`docs/decisions/ADR-*.md`. Estado e pendências: `docs/implementation-log.md` e `docs/backlog.md`.
