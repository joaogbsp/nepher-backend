package br.com.nepher.tenant.internal.api.dto;

import jakarta.validation.constraints.Size;

public record UpdateCategoryRequest(@Size(min = 1, max = 100) String name, Boolean active) {
}
