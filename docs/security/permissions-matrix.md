# Matriz de permissões

**Proposta inicial** (PM §14), sujeita a aprovação de produto. Política: **deny by default**. Uma pessoa acumula as permissões de todos os vínculos válidos que tiver (ex.: dona de um salão e cliente de outro).

## Perfis

| Perfil | Origem | Escopo |
|---|---|---|
| CLIENTE | Existência de registro em `clientes` ligado ao usuário | Dados próprios em qualquer tenant |
| DONO_PRESTADOR | `membro_papeis.papel = DONO` | Tenant do vínculo |
| PROFISSIONAL | `membro_papeis.papel = PROFISSIONAL` | Tenant do vínculo; agenda própria |
| RECEPCIONISTA | `membro_papeis.papel = RECEPCIONISTA` | Tenant do vínculo |
| ADMIN_PLATAFORMA | Role global do Keycloak | Plataforma; acesso a dados de tenant só com auditoria |

Um membro pode ter **vários papéis** no mesmo tenant (`membro_papeis` é N:1 com o membro), o que cobre o autônomo que é DONO e PROFISSIONAL.

## Matriz

Legenda: ✅ permitido · ❌ negado · ⚠️ condicional · ❓ **pendente de decisão**

| Operação | Permissão (código) | Cliente | Dono | Profissional | Recepcionista | Admin |
|---|---|---|---|---|---|---|
| Buscar prestadores | público | ✅ | ✅ | ✅ | ✅ | ✅ |
| Criar reserva própria | `APPOINTMENT_BOOK_SELF` | ✅ | ⚠️ como cliente | ⚠️ como cliente | ⚠️ como cliente | ❌ padrão |
| Agendar para terceiros | `APPOINTMENT_BOOK_FOR_CUSTOMER` | ❌ | ✅ | ❓ | ✅ | ❌ padrão |
| Consultar agenda própria | `SCHEDULE_VIEW_OWN` | ✅ (seus agendamentos) | ✅ | ✅ | ✅ | ⚠️ auditado |
| Consultar agenda de toda a equipe | `SCHEDULE_VIEW_ALL` | ❌ | ✅ | ❌ | ✅ | ⚠️ auditado |
| Confirmar/iniciar/concluir atendimento | `APPOINTMENT_OPERATE` | ❌ | ✅ | ✅ (os próprios) | ✅ | ❌ |
| Gerenciar equipe e convites | `TEAM_MANAGE` | ❌ | ✅ | ❌ | ❌ | ⚠️ supervisão |
| Gerenciar serviços e preços | `CATALOG_MANAGE` | ❌ | ✅ | ❓ | ❌ | ⚠️ supervisão |
| Configurar jornadas e bloqueios | `WORKING_HOURS_MANAGE` | ❌ | ✅ | ❓ (própria) | ❓ | ❌ |
| Ver comissão própria | `COMMISSION_VIEW_OWN` | ❌ | ✅ | ✅ | ❌ padrão | ⚠️ |
| Ver financeiro completo | `FINANCE_VIEW` | ❌ | ✅ | ❌ | ❌ | ⚠️ auditado |
| Lançar despesas | `FINANCE_MANAGE` | ❌ | ✅ | ❌ | ❌ | ❌ |
| Registrar venda no balcão | `COUNTER_SALE_REGISTER` | ❌ | ✅ | ❓ | ✅ | ❌ padrão |
| Gerenciar produtos e estoque | `INVENTORY_MANAGE` | ❌ | ✅ | ❌ | ❓ | ❌ |
| Alterar configurações e políticas do prestador | `TENANT_SETTINGS_MANAGE` | ❌ | ✅ | ❌ | ❌ | ⚠️ supervisão |
| Avaliar atendimento próprio | `REVIEW_CREATE` | ✅ | ⚠️ como cliente | ⚠️ como cliente | ⚠️ como cliente | ❌ |
| Aprovar/suspender/bloquear prestadores | `PLATFORM_PROVIDER_MODERATE` | ❌ | ❌ | ❌ | ❌ | ✅ + MFA + justificativa |
| Configurar comissão da plataforma | `PLATFORM_COMMISSION_MANAGE` | ❌ | ❌ | ❌ | ❌ | ✅ + MFA + justificativa |

## Decisões pendentes (❓)

| Item | Pergunta |
|---|---|
| Profissional agenda para terceiros | O profissional pode encaixar clientes na própria agenda? |
| Profissional gerencia serviços | O profissional pode editar preço/duração dos serviços que executa? |
| Profissional/recepcionista edita jornada | Quem pode alterar a jornada de um profissional além do dono? |
| Profissional registra venda no balcão | Profissional vende produto ao final do atendimento? |
| Recepcionista gerencia estoque | Recepcionista pode lançar entrada de mercadoria? |

Implementação: o mapeamento papel → permissões fica em código (enum versionado), e os papéis de cada membro ficam no banco. Mudar a matriz é mudança de código com teste.
