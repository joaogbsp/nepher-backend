/**
 * Tipos transversais sem regra de domínio: correlation ID, exceções base e tratamento de erros
 * em Problem Details (RFC 9457).
 *
 * <p>Módulo aberto: qualquer módulo pode usá-lo, e ele não depende de nenhum módulo de domínio.
 * Regras de negócio não pertencem a este pacote.
 */
@ApplicationModule(displayName = "Shared", type = ApplicationModule.Type.OPEN)
package br.com.nepher.shared;

import org.springframework.modulith.ApplicationModule;
