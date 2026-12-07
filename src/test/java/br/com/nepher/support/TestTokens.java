package br.com.nepher.support;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

/** Tokens simulados para MockMvc. A validação criptográfica real está em {@code JwtValidationTest}. */
public final class TestTokens {

    public static final String ISSUER = "https://issuer.test/realms/nepher";

    private TestTokens() {
    }

    public static JwtRequestPostProcessor user(String subject, String email) {
        return user(subject, email, true);
    }

    public static JwtRequestPostProcessor user(String subject, String email, boolean emailVerified) {
        return jwt().jwt(builder -> builder
                .issuer(ISSUER)
                .subject(subject)
                .audience(List.of("nepher-api"))
                .claim("email", email)
                .claim("email_verified", emailVerified)
                .claim("name", "Usuário " + subject.substring(0, 8)));
    }

    public static JwtRequestPostProcessor platformAdmin(String subject) {
        return user(subject, subject.substring(0, 8) + "@nepher.test")
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN_PLATAFORMA"));
    }
}
