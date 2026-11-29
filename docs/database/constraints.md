# Constraints e índices

## Implementados (V1)

| Tabela | Nome | Tipo | Definição | Justificativa |
|---|---|---|---|---|
| `usuarios` | `pk_usuarios` | PK | `id` | — |
| `usuarios` | `uq_usuarios_identity` | UNIQUE | `(identity_issuer, identity_subject)` | Uma linha por identidade; base do `ON CONFLICT` no provisionamento concorrente |
| `usuarios` | `ck_usuarios_telefone_e164` | CHECK | `telefone ~ '^\+[1-9][0-9]{7,14}$'` | Formato único para envio de OTP |
| `usuarios` | `ck_usuarios_desativacao` | CHECK | `ativo OR desativado_em IS NOT NULL` | Desativação sempre datada |
| `usuarios` | `ix_usuarios_email_lower` | Índice | `lower(email)` | Busca administrativa por e-mail; **não** é unique, porque e-mail não é chave de identidade |

## Planejados (núcleo do I1)

| Tabela | Constraint | Definição | Justificativa |
|---|---|---|---|
| Pais com tenant | `uq_<tabela>_tenant_id` | `UNIQUE (tenant_id, id)` | Alvo de FKs compostas (ADR-003) |
| `servico_profissional` | FKs compostas | `(tenant_id, servico_id) → servicos(tenant_id, id)`; `(tenant_id, membro_id) → membros_equipe(tenant_id, id)` | Impede vínculo entre tenants |
| `membros_equipe` | `uq_membros_tenant_usuario` | `UNIQUE (tenant_id, usuario_id)` | Um vínculo por pessoa e tenant |
| `servicos` | checks | `preco_centavos >= 0`, `duracao_min > 0` | PM §20 |
| `agendamentos` | `ex_agendamentos_sem_sobreposicao` | `EXCLUDE USING gist (membro_id WITH =, periodo WITH &&) WHERE (status IN ('PENDENTE','CONFIRMADO','EM_ATENDIMENTO'))` | RN01. Intervalo semiaberto `[inicio, fim)`, então horários adjacentes são válidos. O predicado não usa `now()`: a reserva expirada continua ocupando até virar `EXPIRADO` (ADR-005) |
| `agendamentos` | `ck_agendamentos_periodo` | `NOT isempty(periodo) AND lower_inc(periodo) AND NOT upper_inc(periodo)` | Garante a semântica semiaberta |
| `agendamentos` | `ck_agendamentos_reserva` | `status <> 'PENDENTE' OR reserva_expira_em IS NOT NULL` | Pendente sempre expira |
| `bloqueios` | índice GIST | `(membro_id, periodo)` | Disponibilidade e detecção de impacto |
| `enderecos` | `ck_enderecos_dono` | `num_nonnulls(prestador_id, cliente_id) = 1` | Exatamente um dono |
| `enderecos` | índice GIST | `localizacao` | `ST_DWithin` em RF09 |
| `convites_equipe` | `uq_convites_token_hash` | `UNIQUE (token_hash)` | Token guardado apenas como hash SHA-256 |
| `registros_idempotencia` | `uq_idempotencia` | `UNIQUE (usuario_id, chave, operacao)` | Repetição de requisição crítica |
