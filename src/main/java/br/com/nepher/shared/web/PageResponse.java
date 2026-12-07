package br.com.nepher.shared.web;

import java.util.List;

import org.springframework.data.domain.Page;

/** Página serializável com formato estável (não expõe a estrutura interna do {@code Page}). */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }
}
