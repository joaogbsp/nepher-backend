package br.com.nepher.tenant.internal.api.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import br.com.nepher.identity.UserSummary;
import br.com.nepher.tenant.MemberPermission;
import br.com.nepher.tenant.MemberRole;
import br.com.nepher.tenant.internal.domain.Member;

public record MemberResponse(UUID memberId, UUID userId, String name, String email, String status,
        Set<MemberRole> roles, Set<MemberPermission> permissions, Instant createdAt, Instant deactivatedAt) {

    public static MemberResponse from(Member member, UserSummary user) {
        return new MemberResponse(member.getId(), member.getUserId(),
                user == null ? null : user.name(), user == null ? null : user.email(),
                member.getStatus().name(), member.getRoles(), member.getPermissions(),
                member.getCreatedAt(), member.getDeactivatedAt());
    }
}
