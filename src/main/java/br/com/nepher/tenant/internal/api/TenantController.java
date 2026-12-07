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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import br.com.nepher.identity.CurrentUserProvider;
import br.com.nepher.tenant.TenantAccess;
import br.com.nepher.tenant.TenantMembership;
import br.com.nepher.tenant.internal.api.dto.MembershipResponse;
import br.com.nepher.tenant.internal.api.dto.RegisterTenantRequest;
import br.com.nepher.tenant.internal.api.dto.TenantResponse;
import br.com.nepher.tenant.internal.api.dto.UpdateTenantRequest;
import br.com.nepher.tenant.internal.application.TenantService;

/** Cadastro e perfil do prestador (RF03, RF08). */
@RestController
@RequestMapping("/api/v1/tenants")
@Tag(name = "Prestadores")
class TenantController {

    private final TenantService tenants;
    private final TenantAccess access;
    private final CurrentUserProvider currentUser;

    TenantController(TenantService tenants, TenantAccess access, CurrentUserProvider currentUser) {
        this.tenants = tenants;
        this.access = access;
        this.currentUser = currentUser;
    }

    @PostMapping
    @Operation(summary = "Cadastra prestador; o criador vira administrador. Status inicial: PENDENTE_APROVACAO")
    ResponseEntity<TenantResponse> register(@Valid @RequestBody RegisterTenantRequest request) {
        var registration = new TenantService.Registration(request.type(), request.tradeName(), request.legalName(),
                request.document(), request.categoryId(), request.timeZone(), request.description(),
                request.contactPhone(), request.contactEmail(), request.alsoProfessional());
        var registered = tenants.register(registration, currentUser.require().id());
        return ResponseEntity.created(URI.create("/api/v1/tenants/" + registered.tenant().getId()))
                .body(TenantResponse.from(registered.tenant(), true));
    }

    @GetMapping("/me")
    @Operation(summary = "Estabelecimentos em que o usuário é membro ativo, com papéis e permissões")
    List<MembershipResponse> myTenants() {
        return tenants.myMemberships(currentUser.require().id()).stream()
                .map(view -> MembershipResponse.from(view.tenant(), view.member()))
                .toList();
    }

    @GetMapping("/{tenantId}")
    @Operation(summary = "Dados do prestador (membros; CPF/CNPJ só para administradores)")
    TenantResponse get(@PathVariable UUID tenantId) {
        TenantMembership membership = access.requireMemberAllowingBlocked(tenantId);
        return TenantResponse.from(tenants.get(tenantId), membership.isAdmin());
    }

    @PatchMapping("/{tenantId}")
    @Operation(summary = "Atualiza perfil do prestador (administrador)")
    TenantResponse update(@PathVariable UUID tenantId, @Valid @RequestBody UpdateTenantRequest request) {
        TenantMembership admin = access.requireAdmin(tenantId);
        var changes = new TenantService.ProfileChanges(request.tradeName(), request.legalName(),
                request.description(), request.contactPhone(), request.contactEmail(), request.timeZone());
        return TenantResponse.from(tenants.updateProfile(tenantId, changes, admin.userId()), true);
    }

    @PostMapping("/{tenantId}/resubmit")
    @Operation(summary = "Reenvia o cadastro para aprovação após pedido de complementação (administrador)")
    TenantResponse resubmit(@PathVariable UUID tenantId) {
        TenantMembership admin = access.requireAdmin(tenantId);
        return TenantResponse.from(tenants.resubmit(tenantId, admin.userId()), true);
    }
}
