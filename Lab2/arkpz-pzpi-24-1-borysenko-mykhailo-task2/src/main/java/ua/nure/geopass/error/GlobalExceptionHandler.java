package ua.nure.geopass.error;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.mapping.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import ua.nure.geopass.domain.InvalidStateTransitionException;

/**
 * Converts exceptions to RFC 9457 Problem Details in the client's language.
 * Standard Spring MVC exceptions (malformed JSON, missing headers, wrong
 * parameter types) are handled by the base class.
 * Stack traces and internal messages are never sent to clients.
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private final MessageSource messages;

    @ExceptionHandler(ApiException.class)
    public ProblemDetail handleApi(ApiException ex, Locale locale) {
        log.info("Request rejected: {} {}", ex.getStatus().value(), ex.getMessageKey());
        return problem(ex.getStatus(), ex.getMessageKey(), locale);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail detail = problem(HttpStatus.BAD_REQUEST, "error.validation", request.getLocale());
        // Only field names are reported; rejected values may contain personal data.
        detail.setProperty("fields", ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField()).distinct().toList());
        return handleExceptionInternal(ex, detail, headers, HttpStatus.BAD_REQUEST, request);
    }

    @ExceptionHandler(InvalidStateTransitionException.class)
    public ProblemDetail handleTransition(InvalidStateTransitionException ex, Locale locale) {
        log.info("Request rejected: {}", ex.getMessage());
        return problem(HttpStatus.CONFLICT, "error.state", locale);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrity(DataIntegrityViolationException ex, Locale locale) {
        log.info("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
        return problem(HttpStatus.CONFLICT, "error.integrity", locale);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleVersionConflict(OptimisticLockingFailureException ex, Locale locale) {
        return problem(HttpStatus.CONFLICT, "error.version", locale);
    }

    /** An unknown property in the "sort" parameter is a client error. */
    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail handleBadSort(PropertyReferenceException ex, Locale locale) {
        return problem(HttpStatus.BAD_REQUEST, "error.badSort", locale);
    }

    /** Must be handled explicitly, otherwise the catch-all handler would turn it into 500. */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleDenied(AccessDeniedException ex, Locale locale) {
        return problem(HttpStatus.FORBIDDEN, "error.forbidden", locale);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex, Locale locale) {
        log.error("Unhandled exception", ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "error.internal", locale);
    }

    private ProblemDetail problem(HttpStatus status, String key, Locale locale) {
        return ProblemDetail.forStatusAndDetail(status, messages.getMessage(key, null, locale));
    }
}
