package br.com.nepher.identity.internal.api.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Campos editáveis do próprio perfil. Qualquer outro campo enviado é ignorado (sem mass assignment).
 *
 * @param name nome de exibição, 1–150 caracteres
 * @param phone telefone em E.164, ex.: {@code +5598981234567}
 */
public record UpdateProfileRequest(
        @Size(min = 1, max = 150) @Pattern(regexp = ".*\\S.*", message = "não pode ser vazio") String name,
        @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$", message = "deve estar no formato E.164, ex.: +5598981234567")
        String phone) {
}
