package br.com.nepher.tenant.internal.api.dto;

import java.time.Instant;
import java.util.UUID;

import br.com.nepher.tenant.MemberRole;

/** O token aparece só nesta resposta. O frontend monta o link de convite com ele. */
public record CreatedInvitationResponse(UUID id, MemberRole role, String email, Instant expiresAt, String token) {
}
