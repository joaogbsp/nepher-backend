# Backlog técnico

Ordem de execução. Cada item referencia requisitos da matriz. Itens Média/Baixa não entram sem autorização (DR §8).

## Fase 1/2 — fechar a fundação

1. Rodar `./mvnw clean verify` e corrigir o que a resolução de dependências/compilação apontar (nada foi compilado ainda).
2. Teste de contrato OIDC: Keycloak em Testcontainers importando o realm, token real → `GET /api/v1/me` (RNF01, RF01).
3. MFA obrigatório para `ADMIN_PLATAFORMA` no realm + exigência de `acr` nas rotas admin (RF52).
4. Spring Data Redis + rate limit nas rotas sensíveis; comportamento definido quando o Redis estiver fora (RNF06, API4).
5. Integração de erros (Sentry) por configuração (RNF11).

## Fase 3 — tenants e equipes (I1)

6. V2: `categorias`, `prestadores`, `enderecos`, `membros_equipe`, `membro_papeis`, `convites_equipe`, `clientes`.
7. `tenant`: cadastro de prestador (autônomo e estabelecimento), status de aprovação (RF03, RF08).
8. `team`: convites com token hash, aceite, papéis, desativação com revogação imediata (RF04).
9. `TenantAuthorizationService` + enum de permissões conforme `permissions-matrix.md`.
10. `audit`: `registros_auditoria` append-only (RNF05).
11. `administration`: aprovar/suspender/bloquear com justificativa (RF52, parte I1).
12. Testes de isolamento (Fluxo 11) e de convite (expirado, reutilizado, papel adulterado).

## Fase 4 — catálogo e marketplace (I1)

13. Extensão PostGIS e geografia em `enderecos`; busca por raio (RF09).
14. `catalog`: serviços, habilitação de profissionais, comissão configurada (RF07).
15. `storage`: abstração S3, validação de tipo real e tamanho, URLs assinadas.
16. `marketplace`: listagem pública paginada, perfil público, serviços (RF08, RF09).

## Fase 5 — agenda (I1, núcleo transacional)

17. V5/V6: jornadas, intervalos, bloqueios, agendamentos com exclusão GIST, histórico, políticas (ADR-005).
18. Motor de disponibilidade com todos os fatores do PM §22 (RF13–RF16).
19. Reserva, "qualquer profissional", idempotência, expiração (job + preguiçosa) (RF15, RN01–RN03).
20. Máquina de estados e operações de domínio; cancelamento e remarcação (RF17, RF18, RN04, RN05).
21. Encaixe da recepção e cliente sem conta (RF19); agenda do dia/semana (RF20).
22. No-show registrado, política desligada até aprovação (RN06).
23. Registro de eventos do Spring Modulith (V7) e `notifications` com push/e-mail (RF48, RF49).
24. Bateria de testes de concorrência do PM §23.

## Incremento comercial (I2) — Fases 6 a 9

25. Produtos, estoque, reservas de estoque, custo médio (RF31–RF34, RN10, RN11).
26. Pedidos e vendas de balcão com origem definida pelo servidor (RF32, RF33).
27. Pagamentos: **bloqueado pela escolha do gateway** (RF24–RF28, RN07, RN08).
28. Financeiro: lançamentos, despesas, comissões, indicadores (RF37–RF42, RN09, RN13).
29. Dashboards do prestador e da plataforma (RF45, RF46, RF52).

## Fase 10 — estabilização

30. Testes de carga com volume documentado (RNF06), revisão de segurança, restauração de backup testada.
