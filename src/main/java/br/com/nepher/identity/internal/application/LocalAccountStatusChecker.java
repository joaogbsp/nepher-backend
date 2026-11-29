package br.com.nepher.identity.internal.application;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.identity.internal.persistence.UserRepository;
import br.com.nepher.security.AccountStatusChecker;

/**
 * Informa ao módulo de segurança se a identidade está desativada localmente. Uma consulta por
 * requisição autenticada, pela constraint única de identidade (índice). Cache em Redis só se a
 * medição de carga justificar.
 */
@Component
class LocalAccountStatusChecker implements AccountStatusChecker {

    private final UserRepository users;

    LocalAccountStatusChecker(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public AccountStatus statusOf(String issuer, String subject) {
        return users.findActiveFlag(issuer, subject)
                .map(active -> active ? AccountStatus.ACTIVE : AccountStatus.DISABLED)
                .orElse(AccountStatus.UNKNOWN);
    }
}
