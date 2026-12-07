# Catálogo de eventos

Eventos são records imutáveis no pacote raiz do módulo publicador, publicados com `ApplicationEventPublisher` dentro da transação. Consumidores usam `@ApplicationModuleListener` (assíncrono, após commit, com registro persistente de publicação — ADR-007). Consumidores precisam ser **idempotentes**: o mesmo evento pode ser reentregue após falha.

Campos comuns: identificador do agregado, `tenantId` quando aplicável, `occurredAt` (Instant), `correlationId`.

| Evento | Publicador | Consumidores previstos | Fase | Estado |
|---|---|---|---|---|
| `TenantRegistered` | tenant | administration, audit | 3 | Planejado |
| `TenantApproved` / `TenantSuspended` / `TenantBlocked` | tenant | notifications, audit, marketplace (cache) | 3 | Planejado |
| `TeamMemberInvited` | team | notifications (e-mail com link) | 3 | Planejado |
| `TeamMemberJoined` / `TeamMemberDeactivated` | team | audit | 3 | Planejado |
| `AppointmentCreated` | scheduling | notifications (RF49), audit | 5 | Planejado |
| `AppointmentConfirmed` | scheduling | notifications (RF48), audit, lembretes | 5 | Planejado |
| `AppointmentCancelled` | scheduling | notifications, payments (estorno), audit | 5 | Planejado |
| `AppointmentRescheduled` | scheduling | notifications (cancelar lembretes obsoletos), audit | 5 | Planejado |
| `AppointmentStarted` / `AppointmentCompleted` | scheduling | finance, reviews | 5 | Planejado |
| `AppointmentNoShow` | scheduling | customer (política RN06), audit | 5 | Planejado |
| `AppointmentHoldExpired` | scheduling | orders, payments | 5 | Planejado |
| `OrderCompleted` (adiado) | orders | finance | 6 | Planejado |
| `InventoryBelowMinimum` | inventory | notifications (RF36, F2) | F2 | Planejado |
| `PaymentConfirmed` (adiado, ADR-009) | payments | orders, scheduling, finance | 7 | Planejado |
| `PaymentRefunded` (adiado) | payments | finance, notifications | 7 | Planejado |
| `PayoutUpdated` (adiado) | payments | finance, notifications | 7 | Planejado |

Nenhum evento existe ainda no código.
