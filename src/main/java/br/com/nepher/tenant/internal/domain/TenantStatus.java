package br.com.nepher.tenant.internal.domain;

/** Situação do prestador na plataforma. Só {@link #APROVADO} aparece no marketplace (Fase 4). */
public enum TenantStatus {
    PENDENTE_APROVACAO,
    COMPLEMENTACAO_SOLICITADA,
    APROVADO,
    SUSPENSO,
    BLOQUEADO
}
