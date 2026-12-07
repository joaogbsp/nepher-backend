package br.com.nepher.audit;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Um registro de auditoria.
 *
 * @param actorUserId usuário que executou a operação (nulo para processos do sistema)
 * @param tenantId tenant afetado, quando houver
 * @param operation código estável da operação, ex.: {@code TENANT_STATUS_CHANGED}
 * @param entityType tipo da entidade, ex.: {@code TENANT}, {@code MEMBER}
 * @param entityId identificador da entidade
 * @param details pares chave/valor mínimos (estado anterior/posterior), sem dados sensíveis
 * @param reason justificativa informada, quando exigida
 */
public record AuditEntry(
        UUID actorUserId,
        UUID tenantId,
        String operation,
        String entityType,
        String entityId,
        Map<String, String> details,
        String reason) {

    public AuditEntry {
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(entityType, "entityType");
        details = details == null ? Map.of() : Map.copyOf(details);
    }

    public static AuditEntry of(UUID actorUserId, UUID tenantId, String operation, String entityType, Object entityId) {
        return new AuditEntry(actorUserId, tenantId, operation, entityType,
                entityId == null ? null : entityId.toString(), Map.of(), null);
    }

    public AuditEntry withDetails(Map<String, String> newDetails) {
        return new AuditEntry(actorUserId, tenantId, operation, entityType, entityId, newDetails, reason);
    }

    public AuditEntry withReason(String newReason) {
        return new AuditEntry(actorUserId, tenantId, operation, entityType, entityId, details, newReason);
    }
}
