package dev.bored.common.exception;

import org.springframework.http.HttpStatus;

import java.io.Serial;

/**
 * The requested thing does not exist, or the caller may not know that it does (answers 404).
 *
 * @author Bored Software Developer
 * @since 2026-12-25
 */
public class NotFoundException extends GenericException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a sentence a person can act on (shown to the user as is)
     */
    public NotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }
}
