package br.com.nepher.shared.web;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import br.com.nepher.shared.CorrelationId;
import br.com.nepher.shared.NepherException;

/**
 * Converte exceções em Problem Details (RFC 9457) com {@code code} e {@code correlationId}.
 * Nunca expõe stack trace, SQL ou mensagens internas de infraestrutura.
 */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NepherException.class)
    ResponseEntity<ProblemDetail> handleNepher(NepherException ex) {
        HttpStatus status = statusOf(ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        problem.setTitle(status.getReasonPhrase());
        return respond(problem, ex.code());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<ProblemDetail> handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "O recurso foi alterado por outra operação. Recarregue e tente novamente.");
        problem.setTitle("Concurrent modification");
        return respond(problem, "CONCURRENT_MODIFICATION");
    }

    /**
     * Violação de constraint que escapou da validação prévia (ex.: dois cadastros simultâneos com a mesma
     * chave única). O banco é a última barreira; a resposta não expõe o nome da constraint nem o SQL.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Violação de integridade: {}", ex.getMostSpecificCause().getClass().getSimpleName());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "A operação conflita com dados existentes.");
        problem.setTitle("Conflict");
        return respond(problem, "DATA_CONFLICT");
    }

    /**
     * Negações de {@code @PreAuthorize} chegam aqui (dentro do DispatcherServlet). Sem este handler
     * o tratamento genérico abaixo as converteria em 500.
     */
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
                "Você não tem permissão para esta operação.");
        problem.setTitle("Forbidden");
        return respond(problem, "FORBIDDEN");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        log.error("Erro inesperado", ex);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno. Informe o correlationId ao suporte.");
        problem.setTitle("Internal Server Error");
        return respond(problem, "INTERNAL_ERROR");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "A requisição contém campos inválidos.");
        problem.setTitle("Validation failed");
        problem.setProperty("errors", violations);
        problem.setProperty("code", "VALIDATION_ERROR");
        return createResponseEntity(problem, headers, HttpStatus.BAD_REQUEST, request);
    }

    /** Ponto único por onde passam as respostas do Spring MVC: adiciona correlationId e code. */
    @Override
    protected ResponseEntity<Object> createResponseEntity(@Nullable Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            enrich(problem, null);
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    private static ResponseEntity<ProblemDetail> respond(ProblemDetail problem, String code) {
        enrich(problem, code);
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    private static void enrich(ProblemDetail problem, @Nullable String code) {
        if (code != null) {
            problem.setProperty("code", code);
        } else if (problem.getProperties() == null || !problem.getProperties().containsKey("code")) {
            problem.setProperty("code", "HTTP_" + problem.getStatus());
        }
        CorrelationId.current().ifPresent(id -> problem.setProperty("correlationId", id));
    }

    private static HttpStatus statusOf(NepherException ex) {
        if (ex instanceof NepherException.NotFound) {
            return HttpStatus.NOT_FOUND;
        }
        if (ex instanceof NepherException.Conflict) {
            return HttpStatus.CONFLICT;
        }
        if (ex instanceof NepherException.Forbidden) {
            return HttpStatus.FORBIDDEN;
        }
        // 422: o nome da constante mudou entre versões do Spring; o código numérico é estável.
        return HttpStatus.valueOf(422);
    }

    record FieldViolation(String field, String message) {
    }
}
