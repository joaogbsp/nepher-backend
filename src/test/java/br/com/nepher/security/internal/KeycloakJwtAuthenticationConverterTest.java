package br.com.nepher.security.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakJwtAuthenticationConverterTest {

    private final KeycloakJwtAuthenticationConverter converter = new KeycloakJwtAuthenticationConverter();

    @Test
    void mapsOnlyAllowedGlobalRoles() {
        Jwt jwt = jwtWithRealmRoles(List.of("ADMIN_PLATAFORMA", "default-roles-nepher", "offline_access", "DONO"));

        var authorities = converter.convert(jwt).getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        assertThat(authorities).containsExactly("ROLE_ADMIN_PLATAFORMA");
    }

    @Test
    void tenantRolesInTokenAreIgnored() {
        Jwt jwt = jwtWithRealmRoles(List.of("DONO_PRESTADOR", "RECEPCIONISTA", "PROFISSIONAL"));

        assertThat(converter.convert(jwt).getAuthorities()).isEmpty();
    }

    @Test
    void toleratesMissingOrMalformedRealmAccess() {
        Jwt withoutClaim = baseJwt().build();
        Jwt malformed = baseJwt().claim("realm_access", "not-a-map").build();

        assertThat(converter.convert(withoutClaim).getAuthorities()).isEmpty();
        assertThat(converter.convert(malformed).getAuthorities()).isEmpty();
    }

    @Test
    void principalNameIsSubject() {
        assertThat(converter.convert(baseJwt().build()).getName()).isEqualTo("sub-1");
    }

    private static Jwt jwtWithRealmRoles(List<String> roles) {
        return baseJwt().claim("realm_access", Map.of("roles", roles)).build();
    }

    private static Jwt.Builder baseJwt() {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("sub-1")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60));
    }
}
