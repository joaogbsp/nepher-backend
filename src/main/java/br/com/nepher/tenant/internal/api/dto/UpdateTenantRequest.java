package br.com.nepher.tenant.internal.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateTenantRequest(
        @Size(min = 1, max = 120) String tradeName,
        @Size(max = 160) String legalName,
        @Size(max = 1000) String description,
        @Pattern(regexp = ApiPatterns.E164, message = ApiPatterns.E164_MESSAGE) String contactPhone,
        @Email @Size(max = 254) String contactEmail,
        @Size(max = 64) String timeZone) {
}
