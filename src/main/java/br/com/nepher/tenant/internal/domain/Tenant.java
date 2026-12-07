package br.com.nepher.tenant.internal.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import br.com.nepher.shared.NepherException;

/** Prestador de serviços: a raiz de cada tenant (tabela {@code prestadores}). */
@Entity
@Table(name = "prestadores")
public class Tenant {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, updatable = false)
    private TenantType type;

    @Column(name = "nome_fantasia", nullable = false)
    private String tradeName;

    @Column(name = "razao_social")
    private String legalName;

    @Column(name = "cpf_cnpj", nullable = false, updatable = false)
    private String document;

    @Column(name = "categoria_id", nullable = false)
    private UUID categoryId;

    @Column(name = "descricao")
    private String description;

    @Column(name = "telefone_contato")
    private String contactPhone;

    @Column(name = "email_contato")
    private String contactEmail;

    @Column(name = "fuso_horario", nullable = false)
    private String timeZone;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TenantStatus status;

    @Column(name = "status_motivo")
    private String statusReason;

    @Column(name = "status_atualizado_em", nullable = false)
    private Instant statusChangedAt;

    @Column(name = "criado_por_usuario_id", nullable = false, updatable = false)
    private UUID createdByUserId;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "atualizado_em", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "versao", nullable = false)
    private Long version;

    protected Tenant() {
        // JPA
    }

    /** Novo prestador, sempre em {@link TenantStatus#PENDENTE_APROVACAO}. */
    public static Tenant register(TenantType type, String tradeName, String legalName, String normalizedDocument,
            UUID categoryId, String timeZone, UUID createdByUserId, Instant now) {
        if (type == TenantType.ESTABELECIMENTO && !DocumentNumber.isCnpj(normalizedDocument)) {
            throw new NepherException.BusinessRuleViolation("CNPJ_REQUIRED",
                    "Estabelecimento precisa de CNPJ.");
        }
        Tenant tenant = new Tenant();
        tenant.id = UUID.randomUUID();
        tenant.type = Objects.requireNonNull(type);
        tenant.tradeName = requireText(tradeName);
        tenant.legalName = blankToNull(legalName);
        tenant.document = normalizedDocument;
        tenant.categoryId = Objects.requireNonNull(categoryId);
        tenant.timeZone = Objects.requireNonNull(timeZone);
        tenant.status = TenantStatus.PENDENTE_APROVACAO;
        tenant.statusChangedAt = now;
        tenant.createdByUserId = Objects.requireNonNull(createdByUserId);
        tenant.createdAt = now;
        tenant.updatedAt = now;
        return tenant;
    }

    /**
     * Aplica uma ação de status.
     *
     * @throws NepherException.Conflict se a ação não for permitida no status atual
     * @throws NepherException.BusinessRuleViolation se faltar a justificativa exigida
     */
    public TenantStatus apply(StatusAction action, String reason, Instant now) {
        if (!action.allowedFrom(status)) {
            throw new NepherException.Conflict("INVALID_STATUS_TRANSITION",
                    "Ação " + action.name() + " não permitida com status " + status.name() + ".");
        }
        String normalizedReason = blankToNull(reason);
        if (action.reasonRequired() && normalizedReason == null) {
            throw new NepherException.BusinessRuleViolation("REASON_REQUIRED", "Informe a justificativa.");
        }
        TenantStatus previous = status;
        status = action.target();
        statusReason = normalizedReason;
        statusChangedAt = now;
        updatedAt = now;
        return previous;
    }

    /** Atualiza dados de perfil editáveis pelo administrador do estabelecimento. Nulo = não alterar. */
    public void updateProfile(String newTradeName, String newLegalName, String newDescription,
            String newContactPhone, String newContactEmail, String newTimeZone, Instant now) {
        if (newTradeName != null) {
            tradeName = requireText(newTradeName);
        }
        if (newLegalName != null) {
            legalName = blankToNull(newLegalName);
        }
        if (newDescription != null) {
            description = blankToNull(newDescription);
        }
        if (newContactPhone != null) {
            contactPhone = blankToNull(newContactPhone);
        }
        if (newContactEmail != null) {
            contactEmail = blankToNull(newContactEmail);
        }
        if (newTimeZone != null) {
            timeZone = newTimeZone;
        }
        updatedAt = now;
    }

    public boolean isBlocked() {
        return status == TenantStatus.BLOQUEADO;
    }

    private static String requireText(String value) {
        String normalized = blankToNull(value);
        if (normalized == null) {
            throw new NepherException.BusinessRuleViolation("NAME_REQUIRED", "Nome fantasia é obrigatório.");
        }
        return normalized;
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }

    public UUID getId() {
        return id;
    }

    public TenantType getType() {
        return type;
    }

    public String getTradeName() {
        return tradeName;
    }

    public String getLegalName() {
        return legalName;
    }

    public String getDocument() {
        return document;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public String getDescription() {
        return description;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public TenantStatus getStatus() {
        return status;
    }

    public String getStatusReason() {
        return statusReason;
    }

    public Instant getStatusChangedAt() {
        return statusChangedAt;
    }

    public UUID getCreatedByUserId() {
        return createdByUserId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
