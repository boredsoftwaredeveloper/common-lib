package dev.bored.common.exception;

import org.springframework.http.HttpStatus;

import java.io.Serial;

/**
 * The request is well-formed but its content is not acceptable (answers 400).
 *
 * @author Bored Software Developer
 * @since 2026-12-25
 */
public class InvalidRequestException extends GenericException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message a sentence a person can act on (shown to the user as is)
     */
    public InvalidRequestException(String message) {
        super(message, HttpStatus.BAD_REQUEST);
    }
}
