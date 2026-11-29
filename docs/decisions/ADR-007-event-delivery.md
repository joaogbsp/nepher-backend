# ADR-007 — Entrega confiável de eventos

- **Status:** aceito (implementação na Fase 5)
- **Data:** 2026-11-27

## Decisão

- Eventos de domínio publicados com `ApplicationEventPublisher` dentro da transação do agregado.
- Consumidores com `@ApplicationModuleListener` (transacional, assíncrono, após commit).
- **Registro de publicação de eventos do Spring Modulith** (outbox transacional) persistido no PostgreSQL: a publicação é gravada no mesmo commit e marcada como concluída quando o listener termina. Publicações incompletas são reprocessadas na inicialização e por job.
- Um único mecanismo: não haverá outbox próprio em paralelo. A tabela `EventoOutbox` candidata do PM é atendida pelo registro do Modulith.
- O schema do registro será criado por migração Flyway (V7), copiado do DDL oficial da versão do Spring Modulith em uso, e não pela inicialização automática.
- Consumidores idempotentes (ex.: notificação com chave `(evento, destinatário, canal)` única).
- Kafka e RabbitMQ ficam fora do MVP. Se um módulo for extraído, a externalização de eventos do Modulith é o caminho.

## Consequências

- Falha no envio de push ou WhatsApp não desfaz o agendamento (o listener roda depois do commit).
- Ainda não implementado: a dependência `spring-modulith-starter-jpa` entra junto com o primeiro evento.
