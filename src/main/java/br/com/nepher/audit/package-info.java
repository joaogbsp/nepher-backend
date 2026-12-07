/**
 * Trilha de auditoria append-only (RNF05). Gravada na mesma transação da operação auditada, para que
 * operação e registro sejam atômicos. Tentativas negadas são gravadas numa transação independente.
 *
 * <p>Nunca registre senhas, tokens, códigos OTP, dados de cartão ou segredos de integração.
 */
@ApplicationModule(displayName = "Audit")
package br.com.nepher.audit;

import org.springframework.modulith.ApplicationModule;
