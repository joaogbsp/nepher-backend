package br.com.nepher.identity.internal.persistence;

import java.sql.Types;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Inserção idempotente de usuários. {@code ON CONFLICT DO NOTHING} sobre a constraint única de
 * identidade torna a operação segura para requisições concorrentes do mesmo usuário: exatamente uma
 * linha é criada e nenhuma transação falha.
 *
 * <p>Feito em JDBC (e não em query nativa do JPA) para declarar o tipo SQL de cada parâmetro: e-mail
 * pode ser nulo, e um nulo sem tipo pode ser interpretado errado pelo PostgreSQL. Roda na mesma
 * transação e conexão do {@code JpaTransactionManager}.
 */
@Component
public class UserInserter {

    private static final String SQL = """
            INSERT INTO usuarios (identity_issuer, identity_subject, nome, email, email_verificado)
            VALUES (:issuer, :subject, :name, :email, :emailVerified)
            ON CONFLICT ON CONSTRAINT uq_usuarios_identity DO NOTHING
            """;

    private final NamedParameterJdbcTemplate jdbc;

    UserInserter(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** @return {@code true} se inseriu; {@code false} se a identidade já existia */
    public boolean insertIfAbsent(String issuer, String subject, String name, String email, boolean emailVerified) {
        var params = new MapSqlParameterSource()
                .addValue("issuer", issuer, Types.VARCHAR)
                .addValue("subject", subject, Types.VARCHAR)
                .addValue("name", name, Types.VARCHAR)
                .addValue("email", email, Types.VARCHAR)
                .addValue("emailVerified", emailVerified, Types.BOOLEAN);
        return jdbc.update(SQL, params) == 1;
    }
}
