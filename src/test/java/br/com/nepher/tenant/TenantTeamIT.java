package br.com.nepher.tenant;

import static br.com.nepher.support.TestTokens.platformAdmin;
import static br.com.nepher.support.TestTokens.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

import br.com.nepher.identity.internal.application.UserProvisioningService;
import br.com.nepher.security.AuthenticatedIdentity;
import br.com.nepher.shared.NepherException;
import br.com.nepher.support.PostgresIntegrationTest;
import br.com.nepher.support.TestTokens;
import br.com.nepher.tenant.internal.application.InvitationService;

/**
 * Fase 3 de ponta a ponta com PostgreSQL real: Fluxo 2 (cadastro → aprovação), Fluxo 3 (convite →
 * aceite → papel → acesso), Fluxo 11 (isolamento) e as regras da permissions-matrix v3.
 */
@AutoConfigureMockMvc
class TenantTeamIT extends PostgresIntegrationTest {

    private static final String CPF = "529.982.247-25";
    private static final String CNPJ = "11.222.333/0001-81";
    private static final String CNPJ_ALFANUMERICO = "12.ABC.345/01DE-35";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    InvitationService invitations;

    @Autowired
    UserProvisioningService provisioning;

    @Autowired
    TenantAccess access;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // ------------------------------------------------------------------ cadastro e moderação

