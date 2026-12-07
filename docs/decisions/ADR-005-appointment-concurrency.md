# ADR-005 — Concorrência de agendamentos

- **Status:** aceito (implementação na Fase 5). **Emendado pelo ADR-009 em 07/12/2026:** sem pagamento online, a reserva nasce `CONFIRMADO` e a trava temporária (itens 2, 3 e 7) só volta a valer quando houver gateway. A constraint de exclusão (item 1) e os testes de concorrência continuam obrigatórios
- **Data:** 2026-11-27

## Contexto

RN01: um profissional não pode ter dois agendamentos sobrepostos, e o horário fica travado por [10 min] durante o pagamento. Verificar antes de gravar (`SELECT` e depois `INSERT`) é vulnerável a corrida. Redis sozinho não garante integridade.

## Decisão

1. **Constraint de exclusão** no PostgreSQL (extensão `btree_gist`):

   ```sql
   ALTER TABLE agendamentos ADD CONSTRAINT ex_agendamentos_sem_sobreposicao
     EXCLUDE USING gist (membro_id WITH =, periodo WITH &&)
     WHERE (status IN ('PENDENTE', 'CONFIRMADO', 'EM_ATENDIMENTO'));
   ```

   `periodo` é `tstzrange` semiaberto `[inicio, fim)`, então agendamentos adjacentes não conflitam. A comparação usa `membro_id` (vínculo do profissional **no tenant**).

2. **Reserva temporária = agendamento `PENDENTE`** com `reserva_expira_em`. Ela ocupa a agenda pela mesma constraint. Não há predicado com `now()` (proibido em constraint/índice): a liberação é uma **transição explícita** `PENDENTE → EXPIRADO`.

3. A expiração acontece de duas formas:
   - job periódico com `SELECT ... FOR UPDATE SKIP LOCKED` (seguro com várias instâncias);
   - **expiração preguiçosa** dentro da transação de nova reserva: antes do `INSERT`, `UPDATE agendamentos SET status='EXPIRADO' WHERE membro_id=? AND status='PENDENTE' AND reserva_expira_em <= now() AND periodo && ?`. Assim, um job atrasado nunca bloqueia horário vencido.

4. A violação da constraint (`SQLState 23P01`) vira `409 APPOINTMENT_CONFLICT`. Nada de nova tentativa automática com outro horário.

5. **"Qualquer profissional"**: o servidor ordena os candidatos habilitados (estratégia em Q-QUALQUER-PROF) e tenta o `INSERT` em cada um, com `SAVEPOINT` por tentativa, dentro de uma transação. Para no primeiro sucesso.

6. **Idempotência**: `POST /appointments` exige `Idempotency-Key`; o resultado fica em `registros_idempotencia`.

7. **Pagamento após expiração**: o webhook confirmado tenta `PENDENTE|EXPIRADO → CONFIRMADO` com revalidação. Se o horário já foi ocupado (violação da constraint ao reativar), o agendamento fica `EXPIRADO`, o pagamento é marcado para estorno e um registro de conciliação é criado.

8. **Bloqueios** e **jornada** não entram na constraint (são de outra tabela). Eles são revalidados na transação de reserva com lock `FOR SHARE` nas linhas de bloqueio/jornada do membro. Criar um bloqueio sobre agendamento existente é recusado ou exige ação explícita (política definida na Fase 5).

9. **Redis** pode ser usado para cache de disponibilidade e rate limit. A perda de qualquer chave não permite dupla reserva.

## Estados

| De | Para | Operação |
|---|---|---|
| (novo) | PENDENTE | reservar com pagamento antecipado |
| (novo) | CONFIRMADO | reservar sem pagamento antecipado / encaixe da recepção |
| PENDENTE | CONFIRMADO | pagamento confirmado |
| PENDENTE | CANCELADO | cancelamento antes do pagamento |
| PENDENTE | EXPIRADO | expiração da reserva temporária |
| CONFIRMADO | EM_ATENDIMENTO | iniciar atendimento |
| CONFIRMADO | CANCELADO | cancelamento (cliente ou prestador) |
| CONFIRMADO | NAO_COMPARECEU | registrar falta (após o início) |
| EM_ATENDIMENTO | CONCLUIDO | concluir |

**Remarcação** não é estado: é uma operação que, numa transação, cria o novo período (sujeito à constraint) e registra `AppointmentRescheduled` no histórico, preservando o ID e a trilha. `EXPIRADO` é estado técnico além dos seis do RF17 (Q-ESTADOS).

## Questões abertas

- Conflito global de um profissional entre dois tenants (Q-MULTI-TENANT-AGENDA): possível com uma segunda constraint por `usuario_id` do profissional, sem expor dados entre tenants. Exige decisão de produto.
- Recursos compartilhados (Q-RECURSOS): tabela `agendamento_recursos` com constraint própria por `recurso_id`.

## Testes obrigatórios

Os listados no PM §23: requisições simultâneas, sobreposição parcial/total, adjacência, remarcação, bloqueio concorrente, expiração × confirmação, webhook atrasado, falha do Redis, idempotência. Todos com transações reais concorrentes em PostgreSQL via Testcontainers.
