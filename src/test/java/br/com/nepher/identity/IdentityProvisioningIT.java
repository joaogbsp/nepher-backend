package br.com.nepher.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

import br.com.nepher.identity.internal.application.UserProvisioningService;
import br.com.nepher.security.AuthenticatedIdentity;
import br.com.nepher.support.PostgresIntegrationTest;

/**
 * Fluxo 1 (PM §46) do lado do backend: token válido → provisionamento local → perfil. Também cobre
 * idempotência sob concorrência, usuário desativado e acesso sem token.
 *
 * <p>O token é simulado com {@code jwt()}; a validação criptográfica real está em
 * {@code JwtValidationTest}. O teste de contrato com um Keycloak real fica para a Fase 2.
 */
@AutoConfigureMockMvc
class IdentityProvisioningIT extends PostgresIntegrationTest {

    private static final String ISSUER = "https://issuer.test/realms/nepher";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    UserProvisioningService provisioning;

    @Test
    void requestWithoutTokenGetsProblemDetails401() throws Exception {
        mvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(header().exists("X-Correlation-Id"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.correlationId").exists());
    }

    @Test
    void firstAccessProvisionsUserAndSecondAccessReusesIt() throws Exception {
        String subject = newSubject();

        String firstId = mvc.perform(get("/api/v1/me").with(token(subject, "maria@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Maria Teste"))
                .andExpect(jsonPath("$.email").value("maria@example.com"))
                .andExpect(jsonPath("$.emailVerified").value(true))
                .andExpect(jsonPath("$.phoneVerified").value(false))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(get("/api/v1/me").with(token(subject, "maria@example.com")))
                .andExpect(status().isOk());

        assertThat(countUsers(subject)).isEqualTo(1);
        assertThat(firstId).contains(userId(subject).toString());
    }

    @Test
    void sameEmailWithDifferentSubjectIsNeverLinked() throws Exception {
        String first = newSubject();
        String second = newSubject();

        mvc.perform(get("/api/v1/me").with(token(first, "shared@example.com"))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/me").with(token(second, "shared@example.com"))).andExpect(status().isOk());

        assertThat(userId(first)).isNotEqualTo(userId(second));
    }

    @Test
    void concurrentFirstAccessCreatesExactlyOneUser() throws Exception {
        String subject = newSubject();
        AuthenticatedIdentity identity =
                new AuthenticatedIdentity(ISSUER, subject, "c@example.com", true, "Concorrente", false);
        int threads = 8;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<UUID>> results = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<UUID> task = () -> {
                    start.await();
                    return provisioning.findOrProvision(identity).getId();
                };
                results.add(pool.submit(task));
            }
            start.countDown();
            List<UUID> ids = new ArrayList<>();
            for (Future<UUID> result : results) {
                ids.add(result.get());
            }
            assertThat(ids).allMatch(ids.get(0)::equals);
        } finally {
            pool.shutdownNow();
        }
        assertThat(countUsers(subject)).isEqualTo(1);
    }

    @Test
    void updatesNameAndPhoneAndResetsPhoneVerification() throws Exception {
        String subject = newSubject();
        mvc.perform(get("/api/v1/me").with(token(subject, "p@example.com"))).andExpect(status().isOk());
        jdbc.update("UPDATE usuarios SET telefone = '+5598900000000', telefone_verificado_em = now() "
                + "WHERE identity_subject = ?", subject);

        mvc.perform(patch("/api/v1/me").with(token(subject, "p@example.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "  Novo Nome  ", "phone": "+5598981234567", "email": "hacker@example.com"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Novo Nome"))
                .andExpect(jsonPath("$.phone").value("+5598981234567"))
                .andExpect(jsonPath("$.phoneVerified").value(false))
                .andExpect(jsonPath("$.email").value("p@example.com"));
    }

    @Test
    void invalidPhoneIsRejectedWithFieldErrors() throws Exception {
        String subject = newSubject();

        mvc.perform(patch("/api/v1/me").with(token(subject, "v@example.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\": \"98 98123-4567\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors[0].field").value("phone"));
    }

    @Test
    void disabledLocalUserIsBlockedEvenWithValidToken() throws Exception {
        String subject = newSubject();
        mvc.perform(get("/api/v1/me").with(token(subject, "d@example.com"))).andExpect(status().isOk());
        jdbc.update("UPDATE usuarios SET ativo = false, desativado_em = now() WHERE identity_subject = ?", subject);

        mvc.perform(get("/api/v1/me").with(token(subject, "d@example.com")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_DISABLED"));
    }

    @Test
    void adminRoutesRequirePlatformAdminRole() throws Exception {
        mvc.perform(get("/api/v1/admin/providers").with(token(newSubject(), "u@example.com")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void unmappedPathsAreDeniedByDefault() throws Exception {
        mvc.perform(get("/internal/anything").with(token(newSubject(), "u@example.com")))
                .andExpect(status().isForbidden());
    }

    private static JwtRequestPostProcessor token(String subject, String email) {
        return jwt().jwt(builder -> builder
                .issuer(ISSUER)
                .subject(subject)
                .audience(List.of("nepher-api"))
                .claim("email", email)
                .claim("email_verified", true)
                .claim("name", "Maria Teste"));
    }

    private static String newSubject() {
        return UUID.randomUUID().toString();
    }

    private Integer countUsers(String subject) {
        return jdbc.queryForObject("SELECT count(*) FROM usuarios WHERE identity_subject = ?", Integer.class, subject);
    }

    private UUID userId(String subject) {
        return jdbc.queryForObject("SELECT id FROM usuarios WHERE identity_subject = ?", UUID.class, subject);
    }
}
