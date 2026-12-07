# Backlog técnico

Ordem de execução. Cada item referencia requisitos da matriz. Itens Média/Baixa não entram sem autorização (DR §8).

## Fase 1/2 — fechar a fundação

1. Rodar `./mvnw clean verify` e corrigir o que a resolução de dependências/compilação apontar (nada foi compilado ainda).
2. Teste de contrato OIDC: Keycloak em Testcontainers importando o realm, token real → `GET /api/v1/me` (RNF01, RF01).
3. MFA obrigatório para `ADMIN_PLATAFORMA` no realm + exigência de `acr` nas rotas admin (RF52).
4. Spring Data Redis + rate limit nas rotas sensíveis; comportamento definido quando o Redis estiver fora (RNF06, API4).
5. Integração de erros (Sentry) por configuração (RNF11).

## Fase 3 — tenants e equipes (I1) — **concluída e testada em 07/12/2026**

6. ✅ V2: `registros_auditoria`, `categorias`, `prestadores`, `membros_equipe`, `membro_papeis`, `membro_permissoes`, `convites_equipe`. `enderecos` → Fase 4; `clientes` → Fase 5.
7. ✅ `tenant`: cadastro de prestador (autônomo e estabelecimento), status de aprovação (RF03, RF08).
8. ✅ `team` (dentro de `tenant`): convites com token hash, aceite, papéis `ADMIN`/`PROFISSIONAL`, permissões granulares configuráveis pelo admin, desativação com revogação imediata (RF04, ADR-009).
9. ✅ `TenantAccess` (antes chamado `TenantAuthorizationService`): papel → dono da agenda → permissão granular, conforme `permissions-matrix.md` v3; testes de profissional tentando a agenda de outro (404) e operação sem permissão (403).
10. ✅ `audit`: `registros_auditoria` append-only (RNF05).
11. ✅ Moderação de prestadores e categorias pelo admin da plataforma (RF52, parte I1), em `tenant`.
12. ✅ `TenantTeamIT` (14 cenários) + testes unitários de domínio.
12a. Pendente: e-mail do convite (depende de `notifications`), limite de cadastros de prestador por usuário (anti-abuso), MFA nas rotas `/admin`.

## Fase 4 — catálogo e marketplace (I1)

13. Extensão PostGIS e geografia em `enderecos`; busca por raio (RF09).
14. `catalog`: serviços com valor padrão, habilitação de profissionais com **preço e duração próprios** (múltiplos de 15) editáveis pelo profissional (RF07, ADR-009).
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

Redefinido pelo ADR-009 (07/12/2026): sem gateway e sem vendas.

25. Produtos e estoque: entrada, ajuste, consumo interno, custo médio, estoque mínimo (RF31, RF34, RN11).
26. Estoque exclusivo do admin (profissional sem acesso).
27. Financeiro pessoal por profissional: lançamentos manuais de receita e despesa, categorias livres, privacidade por dono do livro (RF37, RF39, RF40, ADR-009 v3).
28. Dashboard financeiro pessoal (RF45, RF46) e indicadores da plataforma (RF52).
29. ~~Pedidos, vendas, pagamentos online, split, repasses~~ — adiados até nova decisão.

## Fase 10 — estabilização

30. Testes de carga com volume documentado (RNF06), revisão de segurança, restauração de backup testada.
