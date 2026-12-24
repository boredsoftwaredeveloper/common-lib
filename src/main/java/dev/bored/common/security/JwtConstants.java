package dev.bored.common.security;

/**
 * JWT-related constants shared across services.
 *
 * @author Bored Software Developer
 * @since 2026-02-15
 */
public final class JwtConstants {

    private JwtConstants() { }

    /** Standard Authorization header name. */
    public static final String AUTH_HEADER = "Authorization";

    /** Bearer token prefix. */
    public static final String BEARER_PREFIX = "Bearer ";

    /** JWT claim key for roles. */
    public static final String CLAIM_ROLES = "roles";

    /** JWT claim key for email. */
    public static final String CLAIM_EMAIL = "email";

    /** JWT claim key for name. */
    public static final String CLAIM_NAME = "name";

    /** JWT claim key for the session id the auth service puts in every access token. */
    public static final String CLAIM_SID = "sid";

    /** JWT claim key telling whether the account's email address has been verified. */
    public static final String CLAIM_EMAIL_VERIFIED = "email_verified";

    /** Role of the site owner (the only one allowed to change portfolio content). */
    public static final String ROLE_OWNER = "OWNER";

    /** Role of every registered account. */
    public static final String ROLE_USER = "USER";

    /** Prefix Spring Security expects on authorities that are used as roles ({@code hasRole('OWNER')}). */
    public static final String AUTHORITY_PREFIX = "ROLE_";
}
