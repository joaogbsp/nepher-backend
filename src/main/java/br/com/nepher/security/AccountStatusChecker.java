package br.com.nepher.security;

/**
 * Ponto de extensão consultado a cada requisição autenticada. Permite negar acesso a uma identidade
 * com token ainda válido no Keycloak, mas desativada no NEPHER (revogação contextual).
 *
 * <p>Implementado pelo módulo {@code identity}. Sem implementação registrada, nenhum bloqueio é
 * aplicado.
 */
public interface AccountStatusChecker {

    AccountStatus statusOf(String issuer, String subject);

    enum AccountStatus {
        /** Ainda não provisionado localmente: o acesso segue e o provisionamento ocorre sob demanda. */
        UNKNOWN,
        ACTIVE,
        DISABLED
    }
}
