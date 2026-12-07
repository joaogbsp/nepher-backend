package br.com.nepher.tenant.internal.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import br.com.nepher.tenant.MemberRole;

public record CreateInvitationRequest(@NotNull MemberRole role, @Email @Size(max = 254) String email) {
}
