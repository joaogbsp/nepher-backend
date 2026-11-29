# ADR-001 — Monólito modular com Spring Modulith

- **Status:** aceito
- **Data:** 2026-11-27

## Contexto

O DR (§6) pede "um monólito modular que pode ser dividido em serviços depois". A equipe é pequena e o MVP precisa de transações consistentes entre agenda, pedidos e pagamentos. Microsserviços trariam rede, consistência eventual e operação distribuída sem benefício comprovado.

## Decisão

- Uma aplicação Spring Boot, um banco, módulos por domínio em `br.com.nepher.<modulo>`.
- Spring Modulith verifica as fronteiras em teste (`ApplicationModules.verify()`): sem ciclos, sem acesso a `internal` de outro módulo.
- API pública do módulo = tipos no pacote raiz (fachadas, eventos, DTOs de integração). Implementação em `internal`.
- `shared` é módulo `OPEN` e só contém tipos sem regra de domínio.
- Comunicação: chamada síncrona à fachada quando a operação precisa de resposta/atomicidade; evento quando é efeito colateral (ADR-007).
- Fora de escopo: Kafka, Kubernetes, service mesh, CQRS distribuído, Event Sourcing.

## Consequências

- Extração futura de um módulo é viável porque as dependências são explícitas e verificadas.
- Disciplina necessária: nenhuma consulta SQL cruza tabelas de outro módulo, exceto em read models documentados (dashboards).
- A documentação de módulos é gerada pelo `Documenter` do Spring Modulith em `target/spring-modulith-docs`.
