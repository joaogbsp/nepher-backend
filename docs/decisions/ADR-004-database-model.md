# ADR-004 — Modelo de banco, tipos e PostGIS

- **Status:** aceito
- **Data:** 2026-11-27

## Decisão

- **PostgreSQL 16** como fonte de verdade; **Flyway** como única forma de mudar o schema; Hibernate com `ddl-auto=validate`.
- Nomes de tabelas e colunas em português, alinhados ao MBD e ao DR; código Java em inglês, ligado por `@Table`/`@Column`.
- Identificadores `uuid` (`gen_random_uuid()`, nativo no PG 13+).
- Dinheiro em `BIGINT` (centavos), cálculos intermediários em `BigDecimal`, nunca `float`/`double`.
- Instantes em `timestamptz` mapeados para `Instant`; `hibernate.jdbc.time_zone=UTC`. Horas de jornada em `time` + `ZoneId` do prestador.
- Lock otimista (`versao`) em agregados editáveis.
- Sem exclusão física de registros transacionais; usa-se estado ou anonimização.
- **PostGIS** para RF09 (raio em km): `geography(Point,4326)` + índice GIST + `ST_DWithin`. Alternativa avaliada: Haversine com bounding box em `numeric`, mais simples, porém sem índice espacial e com mais código próprio. A imagem `postgis/postgis:16-3.5` já é usada no Compose e nos testes para não trocar de imagem depois. A extensão só é criada na migração da Fase 4.
- Dados de desenvolvimento em migrações separadas (`db/dev-data`, carregadas só no perfil `dev`), nunca em `db/migration`.

## Consequências

- Testes de integração rodam em PostgreSQL real (Testcontainers), nunca em H2.
- A imagem PostGIS oficial é publicada principalmente para amd64. Em Mac com Apple Silicon roda por emulação; se isso virar problema, usar uma imagem multi-arquitetura equivalente.
