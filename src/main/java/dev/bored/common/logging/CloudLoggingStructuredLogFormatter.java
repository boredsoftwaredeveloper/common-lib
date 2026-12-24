package dev.bored.common.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.pattern.ThrowableProxyConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import dev.bored.common.util.StringUtils;
import org.springframework.boot.json.JsonWriter;
import org.springframework.boot.logging.structured.StructuredLogFormatter;
import org.springframework.core.env.Environment;

/**
 * Structured console log format that Google Cloud Logging understands natively. Enable it with
 * {@code logging.structured.format.console=dev.bored.common.logging.CloudLoggingStructuredLogFormatter}
 * (the services read it from {@code LOG_FORMAT}).
 * <p>
 * Cloud Logging reads {@code severity} (not ECS's {@code log.level}), so entries are filterable and coloured by
 * level. An exception's stack trace is appended to {@code message}, which is what Error Reporting groups on.
 * When the MDC carries a {@code traceId} and {@code GOOGLE_CLOUD_PROJECT} is set, the entry is linked to its
 * trace through {@code logging.googleapis.com/trace}.
 * </p>
 *
 * @author Bored Software Developer
 * @since 2026-12-24
 */
public class CloudLoggingStructuredLogFormatter implements StructuredLogFormatter<ILoggingEvent> {

    private static final String TRACE_ID = "traceId";
    private static final String SPAN_ID = "spanId";
    private static final String PROJECT_PROPERTY = "GOOGLE_CLOUD_PROJECT";

    private final ThrowableProxyConverter throwableConverter;
    private final String project;
    private final JsonWriter<ILoggingEvent> writer;

    /** Boot instantiates the formatter reflectively and supplies both arguments. */
    public CloudLoggingStructuredLogFormatter(ThrowableProxyConverter throwableConverter, Environment environment) {
        this.throwableConverter = throwableConverter;
        this.project = environment.getProperty(PROJECT_PROPERTY);
        this.writer = JsonWriter.<ILoggingEvent>of(members -> {
            members.add("severity", event -> severity(event.getLevel()));
            members.add("time", ILoggingEvent::getInstant);
            members.add("message", this::message);
            members.add("logger", ILoggingEvent::getLoggerName);
            members.add("thread", ILoggingEvent::getThreadName);
            members.add("logging.googleapis.com/trace", this::trace).whenNotNull();
            members.add("logging.googleapis.com/spanId", event -> event.getMDCPropertyMap().get(SPAN_ID)).whenNotNull();
        });
    }

    @Override
    public String format(ILoggingEvent event) {
        return writer.writeToString(event) + System.lineSeparator();
    }

    private String message(ILoggingEvent event) {
        String stackTrace = throwableConverter.convert(event);
        return StringUtils.isBlank(stackTrace)
                ? event.getFormattedMessage()
                : event.getFormattedMessage() + "\n" + stackTrace.stripTrailing();
    }

    private String trace(ILoggingEvent event) {
        String traceId = event.getMDCPropertyMap().get(TRACE_ID);
        return StringUtils.isBlank(traceId) || StringUtils.isBlank(project)
                ? null
                : "projects/" + project + "/traces/" + traceId;
    }

    private static String severity(Level level) {
        return switch (level.toInt()) {
            case Level.ERROR_INT -> "ERROR";
            case Level.WARN_INT -> "WARNING";
            case Level.INFO_INT -> "INFO";
            default -> "DEBUG";
        };
    }
}
