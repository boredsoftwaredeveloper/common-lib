package dev.bored.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class HttpRevocationStoreTest {

    private static final class MovableClock extends Clock {
        private Instant now = Instant.parse("2026-12-26T10:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final MovableClock clock = new MovableClock();
    private final AtomicInteger calls = new AtomicInteger();

    private HttpRevocationStore storeReturning(Supplier<List<String>> source) {
        return new HttpRevocationStore(() -> {
            calls.incrementAndGet();
            return source.get();
        }, Duration.ofSeconds(30), Duration.ofSeconds(10), clock);
    }

    @Test
    void knowsWhichSessionsAreRevoked() {
        HttpRevocationStore store = storeReturning(() -> List.of("a", "b"));

        assertThat(store.isRevoked("a")).isTrue();
        assertThat(store.isRevoked("c")).isFalse();
    }

    @Test
    void reusesTheListUntilItsTtlHasPassedThenPicksUpNewRevocations() {
        List<String> list = new java.util.ArrayList<>(List.of("a"));
        HttpRevocationStore store = storeReturning(() -> List.copyOf(list));
        assertThat(store.isRevoked("b")).isFalse();
        list.add("b");

        assertThat(store.isRevoked("b")).as("still cached").isFalse();
        clock.advance(Duration.ofSeconds(31));

        assertThat(store.isRevoked("b")).isTrue();
        assertThat(calls.get()).isEqualTo(2);
    }

    @Test
    void whenTheAuthServiceIsDownTheLastKnownListStaysAndRetriesAreSpaced() {
        boolean[] down = {false};
        HttpRevocationStore store = storeReturning(() -> {
            if (down[0]) {
                throw new IllegalStateException("auth down");
            }
            return List.of("a");
        });
        assertThat(store.isRevoked("a")).isTrue();
        down[0] = true;
        clock.advance(Duration.ofSeconds(31));

        assertThat(store.isRevoked("a")).as("fails open with the last known list").isTrue();
        assertThat(store.isRevoked("a")).isTrue();
        assertThat(calls.get()).as("one failed attempt, then backoff").isEqualTo(2);

        down[0] = false;
        clock.advance(Duration.ofSeconds(11));
        assertThat(store.isRevoked("a")).isTrue();
        assertThat(calls.get()).isEqualTo(3);
    }

    @Test
    void startsEmptyAndFailsOpenWhenTheVeryFirstFetchFails() {
        HttpRevocationStore store = storeReturning(() -> {
            throw new IllegalStateException("auth down");
        });

        assertThat(store.isRevoked("a")).isFalse();
    }

    @Test
    void aMissingBodyMeansNothingIsRevoked() {
        assertThat(storeReturning(List::of).isRevoked("a")).isFalse();
    }

    @Test
    void buildsAClientForAUrlWithoutCallingIt() {
        assertThat(HttpRevocationStore.forUrl(URI.create("http://localhost:1/api/revoked-sessions"), Duration.ofSeconds(30))).isNotNull();
    }

    @Test
    void readsTheListFromARealHttpEndpoint() throws Exception {
        com.sun.net.httpserver.HttpServer server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/revoked-sessions", exchange -> {
            byte[] body = "{\"sids\":[\"sid-1\",\"sid-2\"]}".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            HttpRevocationStore store = HttpRevocationStore.forUrl(
                    URI.create("http://localhost:" + server.getAddress().getPort() + "/api/revoked-sessions"), Duration.ofSeconds(30));

            assertThat(store.isRevoked("sid-1")).isTrue();
            assertThat(store.isRevoked("sid-3")).isFalse();
        } finally {
            server.stop(0);
        }
    }

    @Test
    void anEmptyJsonBodyOrAMissingSidsFieldMeansNothingIsRevoked() throws Exception {
        com.sun.net.httpserver.HttpServer server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/revoked-sessions", exchange -> {
            byte[] body = "{}".getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            HttpRevocationStore store = HttpRevocationStore.forUrl(
                    URI.create("http://localhost:" + server.getAddress().getPort() + "/api/revoked-sessions"), Duration.ofSeconds(30));

            assertThat(store.isRevoked("sid-1")).isFalse();
        } finally {
            server.stop(0);
        }
    }

    @Test
    void anUnreachableUrlFailsOpen() {
        HttpRevocationStore store = HttpRevocationStore.forUrl(URI.create("http://localhost:1/api/revoked-sessions"), Duration.ofSeconds(30));

        assertThat(store.isRevoked("a")).isFalse();
    }
}
