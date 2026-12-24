package dev.bored.common.security;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Servlet resource-server building blocks for the services that validate the auth service's tokens:
 * <ul>
 *   <li>a {@link JwtAuthenticationConverter} that turns the {@code roles} claim into {@code ROLE_*} authorities, so
 *       {@code hasRole('OWNER')} works (Spring Security's own converter classes, only configured);</li>
 *   <li>when {@code bored.security.revocation.url} is set, a {@link RevokedSessionValidator} that Spring Boot adds to
 *       the auto-configured {@code JwtDecoder}.</li>
 * </ul>
 * Signature, expiry, issuer and audience stay with Spring Boot's own properties
 * ({@code spring.security.oauth2.resourceserver.jwt.*}); nothing here replaces the decoder.
 *
 * @author Bored Software Developer
 * @since 2026-12-26
 */
@AutoConfiguration
@ConditionalOnClass({JwtAuthenticationConverter.class, WebMvcConfigurer.class})
@EnableConfigurationProperties(BoredSecurityProperties.class)
public class CommonSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(JwtConstants.CLAIM_ROLES);
        authorities.setAuthorityPrefix(JwtConstants.AUTHORITY_PREFIX);
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    @Bean
    @ConditionalOnMissingBean(RevocationStore.class)
    @ConditionalOnProperty(prefix = "bored.security.revocation", name = "url")
    public RevocationStore revocationStore(BoredSecurityProperties properties) {
        BoredSecurityProperties.Revocation revocation = properties.revocation();
        return HttpRevocationStore.forUrl(revocation.url(), revocation.cacheTtl());
    }

    @Bean
    @ConditionalOnBean(RevocationStore.class)
    @ConditionalOnMissingBean
    public RevokedSessionValidator revokedSessionValidator(RevocationStore store) {
        return new RevokedSessionValidator(store);
    }
}
