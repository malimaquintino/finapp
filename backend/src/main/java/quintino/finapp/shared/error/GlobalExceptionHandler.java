package quintino.finapp.shared.error;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler
    ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handleConflict(ConflictException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handleBusinessRule(BusinessRuleException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage());
    }

    @ExceptionHandler
    ProblemDetail handleNotAuthenticated(AuthenticationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                "Entre com seu e-mail e senha para continuar.");
    }

    /** The same answer for an unknown email and for a wrong password. */
    @ExceptionHandler
    ProblemDetail handleBadCredentials(BadCredentialsException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos");
    }

    /** The login could not be checked, for example because the database is down. */
    @ExceptionHandler
    ProblemDetail handleAuthenticationFailure(AuthenticationServiceException ex) {
        return handleUnexpected(ex);
    }

    /** There are no roles, so the only reason to refuse a request is the CSRF token. */
    @ExceptionHandler
    ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
                "Token de segurança (CSRF) ausente ou inválido. Atualize a página e tente de novo.");
    }

    @ExceptionHandler
    ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Ocorreu um erro inesperado.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldValidationError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldValidationError(error.getField(), messageFor(error)))
                .toList();
        return super.handleExceptionInternal(ex, invalidFields(status, errors), headers, status, request);
    }

    /** Names the unknown field, so that a typing mistake such as "entryDat" is easy to find. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex.getCause() instanceof UnrecognizedPropertyException cause) {
            List<FieldValidationError> errors =
                    List.of(new FieldValidationError(cause.getPropertyName(), "campo desconhecido"));
            return super.handleExceptionInternal(ex, invalidFields(status, errors), headers, status, request);
        }
        return super.handleHttpMessageNotReadable(ex, headers, status, request);
    }

    /** Replaces the English details of the errors raised by Spring MVC itself. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Request failed", ex);
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detailFor(status));
        return super.handleExceptionInternal(ex, problem, headers, status, request);
    }

    private static ProblemDetail invalidFields(HttpStatusCode status, List<FieldValidationError> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, "Há campos inválidos.");
        problem.setProperty("errors", errors);
        return problem;
    }

    /** A value of the wrong type, such as year=abc, has only a technical message in English. */
    private static String messageFor(FieldError error) {
        return error.isBindingFailure() ? "valor inválido" : error.getDefaultMessage();
    }

    private static String detailFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Requisição inválida.";
            case 404 -> "Recurso não encontrado.";
            case 405 -> "Operação não permitida para este recurso.";
            case 415 -> "Formato de conteúdo não suportado.";
            default -> status.is4xxClientError()
                    ? "Não foi possível processar a requisição."
                    : "Ocorreu um erro inesperado.";
        };
    }

}
