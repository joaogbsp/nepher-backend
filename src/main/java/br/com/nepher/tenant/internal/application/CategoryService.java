package br.com.nepher.tenant.internal.application;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.audit.AuditEntry;
import br.com.nepher.audit.AuditRecorder;
import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.internal.domain.Category;
import br.com.nepher.tenant.internal.persistence.CategoryRepository;

/** Categorias de prestador, geridas pelo admin da plataforma. */
@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final AuditRecorder audit;
    private final Clock clock;

    CategoryService(CategoryRepository categories, AuditRecorder audit, Clock clock) {
        this.categories = categories;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Category> listActive() {
        return categories.findByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Category> listAll() {
        return categories.findAllByOrderByNameAsc();
    }

    @Transactional
    public Category create(String name, UUID actorUserId) {
        Category category = Category.create(name, clock.instant());
        if (categories.existsBySlug(category.getSlug())) {
            throw new NepherException.Conflict("CATEGORY_ALREADY_EXISTS", "Já existe uma categoria com esse nome.");
        }
        categories.save(category);
        audit.record(AuditEntry.of(actorUserId, null, "CATEGORY_CREATED", "CATEGORY", category.getId())
                .withDetails(Map.of("slug", category.getSlug())));
        return category;
    }

    @Transactional
    public Category update(UUID categoryId, String name, Boolean active, UUID actorUserId) {
        Category category = categories.findById(categoryId)
                .orElseThrow(() -> new NepherException.NotFound("CATEGORY_NOT_FOUND", "Categoria não encontrada."));
        category.update(name, active, clock.instant());
        audit.record(AuditEntry.of(actorUserId, null, "CATEGORY_UPDATED", "CATEGORY", categoryId)
                .withDetails(Map.of("active", String.valueOf(category.isActive()))));
        return category;
    }
}
