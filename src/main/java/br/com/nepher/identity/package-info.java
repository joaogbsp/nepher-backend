/**
 * Usuário de negócio global, ligado à identidade do Keycloak por {@code iss} + {@code sub}.
 *
 * <p>Responsável por provisionamento idempotente, perfil autenticado ({@code /api/v1/me}), status
 * local da conta e, nas próximas fases, verificação de telefone (RF02), consentimentos e solicitações
 * de titular (RNF04).
 *
 * <p>API pública: {@link br.com.nepher.identity.CurrentUser} e
 * {@link br.com.nepher.identity.CurrentUserProvider}.
 */
@ApplicationModule(displayName = "Identity")
package br.com.nepher.identity;

import org.springframework.modulith.ApplicationModule;
