# Matriz de permissões

**Versão 3 — 07/12/2026.** Transcreve a regra de negócio "Permissões e Funcionalidades do Profissional" definida pelo responsável do produto (ADR-009). Substitui as versões anteriores.

Política: **deny by default**. Toda operação é validada **no backend**, não só na interface: papel no tenant → dono do recurso (agenda, serviço, registro financeiro) → permissão granular. A estrutura é genérica: serve a barbearias, salões e estéticas.

## Perfis

| Perfil | Origem | Escopo |
|---|---|---|
| **Administrador do estabelecimento** (`ADMIN`) | `membro_papeis.papel = ADMIN` | Todo o tenant |
| **Profissional** (`PROFISSIONAL`) | `membro_papeis.papel = PROFISSIONAL` | Só os **próprios** recursos: agenda, ajustes de serviço, registros financeiros |
| Cliente | Registro em `clientes` ligado ao usuário | Dados e agendamentos próprios |
| Admin da plataforma (`ADMIN_PLATAFORMA`) | Role global do Keycloak | Equipe NEPHER; não opera estabelecimentos |

O autônomo é um tenant com um único membro com papéis `ADMIN` e `PROFISSIONAL`. Recepcionista fora do núcleo (só se volta a existir por nova decisão).

## 1. Administrador do estabelecimento

- Ver, criar, editar, cancelar e remarcar agendamentos de **qualquer** profissional.
- Gerenciar jornada e disponibilidade de todos os profissionais.
- Bloquear e desbloquear horários em qualquer agenda.
- **Cadastrar, editar e excluir serviços**; configuração geral do catálogo.
- Configurar as permissões individuais de cada profissional.
- Funcionalidades administrativas: equipe, convites, configurações, **estoque**, balcão.
- Financeiro do estabelecimento (exclusivo).
- Ver receitas e despesas dos profissionais **somente** com a permissão administrativa `FINANCEIRO_EQUIPE_VISUALIZAR`; cada acesso é auditado (RN-NEPHER-01).

## 2. Profissional

Sempre (não configurável):

- ver a **própria** agenda;
- **criar** agendamentos na própria agenda;
- reservas de clientes aparecem na sua agenda já **confirmadas** (sem aceite manual).

Nunca:

- ver ou alterar agenda, serviços ou finanças de outro profissional (tentativa → 404 + auditoria);
- **cadastrar ou excluir serviços**;
- alterar a própria jornada fixa, salvo se o administrador liberar `JORNADA_GERENCIAR`;
- estoque (consultar, registrar consumo, movimentar ou dar baixa);
- configurações administrativas, equipe e permissões.

## 3. Permissões granulares

Configuradas pelo administrador, por profissional (`membro_permissoes`). Valem só sobre os recursos do próprio profissional.

| Código | Permite | Padrão ao entrar na equipe |
|---|---|---|
| `AGENDA_EDITAR` | Editar agendamentos próprios | ✅ ligado |
| `AGENDA_CANCELAR` | Cancelar agendamentos próprios | ✅ ligado |
| `AGENDA_REMARCAR` | Remarcar agendamentos próprios | ✅ ligado |
| `AGENDA_BLOQUEAR` | Bloquear e desbloquear horários na própria agenda | ✅ ligado |
| `CLIENTES_VISUALIZAR` | Ver contato e histórico dos clientes dos próprios atendimentos (sem ela: só o primeiro nome) | ✅ ligado |
| `SERVICOS_AJUSTAR` | Ajustar preço e duração (múltiplo de 15 min) dos serviços que executa | ✅ ligado |
| `FINANCEIRO_PROPRIO` | Usar o próprio dashboard financeiro | ✅ ligado |
| `JORNADA_GERENCIAR` | Alterar a própria jornada fixa | ❌ **desligado** |

### Permissão administrativa

| Código | Para | Permite | Padrão |
|---|---|---|---|
| `FINANCEIRO_EQUIPE_VISUALIZAR` | Membros `ADMIN` | Ler (nunca alterar) os livros financeiros dos profissionais, com auditoria por acesso | ❌ desligada; qualquer admin pode concedê-la, e a concessão é auditada |

"Todas as permissões relacionadas ao gerenciamento da própria agenda habilitadas por padrão", exceto a jornada (regras 2 e 7).

## 4. Algoritmo de validação

```text
autorizar(usuário, tenant, operação, recurso):
  vínculo = membro ativo do usuário no tenant            → sem vínculo: 404
  se ADMIN ∈ papéis(vínculo): permitir conforme atribuições do admin
  se PROFISSIONAL ∈ papéis(vínculo):
      se operação é exclusiva do admin: negar (403)
      se dono(recurso) ≠ vínculo: negar (404) + auditar
      se operação exige permissão P e P ∉ permissões(vínculo): negar (403)
      permitir
  negar (403)
```

Vínculo e permissões são lidos do banco a cada requisição: revogação vale na hora, sem esperar o token expirar.

## 5. Matriz resumida

✅ permitido · ❌ negado · 🔑 permissão granular · ⚠️ condicional · ❓ pendente

| Operação | Cliente | Profissional (próprio) | Profissional (de outro) | Admin do estabelecimento |
|---|---|---|---|---|
| Ver agenda | ✅ seus agendamentos | ✅ | ❌ | ✅ todas |
| Reservar (app/marketplace) | ✅ confirmação automática | ⚠️ como cliente | — | ⚠️ como cliente |
| Criar agendamento | — | ✅ | ❌ | ✅ |
| Editar agendamento | — | 🔑 `AGENDA_EDITAR` | ❌ | ✅ |
| Cancelar | ✅ os seus, dentro do prazo | 🔑 `AGENDA_CANCELAR` | ❌ | ✅ |
| Remarcar | ✅ os seus, dentro do prazo | 🔑 `AGENDA_REMARCAR` | ❌ | ✅ |
| Bloquear/desbloquear horário | — | 🔑 `AGENDA_BLOQUEAR` | ❌ | ✅ |
| Ver dados de clientes | — | 🔑 `CLIENTES_VISUALIZAR` | ❌ | ✅ |
| Iniciar/concluir atendimento, marcar falta | — | ✅ livre (RN-NEPHER-04) | ❌ | ✅ |
| Alterar jornada fixa | — | 🔑 `JORNADA_GERENCIAR` (padrão desligado) | ❌ | ✅ |
| Cadastrar/excluir serviço | — | ❌ | ❌ | ✅ |
| Ajustar preço e duração do serviço | — | 🔑 `SERVICOS_AJUSTAR` | ❌ | ✅ |
| Financeiro pessoal (receitas, despesas) | — | 🔑 `FINANCEIRO_PROPRIO` | ❌ | 🔑 só leitura, com `FINANCEIRO_EQUIPE_VISUALIZAR` + auditoria (RN-NEPHER-01) |
| Financeiro do estabelecimento | — | ❌ | ❌ | ✅ exclusivo (RN-NEPHER-02) |
| Estoque | — | ❌ | ❌ | ✅ |
| Balcão | — | ❌ | ❌ | ✅ |
| Configurar permissões, equipe, estabelecimento | — | ❌ | ❌ | ✅ |
| Aprovar/suspender prestadores | — | ❌ | ❌ | ❌ (só admin da plataforma) |

## Pendências

Nenhuma pendência aberta nesta matriz em 07/12/2026.
