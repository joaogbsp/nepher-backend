package br.com.nepher.tenant.internal.api;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import br.com.nepher.identity.CurrentUserProvider;
import br.com.nepher.tenant.internal.api.dto.CategoryResponse;
import br.com.nepher.tenant.internal.api.dto.CreateCategoryRequest;
import br.com.nepher.tenant.internal.api.dto.UpdateCategoryRequest;
import br.com.nepher.tenant.internal.application.CategoryService;

/** Leitura pública das categorias e gestão pelo admin da plataforma (rotas /admin protegidas por role). */
@RestController
@Tag(name = "Categorias")
class CategoryController {

    private final CategoryService categories;
    private final CurrentUserProvider currentUser;

    CategoryController(CategoryService categories, CurrentUserProvider currentUser) {
        this.categories = categories;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/v1/marketplace/categories")
    @Operation(summary = "Categorias ativas (público)")
    List<CategoryResponse> listActive() {
        return categories.listActive().stream().map(CategoryResponse::from).toList();
    }

    @GetMapping("/api/v1/admin/categories")
    @Operation(summary = "Todas as categorias (admin da plataforma)")
    List<CategoryResponse> listAll() {
        return categories.listAll().stream().map(CategoryResponse::from).toList();
    }

    @PostMapping("/api/v1/admin/categories")
    @Operation(summary = "Cria categoria (admin da plataforma)")
    ResponseEntity<CategoryResponse> create(@Valid @RequestBody CreateCategoryRequest request) {
        var category = categories.create(request.name(), currentUser.require().id());
        return ResponseEntity.created(URI.create("/api/v1/admin/categories/" + category.getId()))
                .body(CategoryResponse.from(category));
    }

    @PatchMapping("/api/v1/admin/categories/{categoryId}")
    @Operation(summary = "Renomeia ou ativa/desativa categoria (admin da plataforma)")
    CategoryResponse update(@PathVariable UUID categoryId, @Valid @RequestBody UpdateCategoryRequest request) {
        return CategoryResponse.from(
                categories.update(categoryId, request.name(), request.active(), currentUser.require().id()));
    }
}
