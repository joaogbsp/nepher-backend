package br.com.nepher.tenant.internal.domain;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.MemberPermission;
import br.com.nepher.tenant.MemberRole;

/**
 * Vínculo de um usuário com um prestador. O usuário global ({@code usuarios}) não é membro por si só:
 * a mesma pessoa pode ser administradora num estabelecimento e profissional em outro.
 */
@Entity
@Table(name = "membros_equipe")
public class Member {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "usuario_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private MemberStatus status;

    @Column(name = "desativado_em")
    private Instant deactivatedAt;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "atualizado_em", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "versao", nullable = false)
    private Long version;

    @ElementCollection
    @CollectionTable(name = "membro_papeis", joinColumns = @JoinColumn(name = "membro_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "papel", nullable = false)
    private Set<MemberRole> roles = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "membro_permissoes", joinColumns = @JoinColumn(name = "membro_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permissao", nullable = false)
    private Set<MemberPermission> permissions = new HashSet<>();

    protected Member() {
        // JPA
    }

    /** Entrada na equipe com os papéis informados e as permissões padrão desses papéis. */
    public static Member join(UUID tenantId, UUID userId, Set<MemberRole> roles, Instant now) {
        requireRoles(roles);
        Member member = new Member();
        member.id = UUID.randomUUID();
        member.tenantId = Objects.requireNonNull(tenantId);
        member.userId = Objects.requireNonNull(userId);
        member.status = MemberStatus.ATIVO;
        member.roles.addAll(roles);
        member.permissions.addAll(MemberPermission.defaultsFor(roles));
        member.createdAt = now;
        member.updatedAt = now;
        return member;
    }

    /** Volta à equipe (novo convite aceito) com papéis novos e permissões padrão. */
    public void reactivate(Set<MemberRole> newRoles, Instant now) {
        requireRoles(newRoles);
        status = MemberStatus.ATIVO;
        deactivatedAt = null;
        roles.clear();
        roles.addAll(newRoles);
        permissions.clear();
        permissions.addAll(MemberPermission.defaultsFor(newRoles));
        updatedAt = now;
    }

    public void deactivate(Instant now) {
        if (status == MemberStatus.DESATIVADO) {
            throw new NepherException.Conflict("MEMBER_ALREADY_INACTIVE", "Membro já está desativado.");
        }
        status = MemberStatus.DESATIVADO;
        deactivatedAt = now;
        updatedAt = now;
    }

    /**
     * Troca os papéis. Papel novo recebe as permissões padrão; papel retirado leva junto as permissões
     * que só se aplicam a ele.
     */
    public void replaceRoles(Set<MemberRole> newRoles, Instant now) {
        requireRoles(newRoles);
        Set<MemberRole> added = EnumSet.copyOf(newRoles);
        added.removeAll(roles);
        permissions.removeIf(permission -> !newRoles.contains(permission.appliesTo()));
        permissions.addAll(MemberPermission.defaultsFor(added));
        roles.clear();
        roles.addAll(newRoles);
        updatedAt = now;
    }

    /**
     * Substitui o conjunto de permissões granulares.
     *
     * @throws NepherException.BusinessRuleViolation se alguma permissão não se aplicar aos papéis do membro
     */
    public void replacePermissions(Set<MemberPermission> newPermissions, Instant now) {
        for (MemberPermission permission : newPermissions) {
            if (!roles.contains(permission.appliesTo())) {
                throw new NepherException.BusinessRuleViolation("PERMISSION_NOT_APPLICABLE",
                        "A permissão " + permission.name() + " exige o papel " + permission.appliesTo().name() + ".");
            }
        }
        permissions.clear();
        permissions.addAll(newPermissions);
        updatedAt = now;
    }

    public boolean isActive() {
        return status == MemberStatus.ATIVO;
    }

    public boolean isActiveAdmin() {
        return isActive() && roles.contains(MemberRole.ADMIN);
    }

    private static void requireRoles(Set<MemberRole> roles) {
        if (roles == null || roles.isEmpty()) {
            throw new NepherException.BusinessRuleViolation("ROLE_REQUIRED", "Informe ao menos um papel.");
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public UUID getUserId() {
        return userId;
    }

    public MemberStatus getStatus() {
        return status;
    }

    public Instant getDeactivatedAt() {
        return deactivatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Set<MemberRole> getRoles() {
        return Set.copyOf(roles);
    }

    public Set<MemberPermission> getPermissions() {
        return Set.copyOf(permissions);
    }
}
