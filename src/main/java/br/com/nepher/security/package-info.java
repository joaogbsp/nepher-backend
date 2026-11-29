/**
 * Validação de access tokens emitidos pelo Keycloak (OAuth 2.0 Resource Server), CORS, respostas
 * 401/403 em Problem Details e acesso à identidade autenticada (ADR-002).
 *
 * <p>API pública: {@link br.com.nepher.security.AuthenticatedIdentity},
 * {@link br.com.nepher.security.AuthenticatedIdentityProvider} e o ponto de extensão
 * {@link br.com.nepher.security.AccountStatusChecker}, implementado pelo módulo {@code identity}
 * para bloquear usuários desativados localmente sem criar dependência circular.
 */
@ApplicationModule(displayName = "Security")
package br.com.nepher.security;

import org.springframework.modulith.ApplicationModule;
