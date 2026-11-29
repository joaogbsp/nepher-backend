-- V1: identidade de negócio ligada ao Keycloak (ADR-002).
-- Substitui o antigo V001__criar_tabela_usuario.db, que nunca foi executado pelo Flyway
-- (extensão .db, fora de db/migration). Ver docs/database/model-evolution.md.
--
-- Diferenças em relação ao modelo inicial:
--   * sem senha_hash: credenciais ficam no Keycloak;
--   * cpf e data_nascimento não são coletados até haver finalidade definida (LGPD, minimização);
--   * e-mail não é chave de identidade nem único: o vínculo é (identity_issuer, identity_subject).

CREATE TABLE usuarios (
    id                      UUID         NOT NULL DEFAULT gen_random_uuid(),
    identity_issuer         VARCHAR(255) NOT NULL,
    identity_subject        VARCHAR(255) NOT NULL,
    nome                    VARCHAR(150) NOT NULL,
    email                   VARCHAR(254),
    email_verificado        BOOLEAN      NOT NULL DEFAULT FALSE,
    telefone                VARCHAR(16),
    telefone_verificado_em  TIMESTAMPTZ,
    foto_url                TEXT,
    ativo                   BOOLEAN      NOT NULL DEFAULT TRUE,
    desativado_em           TIMESTAMPTZ,
    criado_em               TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    versao                  BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uq_usuarios_identity UNIQUE (identity_issuer, identity_subject),
    CONSTRAINT ck_usuarios_telefone_e164 CHECK (telefone IS NULL OR telefone ~ '^\+[1-9][0-9]{7,14}$'),
    CONSTRAINT ck_usuarios_desativacao CHECK (ativo OR desativado_em IS NOT NULL)
);

CREATE INDEX ix_usuarios_email_lower ON usuarios (lower(email));

COMMENT ON TABLE usuarios IS 'Usuário de negócio global. Autenticação delegada ao Keycloak.';
COMMENT ON COLUMN usuarios.identity_issuer IS 'Claim iss do access token (URL do realm).';
COMMENT ON COLUMN usuarios.identity_subject IS 'Claim sub do access token.';
COMMENT ON COLUMN usuarios.email IS 'Cópia do claim email; não usar para vincular contas.';
COMMENT ON COLUMN usuarios.telefone IS 'Formato E.164.';
