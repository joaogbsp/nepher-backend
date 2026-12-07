package br.com.nepher.tenant.internal.api.dto;

import java.util.UUID;

import br.com.nepher.tenant.internal.domain.Category;

public record CategoryResponse(UUID id, String slug, String name, boolean active) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getSlug(), category.getName(), category.isActive());
    }
}
