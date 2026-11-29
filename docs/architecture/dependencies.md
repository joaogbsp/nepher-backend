# Dependências permitidas entre módulos

Regra geral: dependência síncrona só para **consultas ou comandos que exigem resposta imediata e atomicidade**. Efeitos colaterais (notificar, auditar, lançar no financeiro) acontecem por evento.

```mermaid
flowchart LR
    shared((shared))
    security --> shared
    identity --> security
    identity --> shared
    tenant --> identity
    team --> tenant
    team --> identity
    customer --> identity
    catalog --> team
    marketplace --> catalog
    marketplace --> tenant
    scheduling --> catalog
    scheduling --> team
    scheduling --> customer
    orders --> catalog
    orders --> inventory
    orders --> customer
    payments --> orders
    finance -. eventos .-> payments
    finance -. eventos .-> orders
    notifications -. eventos .-> scheduling
    notifications -. eventos .-> team
    audit -. eventos .-> scheduling
    administration --> tenant
```

Linhas tracejadas: o módulo da esquerda **escuta eventos** do módulo da direita, sem chamá-lo.

## Regras verificadas

1. Sem ciclos (Spring Modulith `verify()`).
2. Nenhum acesso a `..internal..` de outro módulo.
3. Controllers não dependem de classes `*Repository` de outros módulos (`ArchitectureRulesTest`).
4. Sem injeção por campo (`@Autowired` em atributo).
5. `shared` não depende de nenhum módulo de domínio.

## Decisões de atomicidade (planejadas)

| Operação | Atômica com | Eventualmente consistente com |
|---|---|---|
| Criar agendamento | Constraint de agenda, snapshot de preço/política | Notificações, auditoria |
| Confirmar pagamento → confirmar agendamento | Pagamento e agendamento no mesmo commit, quando a reserva ainda é válida | Lançamentos financeiros, notificações |
| Venda de balcão | Pedido + baixa de estoque | Lançamentos financeiros |
| Estorno | Registro do estorno + estado do pagamento | Financeiro, notificações |
