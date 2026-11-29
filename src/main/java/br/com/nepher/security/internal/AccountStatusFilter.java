package br.com.nepher.security.internal;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import br.com.nepher.security.AccountStatusChecker;
import br.com.nepher.security.AccountStatusChecker.AccountStatus;

/**
 * Nega com 403 {@code ACCOUNT_DISABLED} requisições de identidades desativadas no NEPHER, mesmo com
 * access token ainda válido no Keycloak. Executa logo após a autenticação bearer.
 *
 * <p>Não é um {@code @Component}: é instanciado pela configuração de segurança para não ser
 * registrado também como filtro de servlet.
 */
final class AccountStatusFilter extends OncePerRequestFilter {

    private final ObjectProvider<AccountStatusChecker> checker;

    AccountStatusFilter(ObjectProvider<AccountStatusChecker> checker) {
        this.checker = checker;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken token && token.isAuthenticated()) {
            AccountStatusChecker statusChecker = checker.getIfAvailable();
            String issuer = token.getToken().getIssuer() == null ? null : token.getToken().getIssuer().toString();
            if (statusChecker != null && issuer != null
                    && statusChecker.statusOf(issuer, token.getToken().getSubject()) == AccountStatus.DISABLED) {
                ProblemResponses.write(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden",
                        "Conta desativada.", "ACCOUNT_DISABLED");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
