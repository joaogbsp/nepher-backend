package br.com.nepher.identity;

import java.util.UUID;

/** Dados mínimos de um usuário para exibição a quem tem direito de vê-los (ex.: admin da equipe). */
public record UserSummary(UUID id, String name, String email) {
}
