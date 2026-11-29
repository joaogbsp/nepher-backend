package br.com.nepher.identity.internal.application;

import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.identity.internal.domain.User;
import br.com.nepher.identity.internal.persistence.UserInserter;
import br.com.nepher.identity.internal.persistence.UserRepository;
import br.com.nepher.security.AuthenticatedIdentity;

/**
 * Liga a identidade do Keycloak ao usuário de negócio.
 *
 * <ul>
 *   <li>Chave de vínculo: {@code (issuer, subject)}. Nunca o e-mail.</li>
 *   <li>Idempotente e seguro sob concorrência ({@code INSERT ... ON CONFLICT DO NOTHING}).</li>
 *   <li>Não atribui nenhum papel ou privilégio.</li>
 * </ul>
 */
@Service
public class UserProvisioningService {

    static final int MAX_NAME_LENGTH = 150;
    static final String FALLBACK_NAME = "Usuário";

    private static final Logger log = LoggerFactory.getLogger(UserProvisioningService.class);

    private final UserRepository users;
    private final UserInserter inserter;
    private final Clock clock;

    UserProvisioningService(UserRepository users, UserInserter inserter, Clock clock) {
        this.users = users;
        this.inserter = inserter;
        this.clock = clock;
    }

    @Transactional
    public User findOrProvision(AuthenticatedIdentity identity) {
        var existing = users.findByIdentityIssuerAndIdentitySubject(identity.issuer(), identity.subject());
        if (existing.isPresent()) {
            User user = existing.get();
            user.syncEmail(identity.email(), identity.emailVerified(), clock.instant());
            return user;
        }

        boolean inserted = inserter.insertIfAbsent(identity.issuer(), identity.subject(),
                initialName(identity), identity.email(), identity.emailVerified());
        if (inserted) {
            // Só identificadores técnicos no log; nada de nome, e-mail ou telefone.
            log.info("Usuário provisionado para subject {}", identity.subject());
        }
        return users.findByIdentityIssuerAndIdentitySubject(identity.issuer(), identity.subject())
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado após provisionamento"));
    }

    static String initialName(AuthenticatedIdentity identity) {
        String candidate = identity.displayName();
        if (candidate == null || candidate.isBlank()) {
            return FALLBACK_NAME;
        }
        String stripped = candidate.strip();
        return stripped.length() > MAX_NAME_LENGTH ? stripped.substring(0, MAX_NAME_LENGTH) : stripped;
    }
}
