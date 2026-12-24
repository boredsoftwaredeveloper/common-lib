package dev.bored.common.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Keeps a copy of the auth service's revoked-session list ({@code GET /api/revoked-sessions}) and refreshes it at most
 * once per {@code ttl}, so a revoked session is refused everywhere within about that long. The list is tiny (only
 * sessions revoked within the access-token lifetime), and it holds random session ids, nothing about people.
 * <p>
 * Failure mode: if the auth service cannot be reached the last known list stays in use and the next attempt waits
 * {@code failureBackoff}. This fails open on purpose: access tokens expire after 15 minutes anyway, and an auth outage
 * must not take every other service down with it. Each failure is logged.
 * </p>
 *
 * @author Bored Software Developer
 * @since 2026-12-26
 */
@Slf4j
public class HttpRevocationStore implements RevocationStore {

    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(2);

    private final Supplier<List<String>> source;
    private final Duration ttl;
    private final Duration failureBackoff;
    private final Clock clock;

    private volatile Set<String> revoked = Set.of();
    private volatile Instant nextRefresh = Instant.MIN;

    public HttpRevocationStore(Supplier<List<String>> source, Duration ttl, Duration failureBackoff, Clock clock) {
        this.source = source;
        this.ttl = ttl;
        this.failureBackoff = failureBackoff;
        this.clock = clock;
    }

    /** A store that reads the list from {@code url} with short timeouts. */
    public static HttpRevocationStore forUrl(URI url, Duration ttl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(HTTP_TIMEOUT);
        factory.setReadTimeout(HTTP_TIMEOUT);
        RestClient client = RestClient.builder().requestFactory(factory).build();
        Supplier<List<String>> fetch = () -> {
            Response body = client.get().uri(url).retrieve().body(Response.class);
            return body == null || body.sids() == null ? List.of() : body.sids();
        };
        return new HttpRevocationStore(fetch, ttl, Duration.ofSeconds(10), Clock.systemUTC());
    }

    @Override
    public boolean isRevoked(String sid) {
        refreshIfStale();
        return revoked.contains(sid);
    }

    private void refreshIfStale() {
        if (clock.instant().isBefore(nextRefresh)) {
            return;
        }
        synchronized (this) {
            if (clock.instant().isBefore(nextRefresh)) {
                return;
            }
            try {
                revoked = Set.copyOf(source.get());
                nextRefresh = clock.instant().plus(ttl);
            } catch (RuntimeException e) {
                nextRefresh = clock.instant().plus(failureBackoff);
                log.warn("Could not refresh the revoked-session list ({}); using the last known list for {} s",
                        e.getClass().getSimpleName(), failureBackoff.toSeconds());
            }
        }
    }

    /** Shape of the auth service's answer. */
    record Response(List<String> sids) {
    }
}
