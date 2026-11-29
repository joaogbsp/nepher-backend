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
| 2 | Cadastro de prestador → aprovação → perfil publicado | 3 | Pendente |
| 3 | Equipe: convite → aceite → papel → acesso | 3 | Pendente |
| 4 | Catálogo: serviço → profissional → jornada → publicação | 4–5 | Pendente |
| 5 | Reserva pelo cliente | 5 | Pendente |
| 6 | Reserva de balcão (com e sem conta) | 5 | Pendente |
| 7 | Pagamento com webhook | 7 | Bloqueado (Q-GATEWAY) |
| 8 | Venda de produto | 6 | Pendente |
| 9 | Cancelamento com estorno | 5/7 | Pendente |
| 10 | Atendimento até conclusão | 5 | Pendente |
| 11 | Isolamento entre tenants | 3+ | Pendente |
| 12 | Concorrência no mesmo horário | 5 | Pendente |
| 13 | Falha externa e recuperação | 7 | Pendente |
| 14 | Dashboard coerente com a origem | 8 | Pendente |
