package br.com.nepher.identity.internal.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Usuário de negócio global (tabela {@code usuarios}). Não guarda credenciais: a autenticação é do
 * Keycloak (ADR-002). CPF e data de nascimento não são coletados até haver finalidade definida.
 *
 * <p>Linhas são criadas por {@code UserInserter#insertIfAbsent}, que é idempotente sob concorrência;
 * por isso esta entidade não tem construtor público de criação.
 */
@Entity
@Table(name = "usuarios")
public class User {

    @Id
    private UUID id;

    @Column(name = "identity_issuer", nullable = false, updatable = false)
    private String identityIssuer;

    @Column(name = "identity_subject", nullable = false, updatable = false)
    private String identitySubject;

    @Column(name = "nome", nullable = false, length = 150)
    private String name;

    @Column(name = "email", length = 254)
    private String email;

    @Column(name = "email_verificado", nullable = false)
    private boolean emailVerified;

    @Column(name = "telefone", length = 16)
    private String phone;

    @Column(name = "telefone_verificado_em")
    private Instant phoneVerifiedAt;

    @Column(name = "foto_url")
    private String photoUrl;

    @Column(name = "ativo", nullable = false)
    private boolean active;

    @Column(name = "desativado_em")
    private Instant deactivatedAt;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "atualizado_em", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "versao", nullable = false)
    private long version;

    protected User() {
        // JPA
    }

    /** Atualiza o nome de exibição. */
    public void rename(String newName, Instant now) {
        String normalized = Objects.requireNonNull(newName, "newName").strip();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Nome não pode ser vazio");
        }
        this.name = normalized;
        this.updatedAt = now;
    }

    /**
     * Troca o telefone. Um número diferente perde a verificação anterior e precisa de novo OTP (RF02).
     *
     * @param newPhone número em E.164, ou {@code null} para remover
     */
    public void changePhone(String newPhone, Instant now) {
        if (Objects.equals(this.phone, newPhone)) {
            return;
        }
        this.phone = newPhone;
        this.phoneVerifiedAt = null;
        this.updatedAt = now;
    }

    /** Sincroniza a cópia local do e-mail com o Keycloak, que é a fonte de verdade. */
    public void syncEmail(String tokenEmail, boolean tokenEmailVerified, Instant now) {
        if (tokenEmail == null) {
            return;
        }
        if (!tokenEmail.equals(this.email) || tokenEmailVerified != this.emailVerified) {
            this.email = tokenEmail;
            this.emailVerified = tokenEmailVerified;
            this.updatedAt = now;
        }
    }

    public UUID getId() {
        return id;
    }

    public String getIdentityIssuer() {
        return identityIssuer;
    }

    public String getIdentitySubject() {
        return identitySubject;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public String getPhone() {
        return phone;
    }

    public Instant getPhoneVerifiedAt() {
        return phoneVerifiedAt;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getDeactivatedAt() {
        return deactivatedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}
