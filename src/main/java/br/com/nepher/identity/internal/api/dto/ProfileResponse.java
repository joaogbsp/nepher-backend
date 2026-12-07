package br.com.nepher.identity.internal.api.dto;

import java.time.Instant;
import java.util.UUID;

import br.com.nepher.identity.internal.domain.User;

/** Perfil do usuário autenticado. Não expõe a entidade JPA nem identificadores do Keycloak. */
public record ProfileResponse(
        UUID id,
        String name,
        String email,
        boolean emailVerified,
        String phone,
        boolean phoneVerified,
        String photoUrl,
        Instant createdAt) {

    public static ProfileResponse from(User user) {
        return new ProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.isEmailVerified(),
                user.getPhone(),
                user.getPhoneVerifiedAt() != null,
                user.getPhotoUrl(),
                user.getCreatedAt());
    }
}
