package br.com.nepher.tenant.internal.application;

import java.time.Clock;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.audit.AuditEntry;
import br.com.nepher.audit.AuditRecorder;
import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.MemberPermission;
import br.com.nepher.tenant.MemberRole;
import br.com.nepher.tenant.internal.domain.Member;
import br.com.nepher.tenant.internal.domain.MemberStatus;
import br.com.nepher.tenant.internal.persistence.MemberRepository;
import br.com.nepher.tenant.internal.persistence.TenantRepository;

/**
 * Gestão da equipe pelo administrador do estabelecimento: papéis, permissões granulares e desligamento.
 * A autorização (quem pode chamar) é feita antes, por {@code TenantAccess}.
 */
@Service
public class TeamService {

    private final MemberRepository members;
    private final TenantRepository tenants;
    private final AuditRecorder audit;
    private final Clock clock;

    TeamService(MemberRepository members, TenantRepository tenants, AuditRecorder audit, Clock clock) {
        this.members = members;
        this.tenants = tenants;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Member> list(UUID tenantId) {
        return members.findByTenantIdOrderByCreatedAtAsc(tenantId);
    }

    @Transactional(readOnly = true)
    public Member get(UUID tenantId, UUID memberId) {
        return load(tenantId, memberId);
    }

    @Transactional
    public Member replacePermissions(UUID tenantId, UUID memberId, Set<MemberPermission> permissions, UUID actorUserId) {
        Member member = load(tenantId, memberId);
        requireActive(member);
        Set<MemberPermission> before = member.getPermissions();
        member.replacePermissions(permissions, clock.instant());
        audit.record(AuditEntry.of(actorUserId, tenantId, "MEMBER_PERMISSIONS_CHANGED", "MEMBER", memberId)
                .withDetails(Map.of("before", sorted(before), "after", sorted(member.getPermissions()))));
        return member;
    }

    @Transactional
    public Member replaceRoles(UUID tenantId, UUID memberId, Set<MemberRole> roles, UUID actorUserId) {
        lockTenant(tenantId);
        Member member = load(tenantId, memberId);
        requireActive(member);
        if (member.isActiveAdmin() && !roles.contains(MemberRole.ADMIN)) {
            requireAnotherActiveAdmin(tenantId);
        }
        Set<MemberRole> before = member.getRoles();
        member.replaceRoles(roles.isEmpty() ? EnumSet.noneOf(MemberRole.class) : EnumSet.copyOf(roles),
                clock.instant());
        audit.record(AuditEntry.of(actorUserId, tenantId, "MEMBER_ROLES_CHANGED", "MEMBER", memberId)
                .withDetails(Map.of("before", sorted(before), "after", sorted(member.getRoles()))));
        return member;
    }

    /** Desliga o membro: o acesso ao tenant cai na próxima requisição, sem esperar o token expirar. */
    @Transactional
    public Member deactivate(UUID tenantId, UUID memberId, String reason, UUID actorUserId) {
        lockTenant(tenantId);
        Member member = load(tenantId, memberId);
        if (member.isActiveAdmin()) {
            requireAnotherActiveAdmin(tenantId);
        }
        member.deactivate(clock.instant());
        audit.record(AuditEntry.of(actorUserId, tenantId, "MEMBER_DEACTIVATED", "MEMBER", memberId)
                .withReason(reason));
        return member;
    }

    /** Serializa alterações de equipe do mesmo tenant (regra do "último administrador"). */
    private void lockTenant(UUID tenantId) {
        tenants.findByIdForUpdate(tenantId)
                .orElseThrow(() -> new NepherException.NotFound("TENANT_NOT_FOUND", "Prestador não encontrado."));
    }

    private void requireAnotherActiveAdmin(UUID tenantId) {
        long activeAdmins = members.countByTenantAndStatusAndRole(tenantId, MemberStatus.ATIVO, MemberRole.ADMIN);
        if (activeAdmins <= 1) {
            throw new NepherException.Conflict("LAST_ADMIN",
                    "O estabelecimento precisa de ao menos um administrador ativo.");
        }
    }

    private Member load(UUID tenantId, UUID memberId) {
        return members.findByIdAndTenantId(memberId, tenantId)
                .orElseThrow(() -> new NepherException.NotFound("MEMBER_NOT_FOUND", "Membro não encontrado."));
    }

    private static void requireActive(Member member) {
        if (!member.isActive()) {
            throw new NepherException.Conflict("MEMBER_INACTIVE", "Membro desativado.");
        }
    }

    private static String sorted(Set<? extends Enum<?>> values) {
        Set<String> names = new TreeSet<>();
        values.forEach(value -> names.add(value.name()));
        return String.join(",", names);
    }

}
