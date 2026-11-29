package br.com.nepher.security;

import java.util.Optional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Lê a identidade autenticada da requisição atual. Só funciona em threads de requisição; jobs e
 * listeners assíncronos devem receber o identificador do usuário explicitamente.
 */
@Component
public class AuthenticatedIdentityProvider {

    public static final String ADMIN_ROLE = "ADMIN_PLATAFORMA";
    static final String ADMIN_AUTHORITY = "ROLE_" + ADMIN_ROLE;

    public Optional<AuthenticatedIdentity> current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token && token.isAuthenticated()) {
            return Optional.of(from(token));
        }
        return Optional.empty();
    }

    /** Converte um token validado em {@link AuthenticatedIdentity}. */
    public static AuthenticatedIdentity from(JwtAuthenticationToken token) {
        Jwt jwt = token.getToken();
        boolean admin = token.getAuthorities().stream()
                .anyMatch(authority -> ADMIN_AUTHORITY.equals(authority.getAuthority()));
        String name = jwt.getClaimAsString("name");
        if (name == null || name.isBlank()) {
            name = jwt.getClaimAsString("preferred_username");
        }
        Boolean emailVerified = jwt.getClaimAsBoolean("email_verified");
        return new AuthenticatedIdentity(
                jwt.getIssuer() == null ? null : jwt.getIssuer().toString(),
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                Boolean.TRUE.equals(emailVerified),
                name,
                admin);
    }
}
