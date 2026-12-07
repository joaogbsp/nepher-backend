package br.com.nepher.tenant.internal.api.dto;

import java.time.Instant;
import java.util.UUID;

import br.com.nepher.tenant.internal.domain.Tenant;
import br.com.nepher.tenant.internal.domain.TenantStatus;
import br.com.nepher.tenant.internal.domain.TenantType;

/**
 * @param document CPF/CNPJ, exibido só a administradores (minimização: o CPF de um autônomo é dado pessoal)
 */
public record TenantResponse(UUID id, TenantType type, String tradeName, String legalName, String document,
        UUID categoryId, String description, String contactPhone, String contactEmail, String timeZone,
        TenantStatus status, String statusReason, Instant statusChangedAt, Instant createdAt) {

    public static TenantResponse from(Tenant tenant, boolean includeDocument) {
        return new TenantResponse(tenant.getId(), tenant.getType(), tenant.getTradeName(), tenant.getLegalName(),
                includeDocument ? tenant.getDocument() : null, tenant.getCategoryId(), tenant.getDescription(),
                tenant.getContactPhone(), tenant.getContactEmail(), tenant.getTimeZone(), tenant.getStatus(),
                tenant.getStatusReason(), tenant.getStatusChangedAt(), tenant.getCreatedAt());
    }
}
