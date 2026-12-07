package br.com.nepher.tenant;

/** Papéis de um membro dentro de um estabelecimento (permissions-matrix v3). */
public enum MemberRole {
    /** Administrador do estabelecimento: acesso completo ao tenant. */
    ADMIN,
    /** Profissional: só os próprios recursos, limitado pelas permissões granulares. */
    PROFISSIONAL
}
