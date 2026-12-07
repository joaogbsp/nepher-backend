package br.com.nepher.tenant.internal.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import br.com.nepher.tenant.internal.domain.TenantType;

public record RegisterTenantRequest(
        @NotNull TenantType type,
        @NotBlank @Size(max = 120) String tradeName,
        @Size(max = 160) String legalName,
        @NotBlank @Size(max = 20) String document,
        @NotNull UUID categoryId,
        @Size(max = 64) String timeZone,
        @Size(max = 1000) String description,
        @Pattern(regexp = ApiPatterns.E164, message = ApiPatterns.E164_MESSAGE) String contactPhone,
        @Email @Size(max = 254) String contactEmail,
        Boolean alsoProfessional) {
}
