# ADR-003 — Multi-tenancy por discriminador

- **Status:** aceito
- **Data:** 2026-11-27

## Contexto

Cada prestador é um tenant (DR §1, §7). Haverá centenas a poucos milhares de tenants pequenos em São Luís no horizonte do piloto (EE §9.2). O marketplace precisa consultar vários tenants de uma vez (busca pública).

## Opções

| Opção | Prós | Contras |
|---|---|---|
| Banco por tenant | Isolamento físico | Custo e operação inviáveis; busca cruzada difícil |
| Schema por tenant | Isolamento lógico forte | Migrações N vezes; pool por schema; busca cruzada complexa |
| **Schema compartilhado + `tenant_id`** | Simples, barato, busca pública direta | Isolamento depende da aplicação e de constraints |

## Decisão

Schema compartilhado com `tenant_id`, reforçado por:

1. Repositórios de dados privados exigem `tenantId` como parâmetro.
2. `UNIQUE (tenant_id, id)` nos pais + FKs compostas nos filhos, para o banco recusar referências entre tenants.
3. Índices iniciados por `tenant_id`.
4. Autorização contextual a cada operação, consultando o vínculo no banco (não confiar no header nem em role do JWT).
5. Contexto de tenant passado explicitamente, sem `ThreadLocal`.
6. Row-Level Security **adiada** e reavaliada após a Fase 5 (riscos com pool, jobs, marketplace e admin).
7. Testes de isolamento obrigatórios por endpoint.

## Consequências

- Não depende de filtro automático do ORM (`@Filter`/`@TenantId`), que falha silenciosamente em consultas nativas.
- Toda nova tabela de tenant passa por checklist: `tenant_id NOT NULL`, FK composta, índice, teste de isolamento.
