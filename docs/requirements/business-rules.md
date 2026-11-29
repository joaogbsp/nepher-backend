# Regras de negócio — interpretação de engenharia

Detalha como cada RN do DR será implementada. Valores marcados com **(sugestão)** vêm dos colchetes do DR §5 e ainda não foram aprovados. Todos ficam em `nepher.*` no `application.yml`, com sobrescrita por prestador quando indicado. Nenhum aparece como número mágico no código.

## Agenda

| RN | Parâmetro | Padrão | Por prestador? | Interpretação |
|---|---|---|---|---|
| RN01 | `nepher.scheduling.hold-duration` | `PT10M` (sugestão) | Não | Agendamento nasce `PENDENTE` com `reserva_expira_em`. Enquanto pendente, ocupa a agenda pela mesma constraint de exclusão dos confirmados. A expiração vira `EXPIRADO` por job e também de forma "preguiçosa" dentro da transação de nova reserva (ADR-005) |
| RN02 | `nepher.scheduling.slot-granularity` | `PT15M` (sugestão) | Não, no I1 | Início dos slots alinhado à granularidade, contada a partir do início de cada janela livre. O fim do serviço precisa caber na janela (jornada − intervalos − bloqueios − ocupações) |
| RN03 | `nepher.scheduling.min-advance` / `max-advance` | `PT1H` / `P60D` (sugestão) | Sim | Comparação feita em `Instant` (UTC); a data máxima é calculada no fuso do prestador |
| RN04 | `nepher.scheduling.cancellation.full-refund-min-notice` | `PT24H` (sugestão) | Sim | Estorno integral se `inicio − agora >= aviso` (fronteira a formalizar, Q-CANCEL). Abaixo disso, vale a política do prestador **vigente no momento da reserva** (snapshot) |
| RN05 | — | — | — | Cancelamento iniciado pelo prestador (DONO/RECEPCIONISTA/PROFISSIONAL autorizado) sempre gera estorno integral do que foi pago |
| RN06 | `nepher.scheduling.no-show.enabled` / `threshold` / `window` | `false` / `3` / `P90D` (sugestão) | Escopo pendente (Q-NOSHOW) | Contagem por `COUNT` de agendamentos `NAO_COMPARECEU` na janela. Política desligada até aprovação: o sistema registra, mas não pune |

## Comercial e financeiro

| RN | Interpretação |
|---|---|
| RN07 | Comissão da plataforma resolvida por regra com prioridade: prestador > categoria > global, filtrada por canal e vigência. Canal `BALCAO` isento por padrão (DR). A origem do pedido é definida pelo **servidor** a partir do endpoint e do contexto autenticado, nunca por campo livre do cliente |
| RN08 | Datas de repasse vêm do gateway. Nada de D+1/D+30 fixo no código |
| RN09 | Base `BRUTO` = preço do item; base `LIQUIDO` = preço − taxa do gateway rateada no item − comissão da plataforma do item (definição a validar). Cálculo em `BigDecimal` com arredondamento `HALF_EVEN` para centavos. Snapshot da regra no item |
| RN10 | Venda pelo app reserva estoque na criação do pedido (com expiração ligada ao pagamento) e bloqueia saldo negativo com `UPDATE ... WHERE estoque - reservado >= qtd`. Balcão permite negativo, registra alerta e auditoria |
| RN11 | Custo médio = (saldo × custo atual + qtd entrada × custo entrada) / (saldo + qtd entrada), com saldo positivo. Com saldo negativo: Q-CUSTO-NEG |
| RN12 | Fase 2 |
| RN13 | Lucro líquido gerencial do período = Σ receitas − Σ (taxas gateway + comissão plataforma + comissão profissional + custo de produtos/insumos) − Σ despesas por competência. Por dimensão (serviço/produto/profissional) mostra-se **margem de contribuição**, sem rateio de despesas comuns (Q-RATEIO) |

## Snapshots obrigatórios

Mudanças de catálogo, preço, política ou comissão **não** alteram registros já constituídos. Guardam cópia no momento do fato:

- Agendamento: nome do serviço, duração, preço, política de cancelamento e de pagamento antecipado.
- Item de pedido: preço unitário, custo unitário, regra de comissão profissional e da plataforma.
- Comissão profissional: tipo, valor, base e valor calculado.
