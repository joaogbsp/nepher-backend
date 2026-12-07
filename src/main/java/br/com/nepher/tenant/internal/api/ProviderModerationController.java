package br.com.nepher.tenant.internal.api;

import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import br.com.nepher.identity.CurrentUserProvider;
import br.com.nepher.shared.web.PageResponse;
import br.com.nepher.tenant.internal.api.dto.ModerationRequest;
import br.com.nepher.tenant.internal.api.dto.TenantResponse;
import br.com.nepher.tenant.internal.application.ProviderModerationService;
import br.com.nepher.tenant.internal.domain.StatusAction;
import br.com.nepher.tenant.internal.domain.TenantStatus;

/**
 * Moderação de prestadores pela equipe NEPHER (RF52). Rotas /admin exigem a role ADMIN_PLATAFORMA
 * (SecurityConfiguration); MFA obrigatório para essa role está pendente no Keycloak (backlog Fase 2).
 */
@RestController
@RequestMapping("/api/v1/admin/providers")
@Tag(name = "Admin — prestadores")
class ProviderModerationController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ProviderModerationService moderation;
    private final CurrentUserProvider currentUser;

    ProviderModerationController(ProviderModerationService moderation, CurrentUserProvider currentUser) {
        this.moderation = moderation;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "Lista prestadores, opcionalmente por status")
    PageResponse<TenantResponse> list(@RequestParam(required = false) TenantStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.ASC, "createdAt"));
        return PageResponse.from(moderation.list(status, pageable).map(t -> TenantResponse.from(t, true)));
    }

    @GetMapping("/{tenantId}")
    TenantResponse get(@PathVariable UUID tenantId) {
        return TenantResponse.from(moderation.get(tenantId), true);
    }

    @PostMapping("/{tenantId}/approve")
    @Operation(summary = "Aprova cadastro pendente")
    TenantResponse approve(@PathVariable UUID tenantId, @Valid @RequestBody(required = false) ModerationRequest request) {
        return apply(tenantId, StatusAction.APPROVE, request);
    }

    @PostMapping("/{tenantId}/request-changes")
    @Operation(summary = "Pede complementação do cadastro (justificativa obrigatória)")
    TenantResponse requestChanges(@PathVariable UUID tenantId, @Valid @RequestBody(required = false) ModerationRequest request) {
        return apply(tenantId, StatusAction.REQUEST_CHANGES, request);
    }

    @PostMapping("/{tenantId}/suspend")
    @Operation(summary = "Suspende prestador aprovado (justificativa obrigatória)")
    TenantResponse suspend(@PathVariable UUID tenantId, @Valid @RequestBody(required = false) ModerationRequest request) {
        return apply(tenantId, StatusAction.SUSPEND, request);
    }

    @PostMapping("/{tenantId}/block")
    @Operation(summary = "Bloqueia prestador (justificativa obrigatória)")
    TenantResponse block(@PathVariable UUID tenantId, @Valid @RequestBody(required = false) ModerationRequest request) {
        return apply(tenantId, StatusAction.BLOCK, request);
    }

    @PostMapping("/{tenantId}/reactivate")
    @Operation(summary = "Reativa prestador suspenso ou bloqueado (justificativa obrigatória)")
    TenantResponse reactivate(@PathVariable UUID tenantId, @Valid @RequestBody(required = false) ModerationRequest request) {
        return apply(tenantId, StatusAction.REACTIVATE, request);
    }

    private TenantResponse apply(UUID tenantId, StatusAction action, ModerationRequest request) {
        String reason = request == null ? null : request.reason();
        return TenantResponse.from(moderation.apply(tenantId, action, reason, currentUser.require().id()), true);
    }
}
