# Matriz de rastreabilidade de requisitos

Fonte primária: **Documento de Requisitos — Marketplace de Agendamento de Serviços** (16/11/2026), doravante **DR**.
Fontes secundárias: **Estudo Estratégico de Mercado** (15/10/2026, **EE**), **modelo-1-banco-de-dados.pdf** (**MBD**) e o prompt-mestre do backend (**PM**).

Precedência adotada (PM §3): **decisões do produto registradas em ADR** > PM > DR > EE > MBD. Mudança de escopo de 07/12/2026: ADR-009 (sem gateway, sem vendas, permissões granulares de agenda). Divergências estão em [`open-questions.md`](open-questions.md).

## Legenda

| Campo | Valores |
|---|---|
| Incremento | **I1** = núcleo operacional; **I2** = incremento comercial (MVP completo); **F2** = fase 2 (Média); **F3** = fase 3 (Baixa) |
| Status | `NOT_STARTED`, `IN_PROGRESS`, `IMPLEMENTED`, `TESTED`, `BLOCKED`, `DEFERRED` |

Regras de status:

- `TESTED` só após execução real dos testes correspondentes (`./mvnw clean verify` verde).
- `IMPLEMENTED` = código escrito e compilando, testes ainda não executados.
- Integração externa (gateway, WhatsApp, FCM, SMTP real) nunca é `TESTED` sem homologação com credenciais reais; usa-se a observação "local, não homologado".
- Requisitos Média/Baixa ficam `DEFERRED` até autorização da fase correspondente (DR §8).

> **Estado em 07/12/2026:** `./mvnw clean verify` verde com **72 testes** (49 unitários/arquitetura + 23 de integração com PostgreSQL real). A parte da Fase 3 de RF03, RF04, RF52, RNF03 e RNF05 está testada; os itens seguem `IN_PROGRESS` porque ainda têm partes de fases seguintes (endereço, e-mail de convite, MFA, isolamento nos próximos módulos).
>
> **Estado em 29/11/2026:** primeiro `./mvnw clean verify` verde (29 testes: 20 unitários/arquitetura + 9 de integração com PostgreSQL real). Validação de token, provisionamento e perfil estão testados do lado do backend. O contrato com um Keycloak real (token emitido de verdade) ainda não foi testado.

## Requisitos funcionais (DR §3)

