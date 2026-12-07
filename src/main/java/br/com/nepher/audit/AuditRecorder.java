package br.com.nepher.audit;

import java.sql.Types;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.nepher.shared.CorrelationId;

/** Grava registros em {@code registros_auditoria}. */
@Component
public class AuditRecorder {

    private static final int MAX_REASON = 500;

    private static final String SQL = """
            INSERT INTO registros_auditoria
                (usuario_id, tenant_id, operacao, tipo_entidade, entidade_id, detalhes, motivo, correlation_id)
            VALUES
                (:actor, :tenant, :operation, :entityType, :entityId, CAST(:details AS jsonb), :reason, :correlationId)
            """;

    private final NamedParameterJdbcTemplate jdbc;

    AuditRecorder(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Grava na transação corrente: se a operação for desfeita, o registro também é. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditEntry entry) {
        insert(entry);
    }

    /** Grava em transação própria; usado para tentativas negadas, que não têm transação de negócio. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordIndependently(AuditEntry entry) {
        insert(entry);
    }

    private void insert(AuditEntry entry) {
        String reason = entry.reason();
        if (reason != null && reason.length() > MAX_REASON) {
            reason = reason.substring(0, MAX_REASON);
        }
        var params = new MapSqlParameterSource()
                .addValue("actor", entry.actorUserId(), Types.OTHER)
                .addValue("tenant", entry.tenantId(), Types.OTHER)
                .addValue("operation", entry.operation(), Types.VARCHAR)
                .addValue("entityType", entry.entityType(), Types.VARCHAR)
                .addValue("entityId", entry.entityId(), Types.VARCHAR)
                .addValue("details", entry.details().isEmpty() ? null : toJson(entry.details()), Types.VARCHAR)
                .addValue("reason", reason, Types.VARCHAR)
                .addValue("correlationId", CorrelationId.current().orElse(null), Types.VARCHAR);
        jdbc.update(SQL, params);
    }

    /** JSON de objeto plano com valores string; ordem estável para facilitar leitura e testes. */
    static String toJson(Map<String, String> values) {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (var entry : new TreeMap<>(values).entrySet()) {
            if (!first) {
                json.append(',');
            }
            first = false;
            appendString(json, entry.getKey());
            json.append(':');
            if (entry.getValue() == null) {
                json.append("null");
            } else {
                appendString(json, entry.getValue());
            }
        }
        return json.append('}').toString();
    }

    private static void appendString(StringBuilder out, String value) {
        out.append('"');
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }
}
