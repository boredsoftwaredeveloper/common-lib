package dev.bored.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class RevokedSessionValidatorTest {

    private final RevokedSessionValidator validator = new RevokedSessionValidator(sid -> sid.equals("revoked-1"));

    private static Jwt jwt(Map<String, Object> claims) {
        return Jwt.withTokenValue("t").header("alg", "ES256").subject("user-1").claims(c -> c.putAll(claims))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    }

    @Test
    void aTokenOfARevokedSessionIsRefused() {
        OAuth2TokenValidatorResult result = validator.validate(jwt(Map.of("sid", "revoked-1")));

        assertThat(result.hasErrors()).isTrue();
        assertThat(result.getErrors()).singleElement().satisfies(error -> {
            assertThat(error.getErrorCode()).isEqualTo("invalid_token");
            assertThat(error.getDescription()).isEqualTo("The session has been revoked");
        });
    }

    @Test
    void aTokenOfAnotherSessionOrWithoutASessionPasses() {
        assertThat(validator.validate(jwt(Map.of("sid", "other"))).hasErrors()).isFalse();
        assertThat(validator.validate(jwt(Map.of("email", "a@b.co"))).hasErrors()).isFalse();
    }
}
