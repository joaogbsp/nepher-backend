# NEPHER — backend

NEPHER: marketplace que conecta clientes a estabelecimentos e profissionais de beleza e estética, com agenda por profissional, reservas online e notificações. Projeto incubado na Incubadora UEMA (Metodologia Marandu).

Este repositório contém a API REST (Java 21, Spring Boot 4.1, Spring Modulith, PostgreSQL + PostGIS, Keycloak, Redis).

## Começando

```bash
cp .env.example .env        # troque as senhas
docker compose up -d        # Postgres, Keycloak, Redis, Mailpit
./mvnw spring-boot:run      # http://localhost:8080/swagger-ui.html
./mvnw clean verify         # build + testes (Docker necessário para os testes de integração)
```

Guia completo: [`docs/deployment/local-development.md`](docs/deployment/local-development.md).

## Estado

Fases 0 a 3 concluídas (diagnóstico, fundação, identidade, prestadores, equipe, permissões e convites). Build verde com 72 testes, incluindo 23 de integração com PostgreSQL real. Detalhes em [`docs/implementation-log.md`](docs/implementation-log.md).

## Documentação

| Tema | Onde |
|---|---|
| Requisitos e rastreabilidade | [`docs/requirements/`](docs/requirements/) |
| Questões em aberto | [`docs/requirements/open-questions.md`](docs/requirements/open-questions.md) |
| Arquitetura e módulos | [`docs/architecture/`](docs/architecture/) |
| Banco de dados | [`docs/database/`](docs/database/) |
| Segurança, Keycloak, permissões | [`docs/security/`](docs/security/) |
| API | [`docs/api/`](docs/api/) |
| Decisões (ADRs) | [`docs/decisions/`](docs/decisions/) |
| Testes | [`docs/testing/`](docs/testing/) |
| Ambientes e operação | [`docs/deployment/`](docs/deployment/) |
| Instruções para o Claude Code | [`CLAUDE.md`](CLAUDE.md) |
