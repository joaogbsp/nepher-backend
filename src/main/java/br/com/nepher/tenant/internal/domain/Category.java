package br.com.nepher.tenant.internal.domain;

import java.text.Normalizer;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import br.com.nepher.shared.NepherException;

/** Categoria de prestador (barbearia, salão, estética...). Global, gerida pelo admin da plataforma. */
@Entity
@Table(name = "categorias")
public class Category {

    private static final int MAX_SLUG = 80;

    @Id
    private UUID id;

    @Column(name = "slug", nullable = false, updatable = false)
    private String slug;

    @Column(name = "nome", nullable = false)
    private String name;

    @Column(name = "ativo", nullable = false)
    private boolean active;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "atualizado_em", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "versao", nullable = false)
    private Long version;

    protected Category() {
        // JPA
    }

    public static Category create(String name, Instant now) {
        Category category = new Category();
        category.id = UUID.randomUUID();
        category.name = requireName(name);
        category.slug = slugOf(category.name);
        category.active = true;
        category.createdAt = now;
        category.updatedAt = now;
        return category;
    }

    public void update(String newName, Boolean newActive, Instant now) {
        if (newName != null) {
            name = requireName(newName);
        }
        if (newActive != null) {
            active = newActive;
        }
        updatedAt = now;
    }

    /** "Salão de Beleza" → "salao-de-beleza". */
    public static String slugOf(String name) {
        String ascii = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
        if (slug.length() > MAX_SLUG) {
            slug = slug.substring(0, MAX_SLUG).replaceAll("-+$", "");
        }
        if (slug.isEmpty()) {
            throw new NepherException.BusinessRuleViolation("INVALID_CATEGORY_NAME",
                    "O nome precisa ter letras ou números.");
        }
        return slug;
    }

    private static String requireName(String value) {
        if (value == null || value.isBlank()) {
            throw new NepherException.BusinessRuleViolation("INVALID_CATEGORY_NAME", "Nome é obrigatório.");
        }
        return value.strip();
    }

    public UUID getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
