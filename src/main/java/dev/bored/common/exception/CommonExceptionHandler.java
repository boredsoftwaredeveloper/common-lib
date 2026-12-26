package dev.bored.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Shared global exception handler for servlet-based services.
 * <p>
 * Translates {@link GenericException} into structured JSON responses and
 * catches any other {@link RuntimeException} as a generic 500 so error
 * shapes stay consistent across services.
 * </p>
 *
 * <p>Registered via {@link dev.bored.common.CommonLibAutoConfiguration} —
 * services don't need to component-scan {@code dev.bored.common}.</p>
 *
 * @author Bored Software Developer
 * @since 2026-04-18
 */
@Slf4j
@RestControllerAdvice
public class CommonExceptionHandler {

    /** A body full of bad entries must not make a huge answer or log line, so only this many are named. */
    private static final int MAX_PROBLEMS_SHOWN = 5;

    /** Handles structured application exceptions. */
    @ExceptionHandler(GenericException.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(GenericException ex) {
        log.warn("Error [{}]: {}", ex.getStatus().value(), ex.getMessage());
        return ResponseEntity.status(ex.getStatus())
                .body(ErrorResponse.of(ex, null));
    }

    /** Bean validation failed on a {@code @Valid} request body: a 400 that names the fields, not a 500. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidBody(MethodArgumentNotValidException ex) {
        List<FieldError> problems = ex.getBindingResult().getFieldErrors();
        String details = problems.stream()
                .limit(MAX_PROBLEMS_SHOWN)
                .map(f -> f.getField() + " " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        if (problems.size() > MAX_PROBLEMS_SHOWN) {
            details += "; and " + (problems.size() - MAX_PROBLEMS_SHOWN) + " more";
        }
        log.warn("Invalid request body: {}", details);
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(400, "Bad Request", "Check the details you entered: " + details + ".", null));
    }

    /** The body was not readable JSON, or a value (date, number, enum) had the wrong form: a 400, not a 500. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadableBody(HttpMessageNotReadableException ex) {
        log.warn("Unreadable request body: {}", ex.getMessage());
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(400, "Bad Request",
                        "The request couldn\u2019t be read. Check dates (yyyy-mm-dd) and amounts.", null));
    }

    /**
     * Method security ({@code @PreAuthorize}) throws inside the controller, so without this the catch-all below would
     * answer 500. Who may do what is Spring Security's call: report it as the 403 it is.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied");
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of(403, "Forbidden", "Access denied", null));
    }

    /** Same reason: a missing or failed authentication raised by method security is a 401, not a 500. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuthentication(AuthenticationException ex) {
        log.warn("Authentication required");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErrorResponse.of(401, "Unauthorized", "Authentication required", null));
    }

    /** Fallback handler for unexpected runtime errors. */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntime(RuntimeException ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return ResponseEntity.internalServerError()
                .body(ErrorResponse.of(500, "Internal Server Error",
                        "An unexpected error occurred", null));
    }
}
