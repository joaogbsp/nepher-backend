package br.com.nepher.identity;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.identity.internal.persistence.UserRepository;

/**
 * Consulta de dados mínimos de usuários por id, para outros módulos. Quem chama é responsável por
 * já ter autorizado a exibição.
 */
@Component
public class UserDirectory {

    private final UserRepository users;

    UserDirectory(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Map<UUID, UserSummary> findSummaries(Collection<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return users.findAllById(userIds).stream()
                .map(user -> new UserSummary(user.getId(), user.getName(), user.getEmail()))
                .collect(Collectors.toUnmodifiableMap(UserSummary::id, Function.identity()));
    }
}
