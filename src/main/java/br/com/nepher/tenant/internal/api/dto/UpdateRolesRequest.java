package br.com.nepher.tenant.internal.api.dto;

import java.util.Set;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import br.com.nepher.tenant.MemberRole;

public record UpdateRolesRequest(@NotEmpty Set<@NotNull MemberRole> roles) {
}
