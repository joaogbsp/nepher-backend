package br.com.nepher.tenant.internal.domain;

/** Expiração não é status gravado: é derivada de {@code expira_em} no momento da consulta. */
public enum InvitationStatus {
    PENDENTE,
    ACEITO,
    REVOGADO
}
