package dev.bored.common.exception;

import org.springframework.http.HttpStatus;

import java.io.Serial;

/**
 * The caller is not signed in, or the sign-in cannot be used (answers 401).
 *
 * @author Bored Software Developer
 * @since 2026-12-25
 */
public class UnauthorizedException extends GenericException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a sentence a person can act on (shown to the user as is)
     */
    public UnauthorizedException(String message) {
        super(message, HttpStatus.UNAUTHORIZED);
    }
}
