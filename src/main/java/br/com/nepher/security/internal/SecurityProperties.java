package br.com.nepher.security.internal;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuração de segurança por ambiente ({@code nepher.security.*}).
 *
 * @param issuerUri valor exato esperado no claim {@code iss} (ex.: {@code http://localhost:8180/realms/nepher})
 * @param jwkSetUri endpoint JWKS acessível pelo backend (pode usar host interno diferente do issuer)
 * @param audience valor obrigatório em {@code aud} (client {@code nepher-api})
 * @param cors origens permitidas por ambiente
 */
@Validated
@ConfigurationProperties(prefix = "nepher.security")
record SecurityProperties(
        @NotBlank String issuerUri,
        @NotBlank String jwkSetUri,
        @NotBlank String audience,
        @NotNull Cors cors) {

    record Cors(List<String> allowedOrigins) {

        Cors {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }
}
