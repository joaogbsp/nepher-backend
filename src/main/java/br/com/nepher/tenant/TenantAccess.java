package br.com.nepher.tenant;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.com.nepher.audit.AuditEntry;
import br.com.nepher.audit.AuditRecorder;
import br.com.nepher.identity.CurrentUser;
import br.com.nepher.identity.CurrentUserProvider;
import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.internal.application.MembershipLookup;

/**
 * Autorização contextual por tenant (ADR-003, permissions-matrix v3, regra 8).
 *
 * <p>O {@code tenantId} da rota apenas indica o contexto pedido. A cada chamada o vínculo ativo do
 * usuário é lido do banco, então desligamento e retirada de permissão valem imediatamente, sem
 * esperar o token expirar.
 *
 * <p>Respostas: sem vínculo → 404 ({@code TENANT_NOT_FOUND}, não revela a existência do tenant);
 * recurso de outro profissional → 404 + auditoria; papel ou permissão insuficiente → 403.
 */
@Component
public class TenantAccess {

    private final CurrentUserProvider currentUser;
    private final MembershipLookup lookup;
    private final AuditRecorder audit;

    TenantAccess(CurrentUserProvider currentUser, MembershipLookup lookup, AuditRecorder audit) {
        this.currentUser = currentUser;
        this.lookup = lookup;
        this.audit = audit;
    }

    /** Qualquer membro ativo de um tenant não bloqueado. */
    public TenantMembership requireMember(UUID tenantId) {
        return resolve(tenantId, false);
    }

    /** Membro ativo, mesmo com o tenant bloqueado (para consultar dados e o motivo do bloqueio). */
    public TenantMembership requireMemberAllowingBlocked(UUID tenantId) {
        return resolve(tenantId, true);
    }

    /** Administrador do estabelecimento. */
    public TenantMembership requireAdmin(UUID tenantId) {
        TenantMembership membership = requireMember(tenantId);
        if (!membership.isAdmin()) {
            throw new NepherException.Forbidden("ADMIN_REQUIRED",
                    "Operação restrita ao administrador do estabelecimento.");
        }
        return membership;
    }

    /** Administrador com uma permissão administrativa explícita (ex.: {@code FINANCEIRO_EQUIPE_VISUALIZAR}). */
    public TenantMembership requireAdminWith(UUID tenantId, MemberPermission permission) {
        TenantMembership membership = requireAdmin(tenantId);
        if (!membership.has(permission)) {
            throw new NepherException.Forbidden("PERMISSION_REQUIRED",
                    "Permissão necessária: " + permission.name());
        }
        return membership;
    }

    /**
     * Acesso a um recurso que pertence a um membro (agenda, ajuste de serviço, livro financeiro).
     * Administrador: permitido. Profissional: só se o recurso for dele e, quando informada, se tiver a
     * permissão granular.
     *
     * @param ownerMemberId membro dono do recurso
     * @param professionalPermission permissão exigida do profissional, ou {@code null} se nenhuma
     */
    public TenantMembership requireOwnerOrAdmin(UUID tenantId, UUID ownerMemberId,
            MemberPermission professionalPermission) {
        TenantMembership membership = requireMember(tenantId);
        if (membership.isAdmin()) {
            return membership;
        }
        if (!membership.isProfessional()) {
            throw new NepherException.Forbidden("FORBIDDEN", "Você não tem permissão para esta operação.");
        }
        if (!membership.memberId().equals(ownerMemberId)) {
            audit.recordIndependently(AuditEntry.of(membership.userId(), tenantId,
                    "CROSS_MEMBER_ACCESS_DENIED", "MEMBER", ownerMemberId)
                    .withDetails(Map.of("requesterMemberId", membership.memberId().toString())));
            throw new NepherException.NotFound("RESOURCE_NOT_FOUND", "Recurso não encontrado.");
        }
        if (professionalPermission != null && !membership.has(professionalPermission)) {
            throw new NepherException.Forbidden("PERMISSION_REQUIRED",
                    "Permissão necessária: " + professionalPermission.name());
        }
        return membership;
    }

    private TenantMembership resolve(UUID tenantId, boolean allowBlocked) {
        CurrentUser user = currentUser.require();
        MembershipLookup.Result result = lookup.findActive(tenantId, user.id())
                .orElseThrow(() -> new NepherException.NotFound("TENANT_NOT_FOUND", "Prestador não encontrado."));
        if (result.tenantBlocked() && !allowBlocked) {
            throw new NepherException.Forbidden("TENANT_BLOCKED", "Este estabelecimento está bloqueado.");
        }
        return result.membership();
    }
}
