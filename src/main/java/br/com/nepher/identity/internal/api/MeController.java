package br.com.nepher.identity.internal.api;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import br.com.nepher.identity.CurrentUserProvider;
import br.com.nepher.identity.internal.api.dto.ProfileResponse;
import br.com.nepher.identity.internal.api.dto.UpdateProfileRequest;
import br.com.nepher.identity.internal.application.ProfileService;

/** Perfil do usuário autenticado. Login, senha e tokens são do Keycloak, não desta API. */
@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Perfil")
class MeController {

    private final CurrentUserProvider currentUser;
    private final ProfileService profiles;

    MeController(CurrentUserProvider currentUser, ProfileService profiles) {
        this.currentUser = currentUser;
        this.profiles = profiles;
    }

    @GetMapping
    @Operation(summary = "Perfil do usuário autenticado (provisiona no primeiro acesso)")
    ProfileResponse me() {
        return ProfileResponse.from(profiles.get(currentUser.require().id()));
    }

    @PatchMapping
    @Operation(summary = "Atualiza nome e/ou telefone; telefone alterado perde a verificação")
    ProfileResponse update(@Valid @RequestBody UpdateProfileRequest request) {
        var changes = new ProfileService.ProfileChanges(request.name(), request.phone());
        return ProfileResponse.from(profiles.update(currentUser.require().id(), changes));
    }
}
