#!/usr/bin/env bash
# Executado só na primeira inicialização do volume (docker-entrypoint-initdb.d).
# Cria dois bancos isolados, cada um com dono próprio: `nepher` (aplicação) e `keycloak` (IdP).
set -euo pipefail

: "${NEPHER_DB_USER:?}" "${NEPHER_DB_PASSWORD:?}" "${KEYCLOAK_DB_USER:?}" "${KEYCLOAK_DB_PASSWORD:?}"

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
  -v nepher_user="$NEPHER_DB_USER" -v nepher_password="$NEPHER_DB_PASSWORD" \
  -v keycloak_user="$KEYCLOAK_DB_USER" -v keycloak_password="$KEYCLOAK_DB_PASSWORD" <<'SQL'
CREATE ROLE :"nepher_user" LOGIN PASSWORD :'nepher_password';
CREATE DATABASE nepher OWNER :"nepher_user";
REVOKE ALL ON DATABASE nepher FROM PUBLIC;

CREATE ROLE :"keycloak_user" LOGIN PASSWORD :'keycloak_password';
CREATE DATABASE keycloak OWNER :"keycloak_user";
REVOKE ALL ON DATABASE keycloak FROM PUBLIC;
SQL

# A extensão PostGIS será criada pela migração Flyway da Fase 4. Como CREATE EXTENSION postgis
# exige privilégio elevado, ela é pré-instalada aqui no banco da aplicação apenas em dev.
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname nepher <<'SQL'
CREATE EXTENSION IF NOT EXISTS postgis;
CREATE EXTENSION IF NOT EXISTS btree_gist;
SQL
