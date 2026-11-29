package br.com.nepher.identity;

import org.springframework.stereotype.Component;

import br.com.nepher.identity.internal.application.UserProvisioningService;
import br.com.nepher.security.AuthenticatedIdentity;
import br.com.nepher.security.AuthenticatedIdentityProvider;
import br.com.nepher.shared.NepherException;

/**
 * Resolve o usuário de negócio da requisição autenticada, provisionando-o no primeiro acesso.
 * Outros módulos usam esta classe em vez de ler o token diretamente.
 */
@Component
public class CurrentUserProvider {

    private final AuthenticatedIdentityProvider identityProvider;
    private final UserProvisioningService provisioning;

    CurrentUserProvider(AuthenticatedIdentityProvider identityProvider, UserProvisioningService provisioning) {
        this.identityProvider = identityProvider;
        this.provisioning = provisioning;
    }

    /**
     * @throws NepherException.Forbidden se não houver identidade autenticada ou a conta estiver desativada
     */
    public CurrentUser require() {
        AuthenticatedIdentity identity = identityProvider.current()
                .orElseThrow(() -> new NepherException.Forbidden("UNAUTHENTICATED", "Autenticação necessária."));
        var user = provisioning.findOrProvision(identity);
        if (!user.isActive()) {
            throw new NepherException.Forbidden("ACCOUNT_DISABLED", "Conta desativada.");
        }
        return new CurrentUser(user.getId(), identity.platformAdmin());
    }
}
