# ADR-009 — MVP sem gateway e sem vendas; permissões granulares de agenda

- **Status:** aceito
- **Data:** 2026-12-07
- **Decisão de:** responsável do produto
- **Altera:** escopo do incremento comercial (PM §4), ADR-006, ADR-005 (reserva temporária), matriz de permissões v1

## Decisões do produto

1. **Sem gateway de pagamento por enquanto.** Nada de Pix/cartão online, split, estorno, repasse ou conciliação.
2. **Sem vendas a priori** (nem pelo app, nem no balcão). Fica o **controle de estoque** e os **dashboards** para as contas do estabelecimento.
3. **Duração dos serviços em múltiplos de 15 minutos**, padrão 15 (ex.: sobrancelha 15, corte 30, hidratação 60). O profissional pode alterar duração e preço **dos próprios serviços**.
4. **Balcão é exclusivo do administrador** do estabelecimento.
5. **Regra de negócio de permissões de agenda:** perfis Administrador e Profissional, com permissões granulares por profissional configuradas pelo administrador e validação no backend em toda operação (`docs/security/permissions-matrix.md`).

## Consequências técnicas

| Área | Antes | Agora |
|---|---|---|
| Módulo `payments` | Fase 7 | **Adiado**. Resta só o registro de pagamento recebido no local (RF28), dentro de `finance` |
| Módulo `orders` | Fase 6 | **Adiado** (sem vendas) |
| Reserva temporária (ADR-005) | `PENDENTE` com trava de 10 min durante o pagamento | Sem pagamento online, a reserva nasce `CONFIRMADO`. `PENDENTE` fica reservado para uma eventual confirmação manual pelo prestador (Q-CONFIRMACAO). A constraint de exclusão continua obrigatória |
| Cancelamento (RN04/RN05) | Estorno integral/parcial | Não há estorno. Fica só a regra de prazo para o cliente cancelar (Q-CANCEL) |
| No-show (RN06) | Exigir pagamento antecipado | Impossível sem gateway. Faltas são registradas; a penalidade fica pendente (Q-NOSHOW) |
| Comissão da plataforma (RN07) e repasse (RN08) | Split no gateway | Adiados. A monetização da NEPHER no período fica em aberto (Q-MONETIZACAO) |
| Estoque | Baixa por venda + entrada | Entrada, ajuste e consumo interno (uso em atendimento). Sem venda, sem reserva de estoque |
| Financeiro | Receita de vendas | Receita = atendimentos concluídos com pagamento registrado no local. Custos = comissão profissional (se mantida), consumo de estoque e despesas. Sem taxa de gateway nem comissão da plataforma |
| Catálogo | Preço/duração por serviço do tenant | Serviço do tenant com valor padrão + **preço e duração próprios por profissional** em `servico_profissional` |
| Permissões | Papel → permissões fixas | Papel `ADMIN` (tudo) + `PROFISSIONAL` (própria agenda) + **`membro_permissoes`** granulares |
| RN02 | Sugestão de 15 min | **Aprovado**: granularidade de 15 min e duração múltipla de 15, garantida também por CHECK no banco |

## Reversibilidade

As abstrações planejadas no ADR-006 continuam válidas. Ligar pagamentos depois exige: escolher o gateway, reativar `PENDENTE` com expiração para reservas com pagamento antecipado e criar os módulos `payments` e `orders`. Nada do que for construído agora impede isso.

## Complemento — regra v3 "Permissões e Funcionalidades do Profissional" (07/12/2026)

| Tema | Decisão |
|---|---|
| Permissões iniciais | Profissional entra com todas as permissões da própria agenda ligadas; `JORNADA_GERENCIAR` desligada |
| Criar agendamento | Sempre permitido na própria agenda (não é granular) |
| Serviços | Só o admin cadastra, edita a configuração geral e exclui. O profissional ajusta preço e duração com `SERVICOS_AJUSTAR`; o ajuste vale para os novos agendamentos |
| Confirmação | Reserva do cliente confirmada automaticamente e visível na hora na agenda do profissional |
| Estoque | Exclusivo do admin; profissional não consulta nem movimenta |
| **Financeiro** | **Controle financeiro pessoal por profissional**: lançamentos manuais de receitas e despesas, categorias livres, privados. Sem cálculo ou desconto automático de comissão |
| Novas permissões granulares | `SERVICOS_AJUSTAR`, `FINANCEIRO_PROPRIO` |
| Segmento | Genérico (barbearias, salões, estéticas) |

Consequências: RF38, RF41, RN09 e RN13 → `DEFERRED`; o módulo `finance` passa a ter um "livro" por membro (`lancamentos_financeiros.membro_id`), com acesso pelo dono do livro (Q-FIN-ADMIN, Q-FIN-ESTAB).