| ID | Descrição | Prio. | Incr. | Módulo | Entidades | Endpoints | Testes | Critério de aceitação | Dependências | Status | Observações |
|---|---|---|---|---|---|---|---|---|---|---|---|
| RF01 | Cadastro do cliente com nome, e-mail, telefone e senha, ou Google/Apple | Alta | I1 | Keycloak + identity, customer | usuarios, clientes | `GET/PATCH /api/v1/me` | `IdentityProvisioningIT` | Identidade criada no Keycloak; primeiro acesso provisiona `usuarios` de forma idempotente | Keycloak; credenciais Google/Apple | IN_PROGRESS | Provisionamento e perfil **testados** (29/11). Faltam contrato OIDC com Keycloak real e login Google/Apple (credenciais externas) |
| RF02 | Verificação de telefone por SMS ou WhatsApp | Alta | I1 | identity | verificacoes_telefone | `POST /api/v1/me/phone/verification`, `.../confirm` | a definir | OTP com expiração, limite de tentativas, uso único, sem log do código | Provedor SMS/WhatsApp (pendente) | NOT_STARTED | Abstração `OtpSender`; provedor real pendente (Q-WHATSAPP) |
| RF03 | Cadastro de prestador com CPF/CNPJ, endereço, categoria e dados bancários | Alta | I1 (dados cadastrais) / I2 (bancários) | tenant, payments | tenant | prestadores, categorias, membros_equipe | `POST /api/v1/tenants`, `GET/PATCH /api/v1/tenants/{id}`, `POST .../resubmit` | `TenantTeamIT`, `DocumentNumberTest`, `TenantStatusTransitionTest` | Gateway (subconta) | IN_PROGRESS | Dados bancários devem ir ao gateway; backend guarda apenas referência (Q-BANCARIO). **Fase 3 (testado 07/12):** cadastro (CPF/CNPJ inclusive alfanumérico, categoria, contato, fuso) e status de aprovação implementados; endereço e geolocalização na Fase 4; dados bancários adiados (ADR-009) |
| RF04 | Dono convida profissionais e recepcionistas por e-mail ou link, com perfil | Alta | I1 | team | tenant | convites_equipe, membros_equipe, membro_papeis, membro_permissoes | `POST/GET /api/v1/tenants/{id}/invitations`, `.../revoke`, `POST /api/v1/invitations/accept` | `TenantTeamIT`, `InvitationTest`, `MemberTest` | notifications (e-mail) | IN_PROGRESS | **Fase 3 (testado 07/12):** convites com token SHA-256, expiração, uso único, papel fixo, restrição opcional por e-mail verificado, revogação; aceite concorrente serializado. Envio de e-mail depende de notifications |
| RF05 | Recuperação de senha por e-mail | Alta | I1 | Keycloak | — | — (Keycloak) | Contrato OIDC (Fase 2) | Fluxo "Forgot password" do realm habilitado | SMTP | IN_PROGRESS | `resetPasswordAllowed=true` no realm de dev; SMTP real pendente |
| RF06 | Login com biometria no app após o primeiro acesso | Média | F2 | frontend | — | — | — | — | — | DEFERRED | Biometria é do dispositivo; backend não armazena dado biométrico |
| RF07 | Serviços com nome, descrição, duração, preço, fotos e profissionais | Alta | I1 | catalog, storage | servicos, servico_profissional, midias | `GET/POST /api/v1/tenants/{id}/services` | a definir | Preço ≥ 0, duração > 0 e múltipla da granularidade; profissional do mesmo tenant | storage | NOT_STARTED | **07/12:** duração múltipla de 15 min (padrão 15); preço e duração próprios por profissional em `servico_profissional`, editáveis pelo próprio profissional (ADR-009). **07/12:** (v3) só o admin cadastra/exclui serviços; profissional ajusta preço e duração com `SERVICOS_AJUSTAR` |
| RF08 | Perfil público: fotos, horário, endereço, formas de pagamento | Alta | I1 | tenant, marketplace | prestadores, enderecos, horarios_funcionamento | `GET /api/v1/marketplace/providers/{id}` | a definir | Só prestadores aprovados e ativos aparecem | — | NOT_STARTED | |
| RF09 | Busca por categoria, nome, serviço e raio em km | Alta | I1 | marketplace | prestadores, enderecos (geografia) | `GET /api/v1/marketplace/providers` | a definir | Resposta ≤ 1 s em carga documentada (RNF06) | PostGIS | NOT_STARTED | PostGIS adotado (ADR-004) |
| RF10 | Filtros por preço, avaliação, distância e disponibilidade hoje | Média | F2 | marketplace | — | — | — | — | RF50 | DEFERRED | |
| RF11 | Favoritar prestadores | Média | F2 | customer | favoritos | — | — | — | — | DEFERRED | MBD liga favorito a profissional; DR a prestador (Q-FAVORITO) |
| RF12 | Mapa com prestadores próximos | Baixa | F3 | marketplace | — | — | — | — | — | DEFERRED | |
| RF13 | Jornada por profissional, por dia da semana, com intervalos | Alta | I1 | scheduling | jornadas, intervalos_jornada | `/api/v1/tenants/{id}/professionals/{mid}/working-hours` | a definir | Alteração não apaga agendamentos confirmados | — | NOT_STARTED | Múltiplos intervalos (PM §22). **07/12:** admin gerencia a jornada de todos; profissional só a própria e só com `JORNADA_GERENCIAR` |
| RF14 | Bloqueios (folga, férias, feriado) | Alta | I1 | scheduling | bloqueios | `/api/v1/tenants/{id}/blocks` | a definir | Bloqueio sobre agendamento existente exige política explícita | — | NOT_STARTED | **07/12:** profissional bloqueia a própria agenda com `AGENDA_BLOQUEAR`; admin bloqueia qualquer agenda |
| RF15 | Cliente escolhe serviço, profissional ou "qualquer um", data e horário | Alta | I1 | scheduling | agendamentos | `GET .../availability`, `POST /api/v1/appointments` | concorrência | Alocação "qualquer um" transacional | — | NOT_STARTED | **07/12:** reserva do cliente confirmada automaticamente, sem aceite do profissional |
| RF16 | Só mostra horários em que a duração inteira cabe | Alta | I1 | scheduling | — | `GET .../availability` | unitário de disponibilidade | Nenhum slot ultrapassa jornada, pausa ou bloqueio | — | NOT_STARTED | |
| RF17 | Status: pendente, confirmado, em atendimento, concluído, cancelado, não compareceu | Alta | I1 | scheduling | agendamentos, historico_agendamento | operações de domínio | máquina de estados | Só transições da matriz (ADR-005) | — | NOT_STARTED | + `EXPIRADO` técnico para reserva temporária (Q-ESTADOS) |
| RF18 | Cliente cancela ou remarca dentro da política | Alta | I1 | scheduling | politicas_agendamento | `POST /api/v1/appointments/{id}/cancel`, `/reschedule` | a definir | Política vigente na reserva preservada (snapshot) | RN04 | NOT_STARTED | **07/12:** sem estorno (ADR-009); só o prazo de cancelamento/remarcação do cliente |
| RF19 | Recepcionista agenda por cliente, inclusive sem conta | Alta | I1 | scheduling, customer | clientes (balcão) | `POST /api/v1/tenants/{id}/appointments` | a definir | Cliente de balcão sem conta Keycloak | — | NOT_STARTED | **07/12:** balcão exclusivo do administrador do estabelecimento (ADR-009); recepcionista fora do núcleo (Q-RECEPCIONISTA) |
| RF20 | Agenda do dia/semana por profissional | Alta | I1 | scheduling | — | `GET /api/v1/tenants/{id}/schedule` | a definir | Profissional vê só a própria agenda, salvo permissão | — | NOT_STARTED | **07/12:** profissional vê só a própria agenda; admin vê todas; dados de cliente dependem de `CLIENTES_VISUALIZAR` |
| RF21 | Múltiplos serviços em sequência | Média | F2 | scheduling | agendamento_itens | — | — | — | — | DEFERRED | EE trata como regra crítica; DR como Média |
| RF22 | Lista de espera | Baixa | F3 | scheduling | — | — | — | — | — | DEFERRED | |
| RF23 | Agendamento recorrente | Baixa | F3 | scheduling | — | — | — | — | — | DEFERRED | |
| RF24 | Pagamento online por Pix e cartão via gateway | Alta | Adiado | payments | pagamentos, tentativas_pagamento | `POST /api/v1/orders/{id}/payments` | a definir | Cartão nunca passa pelo backend | Gateway (pendente) | DEFERRED | Bloqueado pela escolha do gateway (Q-GATEWAY); abstração pode avançar. **07/12:** sem gateway de pagamento por decisão do produto (ADR-009) |
| RF25 | Prestador escolhe pagamento antecipado, sinal (%) ou no local | Alta | Adiado | tenant, payments | politicas_agendamento | — | — | — | — | DEFERRED | **07/12:** sem gateway de pagamento por decisão do produto (ADR-009) |
| RF26 | Split automático | Alta | Adiado | payments | regras_comissao_plataforma | — | — | Só via mecanismo do gateway, sem escrow próprio | Gateway | DEFERRED | Q-GATEWAY, Q-TAXA. **07/12:** sem gateway de pagamento por decisão do produto (ADR-009) |
| RF27 | Estorno total ou parcial conforme política | Alta | Adiado | payments | estornos | — | — | Idempotente; sem estorno duplicado | Gateway | DEFERRED | **07/12:** sem gateway de pagamento por decisão do produto (ADR-009) |
| RF28 | Registro de pagamento no local | Alta | I2 | payments, finance | pagamentos | — | — | — | — | NOT_STARTED | **07/12:** mantido: registro do pagamento recebido no local, base da receita nos dashboards (módulo `finance`). **07/12:** (v3) vira lançamento manual de receita no financeiro pessoal do profissional |
| RF29 | Cartão salvo tokenizado | Média | F2 | payments | — | — | — | — | Gateway | DEFERRED | |
| RF30 | Pacotes e assinaturas | Baixa | F3 | — | — | — | — | — | — | DEFERRED | |
| RF31 | Produtos com nome, fotos, preço, custo e estoque | Alta | I2 | inventory | produtos | `GET/POST /api/v1/tenants/{id}/products` | a definir | — | storage | NOT_STARTED | **07/12:** mantido como controle de estoque, sem venda (ADR-009); preço de venda opcional |
| RF32 | Compra de produtos no app com retirada | Alta | Adiado | orders, inventory | pedidos, itens_pedido, reservas_estoque | `POST /api/v1/orders` | concorrência de estoque | Sem estoque negativo no app (RN10) | payments | DEFERRED | **07/12:** sem vendas por decisão do produto (ADR-009) |
| RF33 | Venda no balcão, junto ou separada do atendimento | Alta | Adiado | orders | pedidos | — | — | Estoque negativo permitido com alerta (RN10) | — | DEFERRED | **07/12:** sem vendas por decisão do produto (ADR-009) |
| RF34 | Baixa automática e entrada manual de mercadoria | Alta | I2 | inventory | movimentos_estoque | — | — | Custo médio ponderado (RN11) | — | NOT_STARTED | **07/12:** sem baixa por venda; movimentos de entrada, ajuste e consumo interno (ADR-009) |
| RF35 | Insumos por serviço baixam estoque | Média | F2 | inventory | insumos_servico | — | — | — | — | DEFERRED | |
| RF36 | Alerta de estoque mínimo | Média | F2 | inventory, notifications | — | — | — | — | — | DEFERRED | |
| RF37 | Toda venda gera lançamento de receita | Alta | I2 | finance | lancamentos | — | — | — | orders | NOT_STARTED | **07/12:** receita = atendimentos concluídos com pagamento registrado no local (sem vendas de produto). **07/12:** (v3) sem lançamento automático: o profissional registra receitas manualmente (Q-FIN-ORIGEM) |
| RF38 | Custos automáticos por venda | Alta | I2 | finance | lancamentos | — | — | Sem duplicidade de taxa/comissão | payments | DEFERRED | **07/12:** sem taxa de gateway e sem comissão da plataforma; custos = comissão profissional (Q-COMISSAO-PROF) e consumo de estoque. **07/12:** (v3) sem cálculo automático de custos/comissões |
| RF39 | Despesas fixas e variáveis por categoria | Alta | I2 | finance | despesas, categorias_financeiras | — | — | — | — | NOT_STARTED | **07/12:** (v3) despesas registradas pelo próprio profissional, privadas |
| RF40 | Lucro bruto e líquido por período, serviço, produto e profissional | Alta | I2 | finance | — | `GET /api/v1/tenants/{id}/finance` | a definir | Sem rateio inventado; margem de contribuição por dimensão | — | NOT_STARTED | Q-RATEIO. **07/12:** (v3) por profissional, sobre os próprios lançamentos; sem rateio |
| RF41 | Comissões a pagar por profissional | Alta | I2 | finance | comissoes_profissional | — | — | Snapshot da regra (RN09) | — | DEFERRED | **07/12:** (v3) o sistema não calcula nem desconta comissões |
| RF42 | Extrato de repasses recebidos | Alta | Adiado | payments, finance | repasses | — | — | — | Gateway | DEFERRED | **07/12:** sem repasses sem gateway (ADR-009) |
| RF43 | Exportação Excel e PDF | Média | F2 | finance | — | — | — | — | — | DEFERRED | |
| RF44 | Fluxo de caixa projetado | Baixa | F3 | finance | — | — | — | — | — | DEFERRED | |
| RF45 | Indicadores: faturamento, lucro líquido, margem, ticket médio, atendimentos | Alta | I2 | finance (dashboard) | — | `GET /api/v1/tenants/{id}/dashboard` | Fluxo 14 | Coerente com lançamentos de origem | — | NOT_STARTED | **07/12:** (v3) dashboard financeiro pessoal por profissional, com `FINANCEIRO_PROPRIO`; atendimentos contados da agenda |
| RF46 | Gráficos faturamento × custo e ranking de lucratividade | Alta | I2 | finance (dashboard) | — | idem | — | — | — | NOT_STARTED | **07/12:** (v3) gráficos sobre os lançamentos do próprio profissional |
| RF47 | Taxa de ocupação e de não comparecimento | Média | F2 | scheduling | — | — | — | — | — | DEFERRED | |
| RF48 | Push e WhatsApp: confirmação, lembretes 24h/2h, cancelamento, remarcação | Alta | I1 | notifications | notificacoes, dispositivos_push | `POST /api/v1/me/devices` | a definir | Falha de envio não desfaz agendamento | FCM; WhatsApp (pendente) | NOT_STARTED | |
| RF49 | Prestador avisado de novo agendamento e cancelamento | Alta | I1 | notifications | notificacoes | — | — | — | — | NOT_STARTED | |
| RF50 | Avaliação 1–5 com comentário após atendimento concluído | Média | F2 | reviews | avaliacoes | — | — | RN12 | — | DEFERRED | |
| RF51 | Prestador responde avaliações | Baixa | F3 | reviews | — | — | — | — | — | DEFERRED | |
| RF52 | Admin aprova/suspende/bloqueia; comissão por categoria/prestador; GMV, receita, repasses, disputas | Alta | I1 (aprovação) / I2 (comissão, indicadores) | administration | prestadores, regras_comissao_plataforma, registros_auditoria | `/api/v1/admin/**` | `/api/v1/admin/providers/**`, `/api/v1/admin/categories/**` | `TenantTeamIT#platformModerationCycle` | Keycloak MFA | IN_PROGRESS | **07/12:** comissão da plataforma, repasses e disputas adiados (ADR-009); aprovação/suspensão e indicadores seguem. **Fase 3 (testado 07/12):** aprovar, pedir complementação, suspender, bloquear e reativar com justificativa e auditoria; categorias pelo admin. MFA de admin e indicadores pendentes |

