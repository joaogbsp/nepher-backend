package br.com.nepher.tenant.internal.api.dto;

/** Padrões de validação compartilhados pelos DTOs do módulo. */
final class ApiPatterns {

    static final String E164 = "^\\+[1-9][0-9]{7,14}$";
    static final String E164_MESSAGE = "deve estar no formato E.164, ex.: +5598981234567";

    private ApiPatterns() {
    }
}
