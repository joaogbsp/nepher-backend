package br.com.nepher.tenant.internal.domain;

import java.time.Instant;
import java.util.Locale;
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
import br.com.nepher.tenant.MemberRole;

/**
 * Convite para a equipe (RF04): token seguro guardado só como hash, expiração, uso único, papel fixo
 * definido por quem convidou. Opcionalmente restrito a um e-mail.
 */
@Entity
@Table(name = "convites_equipe")
public class Invitation {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Enumerated(EnumType.STRING)
    @Column(name = "papel", nullable = false, updatable = false)
    private MemberRole role;

    @Column(name = "email", updatable = false)
    private String email;

    @Column(name = "token_hash", nullable = false, updatable = false)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private InvitationStatus status;

    @Column(name = "expira_em", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "criado_por_usuario_id", nullable = false, updatable = false)
    private UUID createdByUserId;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "aceito_por_usuario_id")
    private UUID acceptedByUserId;

    @Column(name = "aceito_em")
    private Instant acceptedAt;

    @Column(name = "revogado_em")
    private Instant revokedAt;

    @Version
    @Column(name = "versao", nullable = false)
    private Long version;

    protected Invitation() {
        // JPA
    }

    public static Invitation issue(UUID tenantId, MemberRole role, String email, String tokenHash,
            Instant expiresAt, UUID createdByUserId, Instant now) {
        Invitation invitation = new Invitation();
        invitation.id = UUID.randomUUID();
        invitation.tenantId = Objects.requireNonNull(tenantId);
        invitation.role = Objects.requireNonNull(role);
        invitation.email = email == null || email.isBlank() ? null : email.strip().toLowerCase(Locale.ROOT);
        invitation.tokenHash = Objects.requireNonNull(tokenHash);
        invitation.status = InvitationStatus.PENDENTE;
        invitation.expiresAt = Objects.requireNonNull(expiresAt);
        invitation.createdByUserId = Objects.requireNonNull(createdByUserId);
        invitation.createdAt = now;
        return invitation;
    }

    /** Confere se ainda pode ser aceito, sem consumir. */
    public void ensureAcceptable(Instant now) {
        switch (status) {
            case ACEITO -> throw new NepherException.Conflict("INVITATION_ALREADY_USED", "Este convite já foi usado.");
            case REVOGADO -> throw new NepherException.Conflict("INVITATION_REVOKED", "Este convite foi revogado.");
            case PENDENTE -> {
                if (!now.isBefore(expiresAt)) {
                    throw new NepherException.Conflict("INVITATION_EXPIRED", "Este convite expirou.");
                }
            }
        }
    }

    /** Se o convite foi restrito a um e-mail, exige o mesmo e-mail, verificado no Keycloak. */
    public boolean acceptsEmail(String identityEmail, boolean emailVerified) {
        if (email == null) {
            return true;
        }
        return emailVerified && identityEmail != null && email.equalsIgnoreCase(identityEmail.strip());
    }

    public void markAccepted(UUID userId, Instant now) {
        ensureAcceptable(now);
        status = InvitationStatus.ACEITO;
        acceptedByUserId = Objects.requireNonNull(userId);
        acceptedAt = now;
    }

    public void revoke(Instant now) {
        if (status != InvitationStatus.PENDENTE) {
            throw new NepherException.Conflict("INVITATION_NOT_PENDING", "Só convites pendentes podem ser revogados.");
        }
        status = InvitationStatus.REVOGADO;
        revokedAt = now;
    }

    /** Situação para exibição, incluindo a expiração derivada. */
    public String displayStatus(Instant now) {
        if (status == InvitationStatus.PENDENTE && !now.isBefore(expiresAt)) {
            return "EXPIRADO";
        }
        return status.name();
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public MemberRole getRole() {
        return role;
    }

    public String getEmail() {
        return email;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public UUID getAcceptedByUserId() {
        return acceptedByUserId;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }
}
