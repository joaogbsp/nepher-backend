# Multi-tenancy

Detalhes da decisão no ADR-003. Resumo operacional:

- Um banco, um schema, coluna `tenant_id` (FK para `prestadores.id`) em toda entidade que pertence a um prestador.
- Entidades globais sem `tenant_id`: `usuarios`, `categorias`, `regras_comissao_plataforma` globais, `registros_auditoria` (que guarda o `tenant_id` como dado).
- Cliente é global por usuário; o histórico com cada tenant fica nos agendamentos e pedidos daquele tenant.

## Contexto de requisição

| Componente | Papel |
|---|---|
| `CurrentUserProvider` | Resolve o usuário local a partir de `iss`+`sub` (existe) |
| `TenantResolver` | Lê o tenant solicitado do path `/tenants/{tenantId}/...` (preferido) ou de `X-Tenant-Id` |
| `TenantMembershipService` | Carrega vínculo e papéis ativos do usuário no tenant |
| `TenantAuthorizationService` | `require(tenantId, permission)`; lança `ForbiddenOperationException` |
| `TenantContext` | Valor imutável passado explicitamente para os serviços. **Sem `ThreadLocal`** no I1, o que evita vazamento entre requisições, jobs e threads assíncronas |

## Defesa em profundidade

1. **Consulta escopada:** todo repositório de dado privado recebe `tenantId` como parâmetro (`findByIdAndTenantId`). Não há `findById` puro em entidade de tenant.
2. **FKs compostas:** tabelas filhas referenciam `(tenant_id, id)` do pai, com `UNIQUE (tenant_id, id)` no pai. Ex.: `servico_profissional (tenant_id, servico_id) → servicos (tenant_id, id)` e `(tenant_id, membro_id) → membros_equipe (tenant_id, id)`. Assim o banco recusa ligar o serviço do tenant A a um profissional do tenant B.
3. **Índices** começando por `tenant_id`.
4. **Row-Level Security:** avaliada e **adiada**. Com HikariCP e `SET LOCAL app.tenant_id` por transação é viável, mas exige cuidado com jobs, consultas públicas do marketplace (que atravessam tenants) e o admin. Será reavaliada após a Fase 5, com testes de pool e transação.
5. **Testes de isolamento** por endpoint (Fluxo 11): usuário do tenant A acessando ID do tenant B → 404.
6. **Auditoria** de tentativas negadas de acesso cross-tenant (contador de métrica + log sem dados pessoais).

## Administrador da plataforma

Acesso a dados de qualquer tenant só por rotas `/api/v1/admin/**`, sempre com registro em `registros_auditoria` (quem, o quê, por quê). O admin da plataforma não ganha o papel `ADMIN` de nenhum estabelecimento automaticamente.
