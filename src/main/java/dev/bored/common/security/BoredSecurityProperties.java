package dev.bored.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.net.URI;
import java.time.Duration;

/**
 * Resource-server settings shared by the services.
 * <pre>
 * bored:
 *   security:
 *     revocation:
 *       url: https://auth.example.com/api/revoked-sessions   # leave unset to switch revocation checks off
 *       cache-ttl: 30s
 * </pre>
 *
 * @param revocation where to read the revoked-session list from
 * @author Bored Software Developer
 * @since 2026-12-26
 */
@ConfigurationProperties(prefix = "bored.security")
public record BoredSecurityProperties(@DefaultValue Revocation revocation) {

    /**
     * @param url      the auth service's {@code /api/revoked-sessions} endpoint; no URL means no revocation checks
     * @param cacheTtl how long the list is reused before it is fetched again
     */
    public record Revocation(URI url, @DefaultValue("30s") Duration cacheTtl) {
    }
}
