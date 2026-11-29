package br.com.nepher.shared;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.MDC;

/**
 * Identificador de correlação propagado em logs (MDC), respostas e registros de auditoria.
 */
public final class CorrelationId {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_KEY = "correlationId";

    private static final Pattern ACCEPTED_FORMAT = Pattern.compile("^[A-Za-z0-9-]{8,64}$");

    private CorrelationId() {
    }

    /** Valor da requisição atual, quando existir. */
    public static Optional<String> current() {
        return Optional.ofNullable(MDC.get(MDC_KEY));
    }

    /**
     * Aceita o valor recebido só se tiver formato seguro (evita injeção em logs); caso contrário gera
     * um novo.
     */
    public static String acceptOrGenerate(String candidate) {
        if (candidate != null && ACCEPTED_FORMAT.matcher(candidate).matches()) {
            return candidate;
        }
        return UUID.randomUUID().toString();
    }
}
