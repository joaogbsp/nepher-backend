package br.com.nepher.security.internal;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;

import br.com.nepher.shared.CorrelationId;

/**
 * Escreve Problem Details para respostas geradas pelos filtros de segurança, que rodam fora do
 * {@code DispatcherServlet} e por isso não passam pelo {@code GlobalExceptionHandler}.
 *
 * <p>Os textos são fixos e controlados por este código; nenhum dado do token ou da exceção é
 * refletido, para não vazar o motivo exato da rejeição.
 */
final class ProblemResponses {

    private ProblemResponses() {
    }

    static void write(HttpServletResponse response, int status, String title, String detail, String code)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        StringBuilder json = new StringBuilder(256)
                .append('{')
                .append("\"type\":\"about:blank\",")
                .append("\"title\":").append(quote(title)).append(',')
                .append("\"status\":").append(status).append(',')
                .append("\"detail\":").append(quote(detail)).append(',')
                .append("\"code\":").append(quote(code));
        CorrelationId.current().ifPresent(id -> json.append(",\"correlationId\":").append(quote(id)));
        json.append('}');
        response.getWriter().write(json.toString());
    }

    private static String quote(String value) {
        StringBuilder out = new StringBuilder(value.length() + 2).append('"');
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
        return out.append('"').toString();
    }
}
