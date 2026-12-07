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
| `servicos` e `servico_profissional` | checks | `preco_centavos >= 0`, `duracao_min > 0 AND duracao_min % 15 = 0` | PM §20; duração múltipla de 15 (ADR-009) |
| `membro_permissoes` | PK + check | (**implementado na V2**, sem `tenant_id`: o membro já é escopado por tenant) `PRIMARY KEY (membro_id, permissao)`; `permissao IN ('AGENDA_EDITAR','AGENDA_CANCELAR','AGENDA_REMARCAR','AGENDA_BLOQUEAR','CLIENTES_VISUALIZAR','SERVICOS_AJUSTAR','FINANCEIRO_PROPRIO','JORNADA_GERENCIAR','FINANCEIRO_EQUIPE_VISUALIZAR')` | Permissões granulares (permissions-matrix v3) |
| `lancamentos_financeiros` | FK composta + check | `membro_id` nulo = livro do estabelecimento (RN-NEPHER-02); `(tenant_id, membro_id) → membros_equipe`; `tipo IN ('RECEITA','DESPESA')`; `valor_centavos > 0` | Livro financeiro pessoal; consulta sempre por `(tenant_id, membro_id)` |
| `agendamentos` | `ex_agendamentos_sem_sobreposicao` | `EXCLUDE USING gist (membro_id WITH =, periodo WITH &&) WHERE (status IN ('PENDENTE','CONFIRMADO','EM_ATENDIMENTO'))` | RN01. Intervalo semiaberto `[inicio, fim)`, então horários adjacentes são válidos. O predicado não usa `now()`: a reserva expirada continua ocupando até virar `EXPIRADO` (ADR-005) |
| `agendamentos` | `ck_agendamentos_periodo` | `NOT isempty(periodo) AND lower_inc(periodo) AND NOT upper_inc(periodo)` | Garante a semântica semiaberta |
| `agendamentos` | `ck_agendamentos_reserva` | `status <> 'PENDENTE' OR reserva_expira_em IS NOT NULL` | Pendente sempre expira |
| `bloqueios` | índice GIST | `(membro_id, periodo)` | Disponibilidade e detecção de impacto |
| `enderecos` | `ck_enderecos_dono` | `num_nonnulls(prestador_id, cliente_id) = 1` | Exatamente um dono |
| `enderecos` | índice GIST | `localizacao` | `ST_DWithin` em RF09 |
| `convites_equipe` | `uq_convites_token_hash` | `UNIQUE (token_hash)` | Token guardado apenas como hash SHA-256 |
| `registros_idempotencia` | `uq_idempotencia` | `UNIQUE (usuario_id, chave, operacao)` | Repetição de requisição crítica |

## Implementados (V2)

| Tabela | Constraint | Definição | Justificativa |
|---|---|---|---|
| `registros_auditoria` | triggers | `BEFORE UPDATE OR DELETE` (linha) e `BEFORE TRUNCATE` (instrução) lançam exceção | Append-only (RNF05) |
| `categorias` | `uq_categorias_slug`, `ck_categorias_slug` | slug único em kebab-case | URL pública estável |
| `prestadores` | `ck_prestadores_documento` | `^([0-9]{11}|[0-9A-Z]{12}[0-9]{2})$` | CPF ou CNPJ, inclusive alfanumérico; dígitos verificados na aplicação |
| `prestadores` | `ck_prestadores_documento_tipo` | `tipo = 'AUTONOMO' OR length(cpf_cnpj) = 14` | Estabelecimento exige CNPJ |
| `prestadores` | `ck_prestadores_status`, `ck_prestadores_tipo`, `ck_prestadores_telefone` | listas fechadas e E.164 | Integridade |
| `membros_equipe` | `uq_membros_tenant_usuario` | `UNIQUE (tenant_id, usuario_id)` | Um vínculo por pessoa e tenant; barra aceites duplicados |
| `membros_equipe` | `uq_membros_tenant_id` | `UNIQUE (tenant_id, id)` | Alvo das FKs compostas das fases 4+ |
| `membros_equipe` | `ck_membros_desativacao` | `(status = 'ATIVO') = (desativado_em IS NULL)` | Desligamento sempre datado |
| `membro_papeis` | PK + check | `(membro_id, papel)`, `papel IN ('ADMIN','PROFISSIONAL')` | — |
| `convites_equipe` | `uq_convites_token_hash`, `ck_convites_token_hash` | SHA-256 hex único | Token bruto nunca gravado |
| `convites_equipe` | `ck_convites_aceite`, `ck_convites_revogacao` | aceito/revogado sempre com autor e data | Rastreabilidade |
