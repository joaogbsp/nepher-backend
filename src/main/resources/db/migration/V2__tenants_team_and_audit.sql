-- V2: auditoria, categorias, prestadores (tenants), equipe, papéis, permissões e convites.
-- Fase 3. Regras: ADR-003 (multi-tenancy), ADR-009 e docs/security/permissions-matrix.md (v3).

-- ---------------------------------------------------------------------------
-- Auditoria (RNF05): somente inserção.
-- Sem FKs: o registro precisa sobreviver a anonimização ou desativação das entidades.
-- ---------------------------------------------------------------------------
CREATE TABLE registros_auditoria (
    id              UUID         NOT NULL DEFAULT gen_random_uuid(),
    ocorrido_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    usuario_id      UUID,
    tenant_id       UUID,
    operacao        VARCHAR(80)  NOT NULL,
    tipo_entidade   VARCHAR(60)  NOT NULL,
    entidade_id     VARCHAR(64),
    detalhes        JSONB,
    motivo          VARCHAR(500),
    correlation_id  VARCHAR(64),

    CONSTRAINT pk_registros_auditoria PRIMARY KEY (id)
);

CREATE INDEX ix_auditoria_tenant_data ON registros_auditoria (tenant_id, ocorrido_em DESC);
CREATE INDEX ix_auditoria_entidade ON registros_auditoria (tipo_entidade, entidade_id);

CREATE FUNCTION fn_auditoria_somente_insercao() RETURNS trigger
    LANGUAGE plpgsql AS
$$
BEGIN
    RAISE EXCEPTION 'registros_auditoria aceita somente inserção';
END;
$$;

CREATE TRIGGER tg_auditoria_sem_alteracao
    BEFORE UPDATE OR DELETE ON registros_auditoria
    FOR EACH ROW EXECUTE FUNCTION fn_auditoria_somente_insercao();

CREATE TRIGGER tg_auditoria_sem_truncate
    BEFORE TRUNCATE ON registros_auditoria
    FOR EACH STATEMENT EXECUTE FUNCTION fn_auditoria_somente_insercao();

COMMENT ON TABLE registros_auditoria IS 'Trilha de auditoria append-only. Nunca contém senhas, tokens, OTP ou dados de cartão.';

-- ---------------------------------------------------------------------------
-- Categorias (globais, geridas pelo admin da plataforma)
-- ---------------------------------------------------------------------------
CREATE TABLE categorias (
    id             UUID         NOT NULL,
    slug           VARCHAR(80)  NOT NULL,
    nome           VARCHAR(100) NOT NULL,
    ativo          BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    versao         BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT pk_categorias PRIMARY KEY (id),
    CONSTRAINT uq_categorias_slug UNIQUE (slug),
    CONSTRAINT ck_categorias_slug CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$')
);

-- ---------------------------------------------------------------------------
-- Prestadores = tenants
-- ---------------------------------------------------------------------------
CREATE TABLE prestadores (
    id                     UUID          NOT NULL,
    tipo                   VARCHAR(20)   NOT NULL,
    nome_fantasia          VARCHAR(120)  NOT NULL,
    razao_social           VARCHAR(160),
    cpf_cnpj               VARCHAR(14)   NOT NULL,
    categoria_id           UUID          NOT NULL,
    descricao              VARCHAR(1000),
    telefone_contato       VARCHAR(16),
    email_contato          VARCHAR(254),
    fuso_horario           VARCHAR(64)   NOT NULL,
    status                 VARCHAR(30)   NOT NULL,
    status_motivo          VARCHAR(500),
    status_atualizado_em   TIMESTAMPTZ   NOT NULL,
    criado_por_usuario_id  UUID          NOT NULL,
    criado_em              TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    versao                 BIGINT        NOT NULL DEFAULT 0,

    CONSTRAINT pk_prestadores PRIMARY KEY (id),
    CONSTRAINT fk_prestadores_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id),
    CONSTRAINT fk_prestadores_criador FOREIGN KEY (criado_por_usuario_id) REFERENCES usuarios (id),
    CONSTRAINT ck_prestadores_tipo CHECK (tipo IN ('AUTONOMO', 'ESTABELECIMENTO')),
    CONSTRAINT ck_prestadores_status CHECK (status IN
        ('PENDENTE_APROVACAO', 'COMPLEMENTACAO_SOLICITADA', 'APROVADO', 'SUSPENSO', 'BLOQUEADO')),
    -- CPF (11 dígitos) ou CNPJ (14 posições; alfanumérico desde jul/2026: 12 caracteres [0-9A-Z] + 2 dígitos)
    CONSTRAINT ck_prestadores_documento CHECK (cpf_cnpj ~ '^([0-9]{11}|[0-9A-Z]{12}[0-9]{2})$'),
    CONSTRAINT ck_prestadores_documento_tipo CHECK (tipo = 'AUTONOMO' OR length(cpf_cnpj) = 14),
    CONSTRAINT ck_prestadores_telefone CHECK (telefone_contato IS NULL OR telefone_contato ~ '^\+[1-9][0-9]{7,14}$')
);

