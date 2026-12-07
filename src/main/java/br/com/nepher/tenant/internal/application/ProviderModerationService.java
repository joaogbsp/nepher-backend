package br.com.nepher.tenant.internal.application;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.audit.AuditEntry;
import br.com.nepher.audit.AuditRecorder;
import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.internal.domain.StatusAction;
import br.com.nepher.tenant.internal.domain.Tenant;
import br.com.nepher.tenant.internal.domain.TenantStatus;
import br.com.nepher.tenant.internal.persistence.TenantRepository;

/** Aprovação, complementação, suspensão, bloqueio e reativação de prestadores (RF52). */
@Service
public class ProviderModerationService {

    private final TenantRepository tenants;
    private final AuditRecorder audit;
    private final Clock clock;

    ProviderModerationService(TenantRepository tenants, AuditRecorder audit, Clock clock) {
        this.tenants = tenants;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<Tenant> list(TenantStatus status, Pageable pageable) {
        return status == null ? tenants.findAll(pageable) : tenants.findByStatus(status, pageable);
    }

    @Transactional(readOnly = true)
    public Tenant get(UUID tenantId) {
        return tenants.findById(tenantId)
                .orElseThrow(() -> new NepherException.NotFound("TENANT_NOT_FOUND", "Prestador não encontrado."));
    }

    /** Ações exclusivas da plataforma. {@code RESUBMIT} é do prestador e não passa por aqui. */
    @Transactional
    public Tenant apply(UUID tenantId, StatusAction action, String reason, UUID adminUserId) {
        if (action == StatusAction.RESUBMIT) {
            throw new IllegalArgumentException("RESUBMIT é ação do prestador");
        }
        Tenant tenant = tenants.findByIdForUpdate(tenantId)
                .orElseThrow(() -> new NepherException.NotFound("TENANT_NOT_FOUND", "Prestador não encontrado."));
        TenantStatus previous = tenant.apply(action, reason, clock.instant());
        audit.record(AuditEntry.of(adminUserId, tenantId, "TENANT_STATUS_CHANGED", "TENANT", tenantId)
                .withDetails(Map.of("action", action.name(), "from", previous.name(),
                        "to", tenant.getStatus().name()))
                .withReason(tenant.getStatusReason()));
        return tenant;
    }
}
