# ADR-006 — Gateway de pagamento

- **Status:** **adiado** pelo ADR-009 (07/12/2026): sem gateway no MVP. O conteúdo vale como referência para quando pagamentos forem retomados
- **Data:** 2026-11-27

## Contexto

O DR lista Mercado Pago, Asaas e Pagar.me (Pix, cartão, split, subcontas). O EE alerta contra escrow próprio. A escolha é comercial (taxas, prazos, KYC de subconta).

## Decisão

- O módulo `payments` define portas próprias, desenhadas **depois** da escolha, conforme as capacidades verificadas do provedor. Não haverá integração com os três ao mesmo tempo.
- Regras independentes do provedor, que podem avançar antes da escolha:
  - máquina de estados interna (`PENDENTE`, `PROCESSANDO`, `AUTORIZADO`, `CONFIRMADO`, `FALHOU`, `CANCELADO`, `ESTORNADO_PARCIALMENTE`, `ESTORNADO`, `EM_DISPUTA`) com transições monotônicas, para que um webhook fora de ordem não cause regressão;
  - `eventos_webhook` com unicidade por `(provedor, id_evento_externo)`;
  - confirmação só por webhook com assinatura validada **e** consulta de status ao provedor; nunca pela resposta do frontend;
  - verificação de valor, moeda e referência;
  - job de conciliação com lock no banco.
- Cartão tokenizado no frontend pelo SDK oficial (RNF02).
- Dados bancários do prestador (RF03) enviados ao provedor na criação da subconta; o backend guarda só o identificador (Q-BANCARIO).

## Critérios para escolher o gateway (a preencher pelo time comercial)

Split nativo com subcontas, Pix com webhook, estorno parcial, prazo e custo de repasse, antecipação, KYC de MEI/CPF, sandbox, documentação de assinatura de webhook, SLA.
