package dev.bored.common.security;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Refuses access tokens whose session has been revoked. Spring Boot adds every {@code OAuth2TokenValidator<Jwt>} bean
 * to the decoder it builds from {@code spring.security.oauth2.resourceserver.jwt.*}, next to the signature, expiry,
 * issuer and audience checks, so services need no code to use it.
 *
 * @author Bored Software Developer
 * @since 2026-12-26
 */
public class RevokedSessionValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error REVOKED = new OAuth2Error("invalid_token", "The session has been revoked", null);

    private final RevocationStore store;

    public RevokedSessionValidator(RevocationStore store) {
        this.store = store;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        String sid = jwt.getClaimAsString(JwtConstants.CLAIM_SID);
        if (sid != null && store.isRevoked(sid)) {
            return OAuth2TokenValidatorResult.failure(REVOKED);
        }
        return OAuth2TokenValidatorResult.success();
    }
}
