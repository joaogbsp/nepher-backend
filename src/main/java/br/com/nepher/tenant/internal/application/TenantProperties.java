package br.com.nepher.tenant.internal.application;

import java.time.Duration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Parâmetros do módulo ({@code nepher.tenant.*}).
 *
 * @param defaultTimeZone fuso aplicado quando o cadastro não informa (São Luís: America/Fortaleza)
 * @param invitationTtl validade de um convite de equipe
 */
@Validated
@ConfigurationProperties(prefix = "nepher.tenant")
record TenantProperties(@NotBlank String defaultTimeZone, @NotNull Duration invitationTtl) {
}
