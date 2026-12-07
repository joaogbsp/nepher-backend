package br.com.nepher.tenant;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Vínculo ativo do usuário atual com um tenant, lido do banco na requisição corrente.
 *
 * @param tenantId prestador
 * @param memberId identificador do membro (dono de agenda, serviços e livro financeiro)
 * @param userId usuário global
 */
public record TenantMembership(
        UUID tenantId,
        UUID memberId,
        UUID userId,
        Set<MemberRole> roles,
        Set<MemberPermission> permissions) {

    public TenantMembership {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(userId, "userId");
        roles = roles.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(roles));
        permissions = permissions.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(permissions));
    }

    public boolean isAdmin() {
        return roles.contains(MemberRole.ADMIN);
    }

    public boolean isProfessional() {
        return roles.contains(MemberRole.PROFISSIONAL);
    }

    public boolean has(MemberPermission permission) {
        return permissions.contains(permission);
    }
}
