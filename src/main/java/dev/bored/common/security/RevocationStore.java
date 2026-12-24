package dev.bored.common.security;

/**
 * Answers whether a session (the {@code sid} claim of an access token) has been revoked by the auth service.
 *
 * @author Bored Software Developer
 * @since 2026-12-26
 */
@FunctionalInterface
public interface RevocationStore {

    /**
     * @param sid session id from the token
     * @return {@code true} if tokens of this session must be refused
     */
    boolean isRevoked(String sid);
}
