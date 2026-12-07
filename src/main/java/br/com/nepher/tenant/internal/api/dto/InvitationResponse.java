package br.com.nepher.tenant.internal.api.dto;

import java.time.Instant;
import java.util.UUID;

import br.com.nepher.tenant.MemberRole;
import br.com.nepher.tenant.internal.domain.Invitation;

public record InvitationResponse(UUID id, MemberRole role, String email, String status, Instant expiresAt,
        Instant createdAt, Instant acceptedAt) {

    public static InvitationResponse from(Invitation invitation, Instant now) {
        return new InvitationResponse(invitation.getId(), invitation.getRole(), invitation.getEmail(),
                invitation.displayStatus(now), invitation.getExpiresAt(), invitation.getCreatedAt(),
                invitation.getAcceptedAt());
    }
}
