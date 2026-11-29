# Questões em aberto e divergências documentais

Decisões que **não podem ser inventadas** pela engenharia (PM §55). Cada item tem um identificador usado no código, nos ADRs e na matriz de rastreabilidade. Enquanto a decisão não sai, o backend usa um parâmetro configurável ou uma abstração reversível.

Legenda: **Responsável** = quem precisa decidir. **Bloqueia** = o que não pode ser concluído sem a decisão.

## 1. Divergências entre documentos

| ID | Tema | DR (16/11/2026) | EE (15/10/2026) | MBD | Decisão provisória da engenharia | Responsável | Bloqueia |
|---|---|---|---|---|---|---|---|
| Q-ESCOPO | Escopo do MVP | Todos os itens Alta, com pagamentos, produtos e financeiro | MVP enxuto: agenda + página pública + reserva + notificações; pagamentos e loja numa 2ª onda | — | PM decide: o escopo é o do DR, entregue em dois incrementos (I1 núcleo, I2 comercial). O piloto do EE pode rodar só com I1 | Produto | Nada; orienta a ordem |
| Q-AUTH | Autenticação | RNF01: BCrypt, JWT com refresh na API | — | `senha_hash` em `usuarios` | PM decide: Keycloak. `senha_hash` removido do modelo (ADR-002) | — | Resolvido |
| Q-ESTADOS | Estados do agendamento | 6 estados (RF17) | solicitada, confirmada, **reagendada**, cancelada, concluída, não comparecimento | 4 estados | Estados do RF17 + `EXPIRADO` técnico para reserva temporária não paga. Remarcação é operação auditada, não estado (ADR-005) | Produto | Nada |
| Q-MODALIDADE | Atendimento a domicílio | Não menciona | Não menciona | `A_DOMICILIO`, `NO_ESTABELECIMENTO` | Enum preservado; `A_DOMICILIO` desabilitado por configuração até definir área, deslocamento e preço | Produto | Domicílio |
| Q-TENANT-MODELO | Centro do modelo | Prestador = tenant com equipe | Equipes e salões | Profissional individual (`profissionais.usuario_id`) | Modelo do DR: prestador (tenant) → membros → papéis. O autônomo é um tenant com um membro DONO+PROFISSIONAL | — | Resolvido |
| Q-JORNADA | Intervalos | Um intervalo (`intervalo_inicio/fim`) | Pausas | Sem intervalos | Tabela de intervalos 0..N por jornada (PM §22) | — | Resolvido |
| Q-FAVORITO | Alvo do favorito | RF11: favoritar **prestadores** | — | `favoritos.profissional_id` | Favorito aponta para o prestador. Favoritar profissional pode vir depois | Produto | RF11 (F2) |
| Q-NOSHOW-CAMPO | Contagem de faltas | `cliente.nao_comparecimentos` | — | — | Contador simples não respeita a janela de 90 dias da RN06. Contagem derivada do histórico de agendamentos | — | Resolvido |
| Q-TIPO-USUARIO | Tipo de usuário | `usuario.tipo` | — | `tipo_app` | Sem enum exclusivo. Papéis vêm dos vínculos (`membros_equipe`, `clientes`, role global ADMIN_PLATAFORMA) | — | Resolvido |
| Q-DADOS-PESSOAIS | CPF e nascimento | Não exige para o cliente | Minimização (LGPD) | `cpf` e `data_nascimento` NOT NULL | Não coletados no cadastro. Colunas só entram quando houver finalidade (ex.: KYC do gateway) | Jurídico/Produto | Nada |
| Q-COMISSAO | Incidência da comissão da plataforma | RN07: serviços e produtos **vendidos pelo app**; balcão isento | Comissão **só sobre reservas incrementais** originadas pelo marketplace; evitar cobrança dupla | — | Regras configuráveis por canal (`MARKETPLACE`, `LINK_DIRETO`, `APP`, `RECEPCAO`, `BALCAO`, `WHATSAPP_MANUAL`), categoria, prestador e vigência. Nenhuma taxa cadastrada por padrão. Ponto crítico: reserva pelo **link direto** do salão paga comissão? | Comercial | RF26, RN07 |
| Q-PLATAFORMA | Canal de acesso | Apps React Native + painéis Next.js | Web responsiva primeiro; app nativo só com evidência | — | Backend agnóstico; clients Keycloak para os quatro frontends | Produto | Nada no backend |
| Q-RECURSOS | Recursos compartilhados | Ausente | Regra crítica (sala, cadeira, equipamento) | — | Fora do I1; modelo de agenda preparado para adicionar `recurso_id` com constraint própria (ADR-005) | Produto | Nada no I1 |
| Q-AVALIACAO-PRIO | Avaliações | RF50 Média | P1 | `avaliacoes` | Fase 2 (DR) | — | Resolvido |
| Q-VERIFICACAO | Selo "verificado" | — | Proibir sem processo real | `profissionais.verificado` | Campo não exposto até existir processo | Operações/Jurídico | Nada |

