package br.com.nepher.security.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

/**
 * Valida a cadeia de verificação de tokens com chaves RSA reais (PM §45 — testes de segurança):
 * token válido, expirado, issuer inválido, audiência inválida, assinatura de outra chave e payload
 * adulterado. Usa o mesmo {@link JwtValidation#validator} da configuração de produção.
 */
class JwtValidationTest {

    private static final String ISSUER = "http://localhost:8180/realms/nepher";
    private static final String AUDIENCE = "nepher-api";

    private static KeyPair trustedKeys;
    private static KeyPair foreignKeys;
    private static NimbusJwtDecoder decoder;

    @BeforeAll
    static void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        trustedKeys = generator.generateKeyPair();
        foreignKeys = generator.generateKeyPair();
        decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) trustedKeys.getPublic()).build();
        decoder.setJwtValidator(JwtValidation.validator(ISSUER, AUDIENCE));
    }

    @Test
    void acceptsValidToken() throws Exception {
        Jwt jwt = decoder.decode(sign(trustedKeys, claims -> claims));

        assertThat(jwt.getSubject()).isEqualTo("user-123");
        assertThat(jwt.getAudience()).contains(AUDIENCE);
    }

    @Test
    void acceptsTokenWithAdditionalAudiences() throws Exception {
        String token = sign(trustedKeys, claims -> claims.audience(List.of("account", AUDIENCE)));

        assertThat(decoder.decode(token).getAudience()).contains(AUDIENCE);
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        Instant past = Instant.now().minusSeconds(3600);
        String token = sign(trustedKeys, claims -> claims
                .issueTime(Date.from(past.minusSeconds(300)))
                .expirationTime(Date.from(past)));

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void rejectsWrongIssuer() throws Exception {
        String token = sign(trustedKeys, claims -> claims.issuer("http://evil.example/realms/nepher"));

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void rejectsTokenIssuedForAnotherClient() throws Exception {
        String token = sign(trustedKeys, claims -> claims.audience("nepher-provider-web"));

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void rejectsTokenWithoutAudience() throws Exception {
        String token = sign(trustedKeys, claims -> claims.audience((String) null));

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void rejectsTokenSignedWithUntrustedKey() throws Exception {
        String token = sign(foreignKeys, claims -> claims);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(BadJwtException.class);
    }

    @Test
    void rejectsTamperedPayload() throws Exception {
        String original = sign(trustedKeys, claims -> claims);
        String forged = sign(trustedKeys, claims -> claims.subject("admin"));
        String[] originalParts = original.split("\\.");
        String[] forgedParts = forged.split("\\.");
        // Payload de outro token com a assinatura do original.
        String tampered = originalParts[0] + "." + forgedParts[1] + "." + originalParts[2];

        assertThatThrownBy(() -> decoder.decode(tampered)).isInstanceOf(BadJwtException.class);
    }

    private static String sign(KeyPair keys, UnaryOperator<JWTClaimsSet.Builder> customizer) throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject("user-123")
                .audience(AUDIENCE)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(300)));
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(),
                customizer.apply(claims).build());
        jwt.sign(new RSASSASigner((RSAPrivateKey) keys.getPrivate()));
        return jwt.serialize();
    }
}