## Requisitos não funcionais (DR §4)

| ID | Categoria | Requisito | Incr. | Implementação planejada | Testes | Status | Observações |
|---|---|---|---|---|---|---|---|
| RNF01 | Segurança | Senhas BCrypt; JWT com refresh; HTTPS | I1 | **Alterado pelo PM:** senhas, emissão de JWT e refresh tokens ficam no Keycloak. O backend é Resource Server e valida assinatura (JWKS), issuer, audience e expiração | `JwtValidationTest`, `IdentityProvisioningIT` | TESTED | Lado do backend testado em 29/11 (assinatura, issuer, audiência, expiração, adulteração). HTTPS depende da infraestrutura. Mudança registrada no ADR-002 |
| RNF02 | Segurança | Cartão nunca passa pelo servidor | I2 | Tokenização no SDK do gateway | — | DEFERRED | **07/12:** sem pagamento com cartão no MVP (ADR-009) |
| RNF03 | Segurança | Isolamento por tenant | I1 | `tenant_id` + validação de vínculo por operação + FKs compostas (ADR-003) | Fluxo 11: `TenantTeamIT#nonMemberCannotSeeTenant`, `#ownerOrAdminRule`, `#deactivationRevokesAccessImmediately` | IN_PROGRESS | **Fase 3 (testado 07/12):** `TenantAccess` (vínculo lido do banco a cada requisição, 404 para não membro, dono do recurso + permissão granular), consultas escopadas por tenant, `UNIQUE (tenant_id, id)` em membros para FKs compostas |
| RNF04 | LGPD | Consentimento, política, exportação e exclusão | I1 | `registros_consentimento`, solicitações de titular | — | NOT_STARTED | Bases legais a validar com jurídico |
| RNF05 | Auditoria | Log de alterações de agendamentos, preços e lançamentos | I1 | `registros_auditoria` + histórico por agregado | — | IN_PROGRESS | **Fase 3 (testado 07/12):** `registros_auditoria` append-only (trigger bloqueia UPDATE/DELETE/TRUNCATE), gravado na mesma transação; negações em transação própria |
| RNF06 | Desempenho | Horários livres e busca ≤ 1 s | I1 | Índices, projeções, PostGIS | carga (Fase 10) | NOT_STARTED | Meta só vale sob carga documentada |
| RNF07 | Disponibilidade | 99,5%/mês; backup diário; retenção de 30 dias | I1 | Infra (pendente) | — | NOT_STARTED | Q-INFRA |
| RNF08 | Escalabilidade | API sem estado, múltiplas instâncias | I1 | Sessão `STATELESS`; jobs com lock no banco | — | IN_PROGRESS | |
| RNF09 | Usabilidade | Agendar em até 4 telas; Android 9+/iOS 15+ | — | Frontend; o backend expõe disponibilidade + reserva em poucas chamadas | — | NOT_STARTED | Fora deste repositório |
| RNF10 | Fuso e moeda | UTC no banco; exibição no fuso do prestador; centavos inteiros | I1 | `TIMESTAMPTZ`, `hibernate.jdbc.time_zone=UTC`, `BIGINT` em centavos, `ZoneId` por prestador | — | IN_PROGRESS | MBD usa `decimal(10,2)`, substituído (model-evolution.md) |
| RNF11 | Observabilidade | Logs centralizados, métricas e alerta de erros | I1 | Logs estruturados ECS, Actuator/Micrometer/Prometheus, correlation ID; Sentry por configuração | — | IN_PROGRESS | Sentry ainda não integrado |