## 2. Decisões comerciais, técnicas e jurídicas pendentes (PM §55)

| ID | Questão | Situação atual no backend | Responsável |
|---|---|---|---|
| Q-GATEWAY | Gateway definitivo (Mercado Pago, Asaas ou Pagar.me) | Só a interface do módulo `payments`; nenhuma integração | Comercial + Engenharia |
| Q-TAXA | Percentual da comissão da plataforma | Sem valor padrão | Comercial |
| Q-SAAS | Mensalidade SaaS | Não modelada | Comercial |
| Q-CANCEL | Política de cancelamento e fronteira exata de 24 h (`>` ou `>=`) | Parâmetro `nepher.scheduling.cancellation.full-refund-min-notice` = PT24H, comparação proposta: `>=` | Produto + Jurídico |
| Q-SINAL | Retenção do sinal | Decisão do prestador por política (RN04) | Produto |
| Q-NOSHOW | Política de no-show e escopo (global ou por prestador) | Parâmetros `threshold=3`, `window=P90D`, **desligada por padrão** | Produto |
| Q-RATEIO | Rateio de despesas indiretas por serviço/produto/profissional | Apresentar margem de contribuição por dimensão; lucro líquido só no total | Financeiro |
| Q-VERIF-PROF | Critérios de verificação profissional (Anvisa/município) | Nenhum selo público | Operações + Jurídico |
| Q-DOMICILIO | Limites do atendimento a domicílio | Desabilitado | Produto |
| Q-WHATSAPP | Provedor WhatsApp (Z-API, Twilio ou API oficial) | Interface `WhatsAppSender` sem implementação real | Engenharia + Comercial |
| Q-STORAGE | Provedor de armazenamento (S3 ou R2) | Abstração compatível com S3 | Engenharia |
| Q-INFRA | Infraestrutura de produção (AWS ECS+RDS ou Railway/Render) | Docker; sem deploy | Engenharia |
| Q-RETENCAO | Política de retenção de dados | Sem expurgo automático | Jurídico |
| Q-MULTI-TENANT-AGENDA | Conflito de agenda de um profissional que trabalha em dois estabelecimentos | Prevenção apenas dentro do tenant (membro). Prevenção global por `usuario_id` avaliada no ADR-005 | Produto |
| Q-MULTIUNIDADE | Estratégia de múltiplas unidades | Cada unidade = um tenant | Produto |
| Q-FISCAL | Fase de emissão fiscal | Fora do MVP | Comercial |
| Q-BANCARIO | Guarda dos dados bancários de repasse (RF03) | Proposta: enviar ao gateway (subconta) e guardar só `conta_gateway_id` | Engenharia + Jurídico |
| Q-VINCULO | Registro do vínculo salão-parceiro (Lei 13.352/2016) | Não modelado; candidato a atributo do membro | Jurídico + Contábil |
| Q-CUSTO-NEG | Custo médio com estoque negativo (venda de balcão) | Proposta: a saída usa o último custo médio conhecido; a próxima entrada recalcula sobre o saldo positivo. Precisa de aprovação | Financeiro |
| Q-RECONHECIMENTO | Reconhecimento de receita (caixa × competência; sinal recebido antes do atendimento) | Proposta: receita reconhecida na conclusão do atendimento/entrega; sinal fica como adiantamento | Financeiro |
| Q-QUALQUER-PROF | Estratégia de "qualquer profissional" | Proposta: menor número de agendamentos no dia; desempate por ordem estável | Produto |
| Q-MARCA | Risco de homonímia da marca NEPHER (EE §14.4) | Não afeta código; nomes de pacote são internos | Jurídico |
| Q-MFA-CRITICO | MFA adicional (step-up) para dados bancários, comissões e operações financeiras | MFA de admin planejado no Keycloak; step-up por ACR pendente | Segurança |

## 3. Decisões técnicas tomadas nesta sessão (registradas em ADR)

| Tema | Decisão | ADR |
|---|---|---|
| Spring Boot 3 (PM, DR) × 4 | Spring Boot **4.1.x**: a linha 3.5 encerrou o suporte OSS em 30/06/2026. Aprovado pelo responsável em 27/11/2026 | ADR-008 |
| PostGIS | Adotado para RF09 (raio em km) | ADR-004 |
| Entrega de eventos | Registro de publicação de eventos do Spring Modulith (outbox), sem Kafka | ADR-007 |
