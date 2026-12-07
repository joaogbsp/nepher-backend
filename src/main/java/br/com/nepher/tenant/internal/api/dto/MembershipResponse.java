package br.com.nepher.tenant.internal.api.dto;

import java.util.Set;
import java.util.UUID;

import br.com.nepher.tenant.MemberPermission;
import br.com.nepher.tenant.MemberRole;
import br.com.nepher.tenant.internal.domain.Member;
import br.com.nepher.tenant.internal.domain.Tenant;
import br.com.nepher.tenant.internal.domain.TenantStatus;

public record MembershipResponse(UUID tenantId, String tradeName, TenantStatus tenantStatus, UUID memberId,
        Set<MemberRole> roles, Set<MemberPermission> permissions) {

    public static MembershipResponse from(Tenant tenant, Member member) {
        return new MembershipResponse(tenant.getId(), tenant.getTradeName(), tenant.getStatus(), member.getId(),
                member.getRoles(), member.getPermissions());
    }
}
