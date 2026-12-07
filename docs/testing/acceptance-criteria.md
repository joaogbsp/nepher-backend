# Critérios de aceitação

## Definição de pronto de um módulo (PM §53)

- [ ] Código implementado e compilando
- [ ] Migrações Flyway válidas em PostgreSQL real
- [ ] Endpoints documentados no OpenAPI
- [ ] Regras de negócio com testes unitários
- [ ] Autorização implementada (rota + contexto + propriedade)
- [ ] Isolamento por tenant testado
- [ ] `./mvnw clean verify` verde
- [ ] Sem falha crítica conhecida
- [ ] Documentação e matriz de rastreabilidade atualizadas
- [ ] Dependências externas identificadas (e marcadas como não homologadas, se for o caso)

## Fluxos completos (PM §46)

| # | Fluxo | Fase | Estado |
|---|---|---|---|
| 1 | Identidade do cliente: Keycloak → OIDC → token → provisionamento → perfil | 2 | Lado do backend escrito (`IdentityProvisioningIT`); contrato com Keycloak real pendente |
| 2 | Cadastro de prestador → aprovação → perfil publicado | 3 | Escrito (`TenantTeamIT#platformModerationCycle`); perfil público na Fase 4 |
| 3 | Equipe: convite → aceite → papel → acesso | 3 | Escrito (`TenantTeamIT`) |
| 4 | Catálogo: serviço → profissional → jornada → publicação | 4–5 | Pendente |
| 5 | Reserva pelo cliente | 5 | Pendente |
| 6 | Reserva de balcão (com e sem conta) | 5 | Pendente |
| 7 | Pagamento com webhook | — | Adiado (ADR-009) |
| 8 | Venda de produto → substituído por: entrada de estoque → consumo → custo no dashboard | 6 | Pendente |
| 9 | Cancelamento (sem estorno, ADR-009) | 5 | Pendente |
| 10 | Atendimento até conclusão | 5 | Pendente |
| 11 | Isolamento entre tenants | 3+ | Escrito para tenant/equipe; repetir em cada módulo novo |
| 12 | Concorrência no mesmo horário | 5 | Pendente |
| 13 | Falha externa e recuperação (notificações) | 5/9 | Pendente |
| 14 | Dashboard coerente com a origem | 8 | Pendente |

## Permissões de agenda (permissions-matrix v2)

- [ ] Profissional acessa a agenda de outro profissional → 404 e registro de auditoria
- [ ] Profissional sem `AGENDA_CANCELAR` tenta cancelar agendamento próprio → 403
- [ ] Admin remove uma permissão → a próxima requisição do profissional já é negada
- [ ] Profissional desligado da equipe perde acesso imediatamente, com token ainda válido
- [ ] Profissional altera duração do próprio serviço para valor não múltiplo de 15 → 400
- [ ] Profissional tenta alterar preço do serviço de outro profissional → 404
- [ ] Profissional tenta cadastrar ou excluir serviço → 403
- [ ] Profissional tenta acessar estoque → 403
- [ ] Profissional lê lançamentos financeiros de outro profissional → 404
- [ ] Profissional novo entra com as permissões padrão (todas, exceto `JORNADA_GERENCIAR`)
- [ ] Reserva do cliente aparece como `CONFIRMADO` na agenda do profissional
