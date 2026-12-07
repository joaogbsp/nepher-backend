# Evolução do modelo de dados

Compara o **modelo inicial** (`source/modelo-1-banco-de-dados.pdf`, MBD), o **modelo do DR** (§7, 18 entidades) e o **modelo-alvo** adotado.

## Situação do banco existente

O repositório tinha `nepher/src/main/resources/db/V001__criar_tabela_usuario.db`. O arquivo **nunca foi executado pelo Flyway**: a extensão era `.db` (o Flyway só lê `.sql`), ele estava fora de `db/migration` e o Flyway nem era dependência do projeto. Não há ambiente compartilhado com esse schema, então ele foi substituído por `V1__initial_identity_schema.sql` sem necessidade de migração de dados.

Se algum desenvolvedor criou a tabela manualmente no próprio banco local, basta recriar o banco de dev (`docker compose down -v`).

## Comparação por entidade

| MBD | DR §7 | Modelo-alvo | Mudança e motivo |
|---|---|---|---|
| `usuarios` com `senha_hash`, `cpf` e `data_nascimento` NOT NULL | `usuario` com `senha_hash`, `tipo` | `usuarios` com `identity_issuer`+`identity_subject` | Senha sai (Keycloak, ADR-002). CPF e nascimento só quando houver finalidade (LGPD). Sem `tipo`: os papéis vêm dos vínculos |
| `clientes (usuario_id)` | `cliente (usuario_id, nao_comparecimentos)` | `clientes (id, usuario_id NULL, nome, telefone, ...)` | `usuario_id` opcional para cliente de balcão sem conta (RF19). Faltas derivadas do histórico (RN06 tem janela de 90 dias) |
| `profissionais (usuario_id, nome_negocio, cnpj_mei, verificado)` | `prestador` + `membro_equipe` | `prestadores` (tenant) + `membros_equipe` + `membro_papeis` | O MBD mistura negócio e pessoa. No alvo, o negócio é o tenant e a pessoa é membro. `verificado` não é exposto (EE §6.2) |
| — | `prestador (lat, lng, fuso, status, id_conta_gateway)` | `prestadores` + `enderecos` com `geography(Point,4326)` | PostGIS para RF09 (ADR-004) |
| `enderecos (usuario_id, latitude, longitude)` | dentro de `prestador` | `enderecos` com dono polimórfico controlado (`prestador_id` ou `cliente_id`, exatamente um) | Prestador e cliente têm endereços |
| `categorias (id int)` | `categoria` | `categorias (id uuid, slug, nome, ativo)` | Gerenciadas pelo admin |
| `servicos_oferecidos (profissional_id, preco decimal, atendimento)` | `servico (prestador_id, preco_centavos)` + `servico_profissional` | `servicos (tenant_id, preco_centavos BIGINT, duracao_min, modalidade)` + `servico_profissional (comissao_tipo, comissao_valor, comissao_base)` | Serviço pertence ao tenant; vários profissionais habilitados |
| `disponibilidade_profissional (dia_semana, hora_inicio, hora_fim)` | `jornada (intervalo_inicio, intervalo_fim)` | `jornadas` + `intervalos_jornada` (0..N) | Múltiplas pausas |
| — | `bloqueio` | `bloqueios (tenant_id, membro_id, periodo tstzrange, motivo)` | — |
| `agendamentos (profissional_id, valor decimal, 4 status)` | `agendamento (membro_id, valor_centavos)` | `agendamentos` com `periodo tstzrange`, snapshots, 6 estados + `EXPIRADO`, `reserva_expira_em`, `canal_origem`, `versao` + `historico_agendamento` | Constraint de exclusão (ADR-005), auditoria de transições |
| `avaliacoes` | `avaliacao (resposta)` | `avaliacoes` (F2) | RN12 |
| `favoritos (cliente_id, profissional_id)` | — | `favoritos (cliente_id, prestador_id)` (F2) | RF11 fala em prestador (Q-FAVORITO) |
| `dispositivos_push (app tipo_app, device_token)` | — | `dispositivos_push (usuario_id, app, token, plataforma, ultimo_uso_em)` | Mantido |
| — | `produto`, `movimento_estoque` | `produtos`, `movimentos_estoque`, `reservas_estoque` | Reserva durante pagamento (RN10) |
| — | `pedido`, `item_pedido` | `pedidos`, `itens_pedido`, `historico_pedido` | Snapshots de preço, custo e comissão |
| — | `pagamento`, `repasse` | `pagamentos`, `tentativas_pagamento`, `estornos`, `repasses`, `eventos_webhook`, `disputas`, `regras_comissao_plataforma` | Idempotência, conciliação |
| — | `lancamento`, `comissao_profissional` | `lancamentos`, `categorias_financeiras`, `despesas`, `comissoes_profissional` | RN13 |
| — | — | `registros_auditoria`, `registros_idempotencia`, `registros_consentimento`, `verificacoes_telefone`, `convites_equipe`, `notificacoes` | Requisitos transversais (RNF04, RNF05, RF02, RF04, RF48) |

## Tipos

| MBD | Alvo | Motivo |
|---|---|---|
| `decimal(10,2)` para dinheiro | `BIGINT` em centavos | RNF10 |
| `decimal(10,8)` lat/lng | `geography(Point,4326)` | Índice GIST, `ST_DWithin` |
| `int` em ids de categoria/disponibilidade | `uuid` | Padrão único; não vaza volume |
| `timestamptz` | `timestamptz` (mantido) | RNF10 |
| `time` na jornada | `time` (mantido) + `prestadores.fuso_horario` | Jornada é hora local |

## Plano de migrações

| Versão | Conteúdo | Fase | Estado |
|---|---|---|---|
| V1 | `usuarios` | 2 | **Escrita** |
| V2 | `registros_auditoria`, `categorias`, `prestadores`, `membros_equipe`, `membro_papeis`, `membro_permissoes`, `convites_equipe` | 3 | **Escrita** (`V2__tenants_team_and_audit.sql`) |
| V3 | `registros_consentimento`, `verificacoes_telefone`, `clientes` (movido da V2: só é usado pela agenda e pelo balcão) | 4–5 | Planejada |
| V4 | Extensão PostGIS, `enderecos` com geografia (movido da V2), `servicos`, `servico_profissional` | 4 | Planejada |
| V5 | `btree_gist`, `jornadas`, `intervalos_jornada`, `bloqueios` | 5 | Planejada |
| V6 | `agendamentos` + exclusão, `historico_agendamento`, `politicas_agendamento` | 5 | Planejada |
| V7 | Tabelas do registro de eventos do Spring Modulith | 5 | Planejada |
| V8+ | Estoque, pagamento no local, financeiro, notificações. **Pedidos e pagamentos online adiados** (ADR-009) | 6–9 | Planejada |

A numeração definitiva segue a ordem real de criação. Migração aplicada em ambiente compartilhado **nunca** é editada.
