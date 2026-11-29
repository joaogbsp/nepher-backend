package br.com.nepher.security;

import java.util.Objects;

/**
 * Identidade externa validada a partir do access token. Não é o usuário de negócio: a ligação com
 * {@code usuarios} é feita pelo módulo {@code identity} usando {@code issuer} + {@code subject}.
 *
 * @param issuer claim {@code iss}
 * @param subject claim {@code sub}
 * @param email claim {@code email}, pode ser nulo
 * @param emailVerified claim {@code email_verified}
 * @param displayName {@code name}, ou {@code preferred_username} quando ausente; pode ser nulo
 * @param platformAdmin possui a role global {@code ADMIN_PLATAFORMA}
 */
public record AuthenticatedIdentity(
        String issuer,
        String subject,
        String email,
        boolean emailVerified,
        String displayName,
        boolean platformAdmin) {

    public AuthenticatedIdentity {
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(subject, "subject");
    }
}
