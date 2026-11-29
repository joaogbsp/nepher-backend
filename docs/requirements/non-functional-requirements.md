# Requisitos não funcionais — estratégia de atendimento

| RNF | Meta (DR) | Estratégia | Como verificar | Estado |
|---|---|---|---|---|
| RNF01 | Senhas seguras, JWT, HTTPS | Keycloak é o IdP. Backend = OAuth2 Resource Server com `NimbusJwtDecoder` via JWKS, validação de issuer, audience (`nepher-api`) e expiração. TLS terminado no balanceador em produção; `server.forward-headers-strategy=framework` | `JwtValidationTest` (assinatura adulterada, issuer, audience, expiração); teste de contrato OIDC com Keycloak real (Fase 2) | Código escrito, não executado |
| RNF02 | Cartão fora do servidor | Tokenização no frontend com SDK do gateway; backend recebe só o token | Revisão de código + teste de contrato | Pendente (I2) |
| RNF03 | Isolamento por tenant | ADR-003 | Fluxo 11 + testes por endpoint | Pendente (Fase 3) |
| RNF04 | LGPD | Minimização, consentimentos versionados, solicitações de titular | Revisão jurídica | Pendente |
| RNF05 | Auditoria | `registros_auditoria` (append-only) + históricos de domínio | Testes de transição | Pendente |
| RNF06 | ≤ 1 s em busca e disponibilidade | Índices compostos com `tenant_id`, GIST em `tstzrange` e geografia, projeções sem N+1, cache seletivo em Redis (nunca fonte de verdade) | Teste de carga com volume documentado (Fase 10). Testes locais não comprovam SLA | Pendente |
| RNF07 | 99,5% e backups | Depende de Q-INFRA. RDS (ou equivalente) com backup diário e retenção de 30 dias | `docs/deployment/backup-and-restore.md` + restauração testada | Pendente |
| RNF08 | Stateless e multi-instância | Sem sessão HTTP; jobs com lock no PostgreSQL; nada de estado em memória local que afete regra de negócio | Duas instâncias em compose (Fase 10) | Parcial |
| RNF09 | Usabilidade | Frontend | — | Fora do escopo |
| RNF10 | UTC e centavos | `TIMESTAMPTZ` + `Instant`; `hibernate.jdbc.time_zone=UTC`; `ZoneId` em `prestadores.fuso_horario`; `BIGINT` em centavos; `BigDecimal` só em cálculo intermediário | Testes unitários de valores monetários e fusos | Parcial |
| RNF11 | Observabilidade | Logs estruturados ECS em produção, `X-Correlation-Id` em todas as respostas, Actuator (health, liveness, readiness, prometheus), Sentry via configuração | Verificação manual + teste do filtro | Parcial |
