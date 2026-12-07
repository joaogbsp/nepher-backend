package br.com.nepher.tenant.internal.application;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.audit.AuditEntry;
import br.com.nepher.audit.AuditRecorder;
import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.MemberRole;
import br.com.nepher.tenant.internal.domain.DocumentNumber;
import br.com.nepher.tenant.internal.domain.Member;
import br.com.nepher.tenant.internal.domain.MemberStatus;
import br.com.nepher.tenant.internal.domain.StatusAction;
import br.com.nepher.tenant.internal.domain.Tenant;
import br.com.nepher.tenant.internal.domain.TenantType;
import br.com.nepher.tenant.internal.persistence.CategoryRepository;
import br.com.nepher.tenant.internal.persistence.MemberRepository;
import br.com.nepher.tenant.internal.persistence.TenantRepository;

/** Cadastro e perfil do prestador, do ponto de vista do próprio prestador (RF03, RF08). */
@Service
public class TenantService {

    private final TenantRepository tenants;
    private final CategoryRepository categories;
    private final MemberRepository members;
    private final AuditRecorder audit;
    private final TenantProperties properties;
    private final Clock clock;

    TenantService(TenantRepository tenants, CategoryRepository categories, MemberRepository members,
            AuditRecorder audit, TenantProperties properties, Clock clock) {
        this.tenants = tenants;
        this.categories = categories;
        this.members = members;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Cria o prestador em {@code PENDENTE_APROVACAO} e torna o criador administrador. Autônomo também
     * vira profissional, salvo indicação em contrário. Nenhum privilégio é escolhido pelo próprio
     * usuário além de administrar o tenant que acabou de criar.
     */
    @Transactional
    public Registered register(Registration registration, UUID creatorUserId) {
        Instant now = clock.instant();
        String document = DocumentNumber.normalize(registration.document());
        requireActiveCategory(registration.categoryId());
        String timeZone = validTimeZone(registration.timeZone());

        Tenant tenant = Tenant.register(registration.type(), registration.tradeName(), registration.legalName(),
                document, registration.categoryId(), timeZone, creatorUserId, now);
        tenant.updateProfile(null, null, registration.description(), registration.contactPhone(),
                registration.contactEmail(), null, now);
        tenants.save(tenant);

        boolean professional = registration.alsoProfessional() != null
                ? registration.alsoProfessional()
                : registration.type() == TenantType.AUTONOMO;
        Set<MemberRole> roles = professional ? EnumSet.of(MemberRole.ADMIN, MemberRole.PROFISSIONAL)
                : EnumSet.of(MemberRole.ADMIN);
        Member creator = Member.join(tenant.getId(), creatorUserId, roles, now);
        members.save(creator);

        audit.record(AuditEntry.of(creatorUserId, tenant.getId(), "TENANT_REGISTERED", "TENANT", tenant.getId())
                .withDetails(Map.of("type", tenant.getType().name(), "roles", roles.toString())));
        return new Registered(tenant, creator);
    }

    @Transactional(readOnly = true)
    public Tenant get(UUID tenantId) {
        return tenants.findById(tenantId)
                .orElseThrow(() -> new NepherException.NotFound("TENANT_NOT_FOUND", "Prestador não encontrado."));
    }

    @Transactional
    public Tenant updateProfile(UUID tenantId, ProfileChanges changes, UUID actorUserId) {
        Tenant tenant = get(tenantId);
        String timeZone = changes.timeZone() == null ? null : validTimeZone(changes.timeZone());
        tenant.updateProfile(changes.tradeName(), changes.legalName(), changes.description(),
                changes.contactPhone(), changes.contactEmail(), timeZone, clock.instant());
        audit.record(AuditEntry.of(actorUserId, tenantId, "TENANT_PROFILE_UPDATED", "TENANT", tenantId));
        return tenant;
    }

    /** Prestador reenvia o cadastro após a plataforma pedir complementação. */
    @Transactional
    public Tenant resubmit(UUID tenantId, UUID actorUserId) {
        Tenant tenant = get(tenantId);
        var previous = tenant.apply(StatusAction.RESUBMIT, null, clock.instant());
        audit.record(AuditEntry.of(actorUserId, tenantId, "TENANT_STATUS_CHANGED", "TENANT", tenantId)
                .withDetails(Map.of("action", StatusAction.RESUBMIT.name(), "from", previous.name(),
                        "to", tenant.getStatus().name())));
        return tenant;
    }

    /** Todos os estabelecimentos em que o usuário é membro ativo. */
    @Transactional(readOnly = true)
    public List<MembershipView> myMemberships(UUID userId) {
        return members.findByUserIdAndStatusOrderByCreatedAtAsc(userId, MemberStatus.ATIVO).stream()
                .flatMap(member -> tenants.findById(member.getTenantId()).stream()
                        .map(tenant -> new MembershipView(tenant, member)))
                .toList();
    }

    private void requireActiveCategory(UUID categoryId) {
        boolean active = categoryId != null && categories.findById(categoryId).map(c -> c.isActive()).orElse(false);
        if (!active) {
            throw new NepherException.BusinessRuleViolation("CATEGORY_NOT_AVAILABLE", "Categoria inexistente ou inativa.");
        }
    }

    private String validTimeZone(String requested) {
        String value = requested == null || requested.isBlank() ? properties.defaultTimeZone() : requested.strip();
        try {
            return ZoneId.of(value).getId();
        } catch (DateTimeException e) {
            throw new NepherException.BusinessRuleViolation("INVALID_TIME_ZONE", "Fuso horário inválido.");
        }
    }

    public record Registration(TenantType type, String tradeName, String legalName, String document,
            UUID categoryId, String timeZone, String description, String contactPhone, String contactEmail,
            Boolean alsoProfessional) {
    }

    public record ProfileChanges(String tradeName, String legalName, String description, String contactPhone,
            String contactEmail, String timeZone) {
    }

    public record Registered(Tenant tenant, Member creator) {
    }

    public record MembershipView(Tenant tenant, Member member) {
    }
}
