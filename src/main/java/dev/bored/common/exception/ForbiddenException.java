package dev.bored.common.exception;

import org.springframework.http.HttpStatus;

import java.io.Serial;

/**
 * The caller is signed in but may not do this (answers 403).
 *
 * @author Bored Software Developer
 * @since 2026-12-25
 */
public class ForbiddenException extends GenericException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a sentence a person can act on (shown to the user as is)
     */
    public ForbiddenException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }
}
