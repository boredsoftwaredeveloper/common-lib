package dev.bored.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.pattern.ThrowableProxyConverter;
import ch.qos.logback.classic.spi.LoggingEvent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class CloudLoggingStructuredLogFormatterTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private Logger logger;
    private ThrowableProxyConverter converter;

    @BeforeEach
    void setUp() {
        logger = new LoggerContext().getLogger("dev.bored.Example");
        converter = new ThrowableProxyConverter();
        converter.start();
    }

    private LoggingEvent event(Level level, String message, Throwable error, Map<String, String> mdc) {
        LoggingEvent event = new LoggingEvent(Logger.FQCN, logger, level, message, error, null);
        event.setInstant(Instant.parse("2026-12-24T10:00:00.123Z"));
        event.setMDCPropertyMap(mdc);
        return event;
    }

    private JsonNode format(CloudLoggingStructuredLogFormatter formatter, LoggingEvent event) throws Exception {
        String line = formatter.format(event);
        assertThat(line.stripTrailing()).doesNotContain("\n");
        return JSON.readTree(line);
    }

    private CloudLoggingStructuredLogFormatter formatter(String project) {
        MockEnvironment environment = new MockEnvironment();
        if (project != null) {
            environment.setProperty("GOOGLE_CLOUD_PROJECT", project);
        }
        return new CloudLoggingStructuredLogFormatter(converter, environment);
    }

    @Test
    void mapsLogbackLevelsToCloudLoggingSeverities() throws Exception {
        CloudLoggingStructuredLogFormatter formatter = formatter(null);

        assertThat(format(formatter, event(Level.ERROR, "m", null, Map.of())).get("severity").asText()).isEqualTo("ERROR");
        assertThat(format(formatter, event(Level.WARN, "m", null, Map.of())).get("severity").asText()).isEqualTo("WARNING");
        assertThat(format(formatter, event(Level.INFO, "m", null, Map.of())).get("severity").asText()).isEqualTo("INFO");
        assertThat(format(formatter, event(Level.DEBUG, "m", null, Map.of())).get("severity").asText()).isEqualTo("DEBUG");
        assertThat(format(formatter, event(Level.TRACE, "m", null, Map.of())).get("severity").asText()).isEqualTo("DEBUG");
    }

    @Test
    void writesMessageTimeLoggerAndThread() throws Exception {
        JsonNode entry = format(formatter(null), event(Level.INFO, "hello world", null, Map.of()));

        assertThat(entry.get("message").asText()).isEqualTo("hello world");
        assertThat(entry.get("time").asText()).isEqualTo("2026-12-24T10:00:00.123Z");
        assertThat(entry.get("logger").asText()).isEqualTo("dev.bored.Example");
        assertThat(entry.has("thread")).isTrue();
    }

    @Test
    void appendsTheStackTraceToTheMessageSoErrorReportingCanGroupIt() throws Exception {
        LoggingEvent event = event(Level.ERROR, "request failed", new IllegalStateException("boom"), Map.of());

        String message = format(formatter(null), event).get("message").asText();

        assertThat(message).startsWith("request failed\njava.lang.IllegalStateException: boom")
                .contains("\tat dev.bored.common.logging.CloudLoggingStructuredLogFormatterTest");
    }

    @Test
    void escapesQuotesAndNewlinesInTheMessageSoTheEntryStaysOneLine() throws Exception {
        JsonNode entry = format(formatter(null), event(Level.INFO, "say \"hi\"\nsecond line", null, Map.of()));

        assertThat(entry.get("message").asText()).isEqualTo("say \"hi\"\nsecond line");
    }

    @Test
    void linksTheEntryToItsTraceWhenTheTraceIdAndProjectAreKnown() throws Exception {
        JsonNode entry = format(formatter("my-project"),
                event(Level.INFO, "m", null, Map.of("traceId", "abc123", "spanId", "span9")));

        assertThat(entry.get("logging.googleapis.com/trace").asText()).isEqualTo("projects/my-project/traces/abc123");
        assertThat(entry.get("logging.googleapis.com/spanId").asText()).isEqualTo("span9");
    }

    @Test
    void omitsTraceFieldsWithoutATraceIdOrWithoutAProject() throws Exception {
        JsonNode noTrace = format(formatter("my-project"), event(Level.INFO, "m", null, Map.of()));
        JsonNode noProject = format(formatter(null), event(Level.INFO, "m", null, Map.of("traceId", "abc123")));

        assertThat(noTrace.has("logging.googleapis.com/trace")).isFalse();
        assertThat(noTrace.has("logging.googleapis.com/spanId")).isFalse();
        assertThat(noProject.has("logging.googleapis.com/trace")).isFalse();
    }
}
