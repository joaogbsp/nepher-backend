# Visão geral da arquitetura

Monólito modular em Java 21 + Spring Boot 4.1 (ADR-001, ADR-008), com fronteiras verificadas pelo Spring Modulith. Keycloak é o provedor de identidade (ADR-002). PostgreSQL 16 + PostGIS é a fonte de verdade. Redis é usado só como acelerador.

## C4 — Contexto

```mermaid
C4Context
    title NEPHER — contexto
    Person(cliente, "Cliente", "Busca, agenda, paga, avalia")
    Person(prestador, "Prestador", "Dono, profissional, recepcionista")
    Person(admin, "Admin da plataforma", "Aprova prestadores, comissões, repasses")
    System(nepher, "NEPHER", "Marketplace + SaaS de agenda e gestão")
    System_Ext(kc, "Keycloak", "Identidade, OIDC, MFA, login social")
    System_Ext(gw, "Gateway de pagamento", "Pix, cartão, split (a definir)")
    System_Ext(fcm, "Firebase Cloud Messaging", "Push")
    System_Ext(wa, "Provedor WhatsApp", "A definir")
    System_Ext(mail, "SMTP / e-mail transacional", "")
    System_Ext(s3, "Armazenamento S3/R2", "Imagens")
    Rel(cliente, nepher, "Usa")
    Rel(prestador, nepher, "Usa")
    Rel(admin, nepher, "Usa")
    Rel(nepher, kc, "Valida tokens (JWKS)")
    Rel(nepher, gw, "Pagamentos e webhooks")
    Rel(nepher, fcm, "Push")
    Rel(nepher, wa, "Mensagens")
    Rel(nepher, mail, "E-mail")
    Rel(nepher, s3, "Objetos")
```

## C4 — Contêineres

```mermaid
C4Container
    title NEPHER — contêineres
    Container(appc, "App do cliente", "React Native + Expo", "Public client + PKCE")
    Container(appp, "App do prestador", "React Native + Expo", "Public client + PKCE")
    Container(webp, "Painel do prestador", "Next.js (BFF)", "Confidential client")
    Container(weba, "Painel admin", "Next.js (BFF)", "Confidential client + MFA")
    Container(api, "nepher-backend", "Java 21, Spring Boot 4.1, Spring Modulith", "API REST /api/v1")
    ContainerDb(pg, "PostgreSQL 16 + PostGIS", "Banco nepher", "Fonte de verdade")
    ContainerDb(redis, "Redis", "Cache e rate limit", "Nunca fonte de verdade")
    Container_Ext(kc, "Keycloak 26.8", "IdP", "Realm nepher, banco próprio")
    Rel(appc, kc, "Authorization Code + PKCE")
    Rel(appp, kc, "Authorization Code + PKCE")
    Rel(webp, kc, "Authorization Code (BFF)")
    Rel(weba, kc, "Authorization Code (BFF) + MFA")
    Rel(appc, api, "Bearer JWT")
    Rel(appp, api, "Bearer JWT")
    Rel(webp, api, "Bearer JWT (server-side)")
    Rel(weba, api, "Bearer JWT (server-side)")
    Rel(api, kc, "JWKS")
    Rel(api, pg, "JDBC / Hikari")
    Rel(api, redis, "Lettuce")
```

## Princípios aplicados

- **Uma API, quatro frontends.** O backend não renderiza telas nem guarda sessão HTTP (RNF08).
- **O PostgreSQL decide a integridade.** Conflitos de agenda, unicidade e isolamento são garantidos por constraint, não só por verificação em memória (ADR-005).
- **Módulos por domínio** com API pública no pacote raiz e implementação em `internal` (ADR-001).
- **Eventos dentro do processo** com registro persistente de publicação do Spring Modulith para efeitos colaterais (notificações, auditoria, finanças). Kafka e RabbitMQ não entram no MVP (ADR-007).
- **Segurança por padrão:** toda rota fora da lista pública exige autenticação; o que não está mapeado é `denyAll`.

## Estado atual

Apenas a fundação existe: `shared`, `configuration`, `security` e `identity` (perfil autenticado, provisionamento). Os demais módulos estão documentados em [`modules.md`](modules.md) e serão criados nas fases seguintes.
