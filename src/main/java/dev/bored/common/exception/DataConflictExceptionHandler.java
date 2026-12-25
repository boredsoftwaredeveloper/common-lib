package dev.bored.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Answers 409 when the database rejects a write (duplicate key, constraint) instead of leaking a 500.
 * <p>
 * Kept apart from {@link CommonExceptionHandler} because it needs spring-tx on the classpath; it is registered only
 * for services that have it (see {@link dev.bored.common.CommonLibAutoConfiguration}).
 * </p>
 *
 * @author Bored Software Developer
 * @since 2026-12-25
 */
@Slf4j
@RestControllerAdvice
public class DataConflictExceptionHandler {

    /** A database constraint was violated: tell the caller to refresh, reveal nothing about the schema. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation", ex);
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.of(409, "Conflict",
                        "That conflicts with existing data. Refresh and try again.", null));
    }
}
