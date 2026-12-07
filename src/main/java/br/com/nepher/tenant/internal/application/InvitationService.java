package br.com.nepher.tenant.internal.application;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.audit.AuditEntry;
import br.com.nepher.audit.AuditRecorder;
import br.com.nepher.security.AuthenticatedIdentity;
import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.MemberRole;
import br.com.nepher.tenant.internal.domain.Invitation;
import br.com.nepher.tenant.internal.domain.Member;
import br.com.nepher.tenant.internal.domain.Tenant;
import br.com.nepher.tenant.internal.persistence.InvitationRepository;
import br.com.nepher.tenant.internal.persistence.MemberRepository;
import br.com.nepher.tenant.internal.persistence.TenantRepository;

/** Convites para a equipe (RF04). O envio por e-mail entra com o módulo de notificações. */
@Service
public class InvitationService {

    private final InvitationRepository invitations;
    private final MemberRepository members;
    private final TenantRepository tenants;
    private final AuditRecorder audit;
    private final TenantProperties properties;
    private final Clock clock;

    InvitationService(InvitationRepository invitations, MemberRepository members, TenantRepository tenants,
            AuditRecorder audit, TenantProperties properties, Clock clock) {
        this.invitations = invitations;
        this.members = members;
        this.tenants = tenants;
        this.audit = audit;
        this.properties = properties;
        this.clock = clock;
    }

    /** Cria o convite e devolve o token bruto, que não pode ser recuperado depois. */
    @Transactional
    public Issued create(UUID tenantId, MemberRole role, String email, UUID actorUserId) {
        Instant now = clock.instant();
        String rawToken = InvitationTokens.generate();
        Invitation invitation = Invitation.issue(tenantId, role, email, InvitationTokens.hash(rawToken),
                now.plus(properties.invitationTtl()), actorUserId, now);
        invitations.save(invitation);
        // Nunca registrar o token; o e-mail convidado não vai para a auditoria (minimização).
        audit.record(AuditEntry.of(actorUserId, tenantId, "INVITATION_CREATED", "INVITATION", invitation.getId())
                .withDetails(Map.of("role", role.name(), "emailRestricted", String.valueOf(invitation.getEmail() != null))));
        return new Issued(invitation, rawToken);
    }

    @Transactional(readOnly = true)
    public List<Invitation> list(UUID tenantId) {
        return invitations.findTop100ByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    @Transactional
    public Invitation revoke(UUID tenantId, UUID invitationId, UUID actorUserId) {
        Invitation invitation = invitations.findByIdAndTenantId(invitationId, tenantId)
                .orElseThrow(() -> new NepherException.NotFound("INVITATION_NOT_FOUND", "Convite não encontrado."));
        invitation.revoke(clock.instant());
        audit.record(AuditEntry.of(actorUserId, tenantId, "INVITATION_REVOKED", "INVITATION", invitationId));
        return invitation;
    }

    /**
     * Aceita um convite. O papel é o que foi gravado no convite; nada enviado pelo usuário o altera.
     * O convite é travado no banco, então aceites simultâneos do mesmo token resultam em um só vínculo.
     */
    @Transactional
    public Member accept(String rawToken, UUID userId, AuthenticatedIdentity identity) {
        Instant now = clock.instant();
        Invitation invitation = invitations.findByTokenHashForUpdate(InvitationTokens.hash(rawToken))
                .orElseThrow(() -> new NepherException.NotFound("INVITATION_NOT_FOUND", "Convite não encontrado."));
        invitation.ensureAcceptable(now);

        Tenant tenant = tenants.findById(invitation.getTenantId())
                .orElseThrow(() -> new NepherException.NotFound("INVITATION_NOT_FOUND", "Convite não encontrado."));
        if (tenant.isBlocked()) {
            throw new NepherException.Forbidden("TENANT_BLOCKED", "Este estabelecimento está bloqueado.");
        }
        if (!invitation.acceptsEmail(identity.email(), identity.emailVerified())) {
            throw new NepherException.Forbidden("INVITATION_EMAIL_MISMATCH",
                    "Este convite é para outro e-mail. Entre com a conta convidada e com o e-mail verificado.");
        }

        var existing = members.findByTenantIdAndUserId(tenant.getId(), userId);
        if (existing.isPresent() && existing.get().isActive()) {
            throw new NepherException.Conflict("ALREADY_MEMBER", "Você já faz parte desta equipe.");
        }
        Member member;
        if (existing.isPresent()) {
            member = existing.get();
            member.reactivate(EnumSet.of(invitation.getRole()), now);
        } else {
            member = members.save(Member.join(tenant.getId(), userId, EnumSet.of(invitation.getRole()), now));
        }
        invitation.markAccepted(userId, now);
        audit.record(AuditEntry.of(userId, tenant.getId(), "INVITATION_ACCEPTED", "INVITATION", invitation.getId())
                .withDetails(Map.of("memberId", member.getId().toString(), "role", invitation.getRole().name())));
        return member;
    }

    public record Issued(Invitation invitation, String rawToken) {
    }
}
