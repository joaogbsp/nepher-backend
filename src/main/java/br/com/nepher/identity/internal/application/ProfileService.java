package br.com.nepher.identity.internal.application;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.identity.internal.domain.User;
import br.com.nepher.identity.internal.persistence.UserRepository;
import br.com.nepher.shared.NepherException;

/** Leitura e atualização do perfil do próprio usuário. */
@Service
public class ProfileService {

    private final UserRepository users;
    private final Clock clock;

    ProfileService(UserRepository users, Clock clock) {
        this.users = users;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public User get(UUID userId) {
        return load(userId);
    }

    /**
     * Atualização parcial: campos {@code null} ficam como estão. Só nome e telefone são editáveis
     * aqui; e-mail é do Keycloak e status da conta é operação administrativa.
     */
    @Transactional
    public User update(UUID userId, ProfileChanges changes) {
        User user = load(userId);
        var now = clock.instant();
        if (changes.name() != null) {
            user.rename(changes.name(), now);
        }
        if (changes.phone() != null) {
            user.changePhone(changes.phone(), now);
        }
        return user;
    }

    private User load(UUID userId) {
        return users.findById(userId)
                .orElseThrow(() -> new NepherException.NotFound("USER_NOT_FOUND", "Usuário não encontrado."));
    }

    /** Alterações solicitadas; {@code null} significa "não alterar". */
    public record ProfileChanges(String name, String phone) {
    }
}
