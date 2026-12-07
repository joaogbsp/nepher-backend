package br.com.nepher.tenant.internal.api.dto;

import jakarta.validation.constraints.Size;

public record DeactivateMemberRequest(@Size(max = 500) String reason) {
}
