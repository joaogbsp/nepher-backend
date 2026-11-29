package br.com.nepher.shared;

/**
 * Base das exceções esperadas da aplicação. O {@code code} é estável e vai para o campo
 * {@code code} do Problem Details, para os clientes tratarem o erro sem depender do texto.
 */
public abstract class NepherException extends RuntimeException {

    private final String code;

    protected NepherException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** Recurso inexistente ou não visível ao solicitante (inclusive de outro tenant). → 404 */
    public static class NotFound extends NepherException {
        public NotFound(String code, String message) {
            super(code, message);
        }
    }

    /** Conflito de estado ou de concorrência (ex.: horário ocupado). → 409 */
    public static class Conflict extends NepherException {
        public Conflict(String code, String message) {
            super(code, message);
        }
    }

    /** Operação não permitida ao usuário autenticado no contexto atual. → 403 */
    public static class Forbidden extends NepherException {
        public Forbidden(String code, String message) {
            super(code, message);
        }
    }

    /** Regra de negócio violada com dados sintaticamente válidos. → 422 */
    public static class BusinessRuleViolation extends NepherException {
        public BusinessRuleViolation(String code, String message) {
            super(code, message);
        }
    }
}