    @Test
    void autonomousProviderCreatorBecomesAdminAndProfessionalWithDefaultPermissions() throws Exception {
        String owner = newSubject();
        String tenantId = registerTenant(owner, "AUTONOMO", CPF);

        mvc.perform(get("/api/v1/tenants/me").with(user(owner, "owner@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tenantId").value(tenantId))
                .andExpect(jsonPath("$[0].tenantStatus").value("PENDENTE_APROVACAO"))
                .andExpect(jsonPath("$[0].roles").value(Matchers.containsInAnyOrder("ADMIN", "PROFISSIONAL")))
                .andExpect(jsonPath("$[0].permissions.length()").value(7))
                .andExpect(jsonPath("$[0].permissions").value(Matchers.not(Matchers.hasItem("JORNADA_GERENCIAR"))));

        assertThat(auditCount(tenantId, "TENANT_REGISTERED")).isEqualTo(1);
    }

    @Test
    void documentRules() throws Exception {
        String owner = newSubject();
        String category = createCategory();

        mvc.perform(post("/api/v1/tenants").with(user(owner, "d@example.com"))
                        .contentType(MediaType.APPLICATION_JSON).content(registration("AUTONOMO", "529.982.247-24", category)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("INVALID_DOCUMENT"));

        mvc.perform(post("/api/v1/tenants").with(user(owner, "d@example.com"))
                        .contentType(MediaType.APPLICATION_JSON).content(registration("ESTABELECIMENTO", CPF, category)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("CNPJ_REQUIRED"));

        mvc.perform(post("/api/v1/tenants").with(user(owner, "d@example.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registration("ESTABELECIMENTO", CNPJ_ALFANUMERICO, category)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.document").value("12ABC34501DE35"));
    }

    @Test
    void nonMemberCannotSeeTenant() throws Exception {
        String tenantId = registerTenant(newSubject(), "ESTABELECIMENTO", CNPJ);

        mvc.perform(get("/api/v1/tenants/" + tenantId).with(user(newSubject(), "x@example.com")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
    }

    @Test
    void platformModerationCycle() throws Exception {
        String owner = newSubject();
        String admin = newSubject();
        String tenantId = registerTenant(owner, "ESTABELECIMENTO", CNPJ);
        String base = "/api/v1/admin/providers/" + tenantId;

        mvc.perform(post(base + "/approve").with(user(owner, "o@example.com")))
                .andExpect(status().isForbidden());

        mvc.perform(post(base + "/request-changes").with(platformAdmin(admin)))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("REASON_REQUIRED"));

        mvc.perform(json(post(base + "/request-changes"), "{\"reason\":\"Envie o alvará\"}").with(platformAdmin(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLEMENTACAO_SOLICITADA"))
                .andExpect(jsonPath("$.statusReason").value("Envie o alvará"));

        mvc.perform(post("/api/v1/tenants/" + tenantId + "/resubmit").with(user(owner, "o@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDENTE_APROVACAO"));

        mvc.perform(post(base + "/approve").with(platformAdmin(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADO"));

        mvc.perform(post(base + "/approve").with(platformAdmin(admin)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));

        mvc.perform(get("/api/v1/admin/providers").param("status", "APROVADO").with(platformAdmin(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id").value(Matchers.hasItem(tenantId)));

        assertThat(auditCount(tenantId, "TENANT_STATUS_CHANGED")).isEqualTo(3);
    }

    @Test
    void blockedTenantKeepsReadAccessButNoOperations() throws Exception {
        String owner = newSubject();
        String tenantId = registerTenant(owner, "ESTABELECIMENTO", CNPJ);

        mvc.perform(json(post("/api/v1/admin/providers/" + tenantId + "/block"), "{\"reason\":\"Fraude\"}")
                        .with(platformAdmin(newSubject())))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/tenants/" + tenantId).with(user(owner, "o@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOQUEADO"));
        mvc.perform(get("/api/v1/tenants/" + tenantId + "/members").with(user(owner, "o@example.com")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TENANT_BLOCKED"));
    }

    // ------------------------------------------------------------------ convites e equipe

    @Test
    void invitationFlowAndProfessionalRestrictions() throws Exception {
        String owner = newSubject();
        String pro = newSubject();
        String tenantId = registerTenant(owner, "ESTABELECIMENTO", CNPJ);
        String token = invite(tenantId, owner, "PROFISSIONAL", null);

        mvc.perform(json(post("/api/v1/invitations/accept"), tokenBody(token)).with(user(pro, "pro@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles").value(Matchers.contains("PROFISSIONAL")))
                .andExpect(jsonPath("$.permissions.length()").value(7));

        mvc.perform(json(post("/api/v1/invitations/accept"), tokenBody(token)).with(user(newSubject(), "z@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVITATION_ALREADY_USED"));

        String tenantPath = "/api/v1/tenants/" + tenantId;
        mvc.perform(get(tenantPath + "/members").with(user(pro, "pro@example.com")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ADMIN_REQUIRED"));
        mvc.perform(json(post(tenantPath + "/invitations"), "{\"role\":\"ADMIN\"}").with(user(pro, "pro@example.com")))
                .andExpect(status().isForbidden());
        mvc.perform(get(tenantPath + "/members/me").with(user(pro, "pro@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles").value(Matchers.contains("PROFISSIONAL")));
        String asProfessional = mvc.perform(get(tenantPath).with(user(pro, "pro@example.com")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(asProfessional).doesNotContain("11222333000181");

        mvc.perform(get(tenantPath + "/members").with(user(owner, "o@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void emailRestrictedInvitation() throws Exception {
        String owner = newSubject();
        String tenantId = registerTenant(owner, "ESTABELECIMENTO", CNPJ);
        String token = invite(tenantId, owner, "PROFISSIONAL", "convidada@example.com");

        mvc.perform(json(post("/api/v1/invitations/accept"), tokenBody(token))
                        .with(user(newSubject(), "outra@example.com")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("INVITATION_EMAIL_MISMATCH"));
        mvc.perform(json(post("/api/v1/invitations/accept"), tokenBody(token))
                        .with(TestTokens.user(newSubject(), "convidada@example.com", false)))
                .andExpect(status().isForbidden());
        mvc.perform(json(post("/api/v1/invitations/accept"), tokenBody(token))
                        .with(user(newSubject(), "Convidada@Example.com")))
                .andExpect(status().isOk());
    }

    @Test
    void expiredAndRevokedInvitationsAreRejected() throws Exception {
        String owner = newSubject();
        String tenantId = registerTenant(owner, "ESTABELECIMENTO", CNPJ);

        String expired = invite(tenantId, owner, "PROFISSIONAL", null);
        jdbc.update("UPDATE convites_equipe SET expira_em = now() - interval '1 minute' "
                + "WHERE tenant_id = ?::uuid AND status = 'PENDENTE'", tenantId);
        mvc.perform(json(post("/api/v1/invitations/accept"), tokenBody(expired)).with(user(newSubject(), "e@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVITATION_EXPIRED"));

        var created = mvc.perform(json(post("/api/v1/tenants/" + tenantId + "/invitations"), "{\"role\":\"PROFISSIONAL\"}")
                        .with(user(owner, "o@example.com")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String revokedToken = JsonPath.read(created, "$.token");
        String invitationId = JsonPath.read(created, "$.id");
        mvc.perform(post("/api/v1/tenants/" + tenantId + "/invitations/" + invitationId + "/revoke")
                        .with(user(owner, "o@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOGADO"));
        mvc.perform(json(post("/api/v1/invitations/accept"), tokenBody(revokedToken)).with(user(newSubject(), "r@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVITATION_REVOKED"));

        mvc.perform(json(post("/api/v1/invitations/accept"), tokenBody("token-que-nao-existe"))
                        .with(user(newSubject(), "n@example.com")))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminConfiguresGranularPermissions() throws Exception {
        String owner = newSubject();
        String pro = newSubject();
        String tenantId = registerTenant(owner, "ESTABELECIMENTO", CNPJ);
        acceptInvitation(invite(tenantId, owner, "PROFISSIONAL", null), pro);
        String proMemberId = memberIdOf(tenantId, pro);
        String path = "/api/v1/tenants/" + tenantId + "/members/" + proMemberId + "/permissions";

        mvc.perform(json(put(path), "{\"permissions\":[\"AGENDA_EDITAR\",\"JORNADA_GERENCIAR\"]}")
                        .with(user(owner, "o@example.com")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/tenants/" + tenantId + "/members/me").with(user(pro, "pro@example.com")))
                .andExpect(jsonPath("$.permissions")
                        .value(Matchers.containsInAnyOrder("AGENDA_EDITAR", "JORNADA_GERENCIAR")));

        mvc.perform(json(put(path), "{\"permissions\":[\"FINANCEIRO_EQUIPE_VISUALIZAR\"]}")
                        .with(user(owner, "o@example.com")))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("PERMISSION_NOT_APPLICABLE"));

        mvc.perform(json(put(path), "{\"permissions\":[]}").with(user(pro, "pro@example.com")))
                .andExpect(status().isForbidden());

        assertThat(auditCount(tenantId, "MEMBER_PERMISSIONS_CHANGED")).isEqualTo(1);
    }

    @Test
    void deactivationRevokesAccessImmediately() throws Exception {
        String owner = newSubject();
        String pro = newSubject();
        String tenantId = registerTenant(owner, "ESTABELECIMENTO", CNPJ);
        acceptInvitation(invite(tenantId, owner, "PROFISSIONAL", null), pro);
        String proMemberId = memberIdOf(tenantId, pro);

        mvc.perform(json(post("/api/v1/tenants/" + tenantId + "/members/" + proMemberId + "/deactivate"),
                        "{\"reason\":\"Desligamento\"}").with(user(owner, "o@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DESATIVADO"));

        // Mesmo "token" de antes: o vínculo é verificado no banco a cada requisição.
        mvc.perform(get("/api/v1/tenants/" + tenantId + "/members/me").with(user(pro, "pro@example.com")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
    }

    @Test
    void lastAdminIsProtected() throws Exception {
        String owner = newSubject();
        String tenantId = registerTenant(owner, "AUTONOMO", CPF);
        String ownerMemberId = memberIdOf(tenantId, owner);
        String member = "/api/v1/tenants/" + tenantId + "/members/" + ownerMemberId;

        mvc.perform(post(member + "/deactivate").with(user(owner, "o@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LAST_ADMIN"));
        mvc.perform(json(put(member + "/roles"), "{\"roles\":[\"PROFISSIONAL\"]}").with(user(owner, "o@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LAST_ADMIN"));
    }

    @Test
    void concurrentAcceptOfSameTokenCreatesExactlyOneMember() throws Exception {
        String owner = newSubject();
        String tenantId = registerTenant(owner, "ESTABELECIMENTO", CNPJ);
        String token = invite(tenantId, owner, "PROFISSIONAL", null);

        int contenders = 6;
        List<AuthenticatedIdentity> identities = new ArrayList<>();
        List<UUID> userIds = new ArrayList<>();
        for (int i = 0; i < contenders; i++) {
            var identity = new AuthenticatedIdentity(TestTokens.ISSUER, newSubject(), "c" + i + "@example.com",
                    true, "Concorrente " + i, false);
            identities.add(identity);
            userIds.add(provisioning.findOrProvision(identity).getId());
        }

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(contenders);
        int successes = 0;
        int conflicts = 0;
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < contenders; i++) {
                int index = i;
                Callable<Object> task = () -> {
                    start.await();
                    return invitations.accept(token, userIds.get(index), identities.get(index));
                };
                futures.add(pool.submit(task));
            }
            start.countDown();
            for (Future<?> future : futures) {
                try {
                    future.get();
                    successes++;
                } catch (ExecutionException e) {
                    assertThat(e.getCause()).isInstanceOf(NepherException.Conflict.class);
                    conflicts++;
                }
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(successes).isEqualTo(1);
        assertThat(conflicts).isEqualTo(contenders - 1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM membros_equipe WHERE tenant_id = ?::uuid",
                Integer.class, tenantId)).isEqualTo(2);
    }

    /** Regra 8 da matriz v3: profissional só no próprio recurso; admin em qualquer um. */
    @Test
    void ownerOrAdminRule() throws Exception {
        String owner = newSubject();
        String pro = newSubject();
        String tenantId = registerTenant(owner, "ESTABELECIMENTO", CNPJ);
        acceptInvitation(invite(tenantId, owner, "PROFISSIONAL", null), pro);
        UUID tenant = UUID.fromString(tenantId);
        UUID ownerMember = UUID.fromString(memberIdOf(tenantId, owner));
        UUID proMember = UUID.fromString(memberIdOf(tenantId, pro));

        authenticateAs(pro);
        assertThat(access.requireOwnerOrAdmin(tenant, proMember, MemberPermission.AGENDA_CANCELAR).memberId())
                .isEqualTo(proMember);
        assertThatThrownBy(() -> access.requireOwnerOrAdmin(tenant, ownerMember, null))
                .isInstanceOf(NepherException.NotFound.class);
        assertThatThrownBy(() -> access.requireOwnerOrAdmin(tenant, proMember, MemberPermission.JORNADA_GERENCIAR))
                .isInstanceOf(NepherException.Forbidden.class);
        assertThat(auditCount(tenantId, "CROSS_MEMBER_ACCESS_DENIED")).isEqualTo(1);

        authenticateAs(owner);
        assertThat(access.requireOwnerOrAdmin(tenant, proMember, MemberPermission.JORNADA_GERENCIAR).isAdmin()).isTrue();
    }

    @Test
    void publicCategoriesNeedNoToken() throws Exception {
        createCategory();
        mvc.perform(get("/api/v1/marketplace/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(Matchers.greaterThan(0)));
    }

    // ------------------------------------------------------------------ apoio

    private String createCategory() throws Exception {
        String name = "Categoria " + UUID.randomUUID().toString().substring(0, 8);
        String body = mvc.perform(json(post("/api/v1/admin/categories"), "{\"name\":\"" + name + "\"}")
                        .with(platformAdmin(newSubject())))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String registerTenant(String ownerSubject, String type, String document) throws Exception {
        String body = mvc.perform(json(post("/api/v1/tenants"), registration(type, document, createCategory()))
                        .with(user(ownerSubject, "owner@example.com")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String invite(String tenantId, String ownerSubject, String role, String email) throws Exception {
        String payload = email == null ? "{\"role\":\"" + role + "\"}"
                : "{\"role\":\"" + role + "\",\"email\":\"" + email + "\"}";
        String body = mvc.perform(json(post("/api/v1/tenants/" + tenantId + "/invitations"), payload)
                        .with(user(ownerSubject, "owner@example.com")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private void acceptInvitation(String token, String subject) throws Exception {
        mvc.perform(json(post("/api/v1/invitations/accept"), tokenBody(token)).with(user(subject, "pro@example.com")))
                .andExpect(status().isOk());
    }

    private String memberIdOf(String tenantId, String subject) throws Exception {
        String body = mvc.perform(get("/api/v1/tenants/" + tenantId + "/members/me").with(user(subject, "m@example.com")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.memberId");
    }

    private Integer auditCount(String tenantId, String operation) {
        return jdbc.queryForObject("SELECT count(*) FROM registros_auditoria WHERE tenant_id = ?::uuid AND operacao = ?",
                Integer.class, tenantId, operation);
    }

    /** Simula a requisição autenticada para chamar {@link TenantAccess} diretamente. */
    private void authenticateAs(String subject) {
        Jwt jwt = Jwt.withTokenValue("test")
                .header("alg", "none")
                .issuer(TestTokens.ISSUER)
                .subject(subject)
                .claim("email", subject.substring(0, 8) + "@example.com")
                .claim("email_verified", true)
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of(), subject));
    }

    private static String registration(String type, String document, String categoryId) {
        return """
                {"type":"%s","tradeName":"Studio Teste","document":"%s","categoryId":"%s",
                 "contactPhone":"+5598981234567","description":"Cortes e barba"}
                """.formatted(type, document, categoryId);
    }

    private static String tokenBody(String token) {
        return "{\"token\":\"" + token + "\"}";
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, String body) {
        return builder.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String newSubject() {
        return UUID.randomUUID().toString();
    }
}
