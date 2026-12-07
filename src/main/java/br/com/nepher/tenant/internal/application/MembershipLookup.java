package br.com.nepher.tenant.internal.application;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.tenant.TenantMembership;
import br.com.nepher.tenant.internal.domain.Member;
import br.com.nepher.tenant.internal.persistence.MemberRepository;
import br.com.nepher.tenant.internal.persistence.TenantRepository;

/** Leitura do vínculo ativo usada por {@code TenantAccess} a cada requisição. */
@Service
public class MembershipLookup {

    private final MemberRepository members;
    private final TenantRepository tenants;

    MembershipLookup(MemberRepository members, TenantRepository tenants) {
        this.members = members;
        this.tenants = tenants;
    }

    @Transactional(readOnly = true)
    public Optional<Result> findActive(UUID tenantId, UUID userId) {
        return members.findByTenantIdAndUserId(tenantId, userId)
                .filter(Member::isActive)
                .flatMap(member -> tenants.findById(tenantId)
                        .map(tenant -> new Result(toMembership(member), tenant.isBlocked())));
    }

    static TenantMembership toMembership(Member member) {
        return new TenantMembership(member.getTenantId(), member.getId(), member.getUserId(),
                member.getRoles(), member.getPermissions());
    }

    public record Result(TenantMembership membership, boolean tenantBlocked) {
    }
}
