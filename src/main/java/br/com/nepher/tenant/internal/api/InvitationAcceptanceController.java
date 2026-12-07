package br.com.nepher.tenant.internal.api;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import br.com.nepher.identity.CurrentUserProvider;
import br.com.nepher.security.AuthenticatedIdentityProvider;
import br.com.nepher.shared.NepherException;
import br.com.nepher.tenant.internal.api.dto.AcceptInvitationRequest;
import br.com.nepher.tenant.internal.api.dto.MembershipResponse;
import br.com.nepher.tenant.internal.application.InvitationService;
import br.com.nepher.tenant.internal.application.TenantService;

/** Aceite de convite por qualquer usuário autenticado que tenha o token. */
@RestController
@Tag(name = "Equipe")
class InvitationAcceptanceController {

    private final InvitationService invitations;
    private final TenantService tenants;
    private final CurrentUserProvider currentUser;
    private final AuthenticatedIdentityProvider identities;

    InvitationAcceptanceController(InvitationService invitations, TenantService tenants,
            CurrentUserProvider currentUser, AuthenticatedIdentityProvider identities) {
        this.invitations = invitations;
        this.tenants = tenants;
        this.currentUser = currentUser;
        this.identities = identities;
    }

    @PostMapping("/api/v1/invitations/accept")
    @Operation(summary = "Aceita convite; o papel é o definido por quem convidou")
    MembershipResponse accept(@Valid @RequestBody AcceptInvitationRequest request) {
        var identity = identities.current()
                .orElseThrow(() -> new NepherException.Forbidden("UNAUTHENTICATED", "Autenticação necessária."));
        var user = currentUser.require();
        var member = invitations.accept(request.token(), user.id(), identity);
        return MembershipResponse.from(tenants.get(member.getTenantId()), member);
    }
}
