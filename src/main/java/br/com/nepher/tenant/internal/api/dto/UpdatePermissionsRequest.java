package br.com.nepher.tenant.internal.api.dto;

import java.util.Set;

import jakarta.validation.constraints.NotNull;

import br.com.nepher.tenant.MemberPermission;

public record UpdatePermissionsRequest(@NotNull Set<@NotNull MemberPermission> permissions) {
}