CREATE INDEX ix_prestadores_status ON prestadores (status, criado_em);
CREATE INDEX ix_prestadores_documento ON prestadores (cpf_cnpj);
CREATE INDEX ix_prestadores_categoria ON prestadores (categoria_id);

-- ---------------------------------------------------------------------------
-- Equipe
-- ---------------------------------------------------------------------------
CREATE TABLE membros_equipe (
    id             UUID         NOT NULL,
    tenant_id      UUID         NOT NULL,
    usuario_id     UUID         NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    desativado_em  TIMESTAMPTZ,
    criado_em      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    versao         BIGINT       NOT NULL DEFAULT 0,

    CONSTRAINT pk_membros_equipe PRIMARY KEY (id),
    -- Alvo das FKs compostas das fases seguintes (agenda, serviços, financeiro): impede referência entre tenants.
    CONSTRAINT uq_membros_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT uq_membros_tenant_usuario UNIQUE (tenant_id, usuario_id),
    CONSTRAINT fk_membros_tenant FOREIGN KEY (tenant_id) REFERENCES prestadores (id),
    CONSTRAINT fk_membros_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id),
    CONSTRAINT ck_membros_status CHECK (status IN ('ATIVO', 'DESATIVADO')),
    CONSTRAINT ck_membros_desativacao CHECK ((status = 'ATIVO') = (desativado_em IS NULL))
);

CREATE INDEX ix_membros_usuario ON membros_equipe (usuario_id);

CREATE TABLE membro_papeis (
    membro_id  UUID         NOT NULL,
    papel      VARCHAR(20)  NOT NULL,

    CONSTRAINT pk_membro_papeis PRIMARY KEY (membro_id, papel),
    CONSTRAINT fk_membro_papeis_membro FOREIGN KEY (membro_id) REFERENCES membros_equipe (id),
    CONSTRAINT ck_membro_papeis_papel CHECK (papel IN ('ADMIN', 'PROFISSIONAL'))
);

CREATE TABLE membro_permissoes (
    membro_id  UUID         NOT NULL,
    permissao  VARCHAR(40)  NOT NULL,

    CONSTRAINT pk_membro_permissoes PRIMARY KEY (membro_id, permissao),
    CONSTRAINT fk_membro_permissoes_membro FOREIGN KEY (membro_id) REFERENCES membros_equipe (id),
    CONSTRAINT ck_membro_permissoes_codigo CHECK (permissao IN (
        'AGENDA_EDITAR', 'AGENDA_CANCELAR', 'AGENDA_REMARCAR', 'AGENDA_BLOQUEAR',
        'CLIENTES_VISUALIZAR', 'SERVICOS_AJUSTAR', 'FINANCEIRO_PROPRIO', 'JORNADA_GERENCIAR',
        'FINANCEIRO_EQUIPE_VISUALIZAR'))
);

-- ---------------------------------------------------------------------------
-- Convites (RF04). O token bruto nunca é gravado: só o SHA-256 em hexadecimal.
-- ---------------------------------------------------------------------------
CREATE TABLE convites_equipe (
    id                     UUID          NOT NULL,
    tenant_id              UUID          NOT NULL,
    papel                  VARCHAR(20)   NOT NULL,
    email                  VARCHAR(254),
    token_hash             VARCHAR(64)   NOT NULL,
    status                 VARCHAR(20)   NOT NULL,
    expira_em              TIMESTAMPTZ   NOT NULL,
    criado_por_usuario_id  UUID          NOT NULL,
    criado_em              TIMESTAMPTZ   NOT NULL DEFAULT now(),
    aceito_por_usuario_id  UUID,
    aceito_em              TIMESTAMPTZ,
    revogado_em            TIMESTAMPTZ,
    versao                 BIGINT        NOT NULL DEFAULT 0,

    CONSTRAINT pk_convites_equipe PRIMARY KEY (id),
    CONSTRAINT uq_convites_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_convites_tenant FOREIGN KEY (tenant_id) REFERENCES prestadores (id),
    CONSTRAINT fk_convites_criador FOREIGN KEY (criado_por_usuario_id) REFERENCES usuarios (id),
    CONSTRAINT fk_convites_aceito_por FOREIGN KEY (aceito_por_usuario_id) REFERENCES usuarios (id),
    CONSTRAINT ck_convites_papel CHECK (papel IN ('ADMIN', 'PROFISSIONAL')),
    CONSTRAINT ck_convites_status CHECK (status IN ('PENDENTE', 'ACEITO', 'REVOGADO')),
    CONSTRAINT ck_convites_token_hash CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_convites_aceite CHECK (status <> 'ACEITO' OR (aceito_por_usuario_id IS NOT NULL AND aceito_em IS NOT NULL)),
    CONSTRAINT ck_convites_revogacao CHECK (status <> 'REVOGADO' OR revogado_em IS NOT NULL)
);

CREATE INDEX ix_convites_tenant ON convites_equipe (tenant_id, status, criado_em DESC);
