package br.com.nepher.security.internal;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;

/**
 * Cadeia de validação aplicada a todo access token: expiração/{@code nbf} (tolerância padrão de 60 s),
 * issuer exato e audiência. A assinatura é verificada pelo decoder com as chaves do JWKS.
 */
final class JwtValidation {

    private JwtValidation() {
    }

    static OAuth2TokenValidator<Jwt> validator(String issuerUri, String audience) {
        return new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuerUri),
                new AudienceValidator(audience));
    }
}