## Regras de negócio (DR §5)

Valores entre colchetes são **sugestões não aprovadas** (DR §5). Todos viram parâmetros configuráveis.

| ID | Regra | Incr. | Módulo | Implementação planejada | Status | Observações |
|---|---|---|---|---|---|---|
| RN01 | Sem sobreposição por profissional; trava de [10 min] durante pagamento | I1 | scheduling | `EXCLUDE USING gist` em `tstzrange` + reserva `PENDENTE` com `expira_em` (ADR-005) | NOT_STARTED | **07/12:** sem pagamento online não há trava de 10 min; reserva nasce CONFIRMADO. A proibição de sobreposição continua obrigatória |
| RN02 | Slots de [15 min]; fim não passa da jornada | I1 | scheduling | `nepher.scheduling.slot-granularity` | NOT_STARTED | **07/12:** **aprovado**: granularidade de 15 min; duração de serviço múltipla de 15 (CHECK no banco) |
| RN03 | Antecedência mínima [1 h] e máxima [60 dias] | I1 | scheduling | Política por prestador com padrão global | NOT_STARTED | |
| RN04 | Cancelamento pelo cliente: > [24 h] estorno integral; menos, prestador decide sobre o sinal | I1/I2 | scheduling, payments | Snapshot da política na reserva | NOT_STARTED | Fronteira exata de 24 h a formalizar (Q-CANCEL). **07/12:** sem estorno; resta o prazo mínimo para cancelamento pelo cliente (Q-CANCEL) |
| RN05 | Cancelamento pelo prestador: estorno integral sempre | I1/I2 | scheduling, payments |  | DEFERRED | **07/12:** sem estorno sem gateway (ADR-009) |
| RN06 | [3] faltas em 90 dias: pagamento antecipado obrigatório | I1 | scheduling, customer | Contagem derivada do histórico, não de contador | NOT_STARTED | Escopo global ou por prestador pendente (Q-NOSHOW). **07/12:** pagamento antecipado impossível sem gateway; faltas só registradas, penalidade pendente (Q-NOSHOW) |
| RN07 | Comissão da plataforma sobre vendas pelo app; balcão isento | Adiado | payments | `regras_comissao_plataforma` por canal/categoria/prestador/vigência | DEFERRED | Diverge do EE (Q-COMISSAO). **07/12:** sem gateway (ADR-009); monetização em aberto (Q-MONETIZACAO) |
| RN08 | Repasse segue prazo do gateway | Adiado | payments | Datas vindas do gateway, nunca fixas no código | DEFERRED | Q-GATEWAY. **07/12:** sem gateway (ADR-009) |
| RN09 | Comissão profissional: % ou fixa, sobre bruto ou líquido | I2 | finance, catalog | Snapshot por item vendido | DEFERRED | Arredondamento: HALF_EVEN em centavos (proposta). **07/12:** (v3) sem comissão automática |
| RN10 | Sem estoque negativo no app; balcão avisa mas permite | I2 | inventory |  | NOT_STARTED | Custo médio com estoque negativo indefinido (Q-CUSTO-NEG). **07/12:** sem vendas; proposta: saídas de ajuste/consumo não deixam estoque negativo (Q-ESTOQUE-NEG) |
| RN11 | Custo médio ponderado recalculado a cada entrada | I2 | inventory | | NOT_STARTED | |
| RN12 | Só avalia atendimento concluído, uma vez, em até [30 dias] | F2 | reviews | | DEFERRED | RF50 é Média |
| RN13 | Lucro líquido = receita − taxa gateway − comissão plataforma − comissão profissional − custo produtos/insumos − despesas | I2 | finance |  | DEFERRED | Rateio por dimensão pendente (Q-RATEIO). **07/12:** sem taxa de gateway nem comissão da plataforma: lucro = receita − comissão profissional − consumo de estoque − despesas. **07/12:** (v3) sem fórmula fixa; o dashboard soma receitas e despesas registradas pelo profissional |

## Itens oriundos do Estudo Estratégico sem RF correspondente

| Origem | Item | Tratamento |
|---|---|---|
| EE §6.2 | Recursos compartilhados (sala, cadeira, equipamento) | Fora do DR. Modelo preparado (ADR-005), implementação condicionada a aprovação (Q-RECURSOS) |
| EE §6.2 | Agendamentos da recepção/WhatsApp na mesma agenda | Coberto por RF19 + canal `WHATSAPP_MANUAL` |
| EE §6.2 | Proibir selo "profissional verificado" sem processo | `profissionais.verificado` do MBD não será exposto publicamente (Q-VERIFICACAO) |
| EE §8.2 | Link direto do estabelecimento | Canal `LINK_DIRETO` na origem do pedido; impacta Q-COMISSAO |
| EE §14.2 | Registro do vínculo salão-parceiro (Lei 13.352/2016) | Q-VINCULO |
