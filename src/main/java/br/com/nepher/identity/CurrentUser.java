package br.com.nepher.identity;

import java.util.UUID;

/**
 * Usuário de negócio da requisição atual, já provisionado e ativo.
 *
 * @param id identificador em {@code usuarios}
 * @param platformAdmin possui a role global {@code ADMIN_PLATAFORMA} no token atual
 */
public record CurrentUser(UUID id, boolean platformAdmin) {
}
