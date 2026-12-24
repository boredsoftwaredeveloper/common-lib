package dev.bored.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

class CommonSecurityAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(CommonSecurityAutoConfiguration.class));

    private static Jwt jwt(Map<String, Object> claims) {
        return Jwt.withTokenValue("t").header("alg", "ES256").subject("user-1").claims(c -> c.putAll(claims))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
    }

    @Test
    void rolesBecomeRolePrefixedAuthorities() {
        runner.run(context -> {
            JwtAuthenticationConverter converter = context.getBean(JwtAuthenticationConverter.class);

            List<String> authorities = converter.convert(jwt(Map.of("roles", List.of("OWNER", "USER")))).getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority).toList();

            assertThat(authorities).containsExactlyInAnyOrder("ROLE_OWNER", "ROLE_USER");
        });
    }

    @Test
    void aTokenWithoutRolesGetsNoAuthorities() {
        runner.run(context -> assertThat(context.getBean(JwtAuthenticationConverter.class)
                .convert(jwt(Map.of("email", "a@b.co"))).getAuthorities()).isEmpty());
    }

    @Test
    void aServiceCanReplaceTheConverter() {
        runner.withUserConfiguration(CustomConverter.class).run(context ->
                assertThat(context.getBean(JwtAuthenticationConverter.class)).isSameAs(CustomConverter.INSTANCE));
    }

    @Test
    void withoutARevocationUrlThereIsNoStoreAndNoValidator() {
        runner.run(context -> {
            assertThat(context).doesNotHaveBean(RevocationStore.class);
            assertThat(context).doesNotHaveBean(RevokedSessionValidator.class);
        });
    }

    @Test
    void withARevocationUrlTheStoreAndTheValidatorAreCreated() {
        runner.withPropertyValues("bored.security.revocation.url=http://localhost:1/api/revoked-sessions").run(context -> {
            assertThat(context).hasSingleBean(HttpRevocationStore.class);
            assertThat(context).hasSingleBean(RevokedSessionValidator.class);
        });
    }

    @Test
    void aServiceCanProvideItsOwnStoreWhichTheValidatorThenUses() {
        runner.withUserConfiguration(CustomStore.class).run(context -> {
            assertThat(context).hasSingleBean(RevokedSessionValidator.class);
            assertThat(context.getBean(RevokedSessionValidator.class)
                    .validate(jwt(Map.of("sid", "revoked-1"))).hasErrors()).isTrue();
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomConverter {
        static final JwtAuthenticationConverter INSTANCE = new JwtAuthenticationConverter();

        @Bean
        JwtAuthenticationConverter jwtAuthenticationConverter() {
            return INSTANCE;
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomStore {
        @Bean
        RevocationStore revocationStore() {
            return sid -> sid.equals("revoked-1");
        }
    }
}
