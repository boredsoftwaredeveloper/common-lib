package dev.bored.common;

import dev.bored.common.exception.CommonExceptionHandler;
import dev.bored.common.exception.DataConflictExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class CommonLibAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(CommonLibAutoConfiguration.class));

    @Test
    void registersBothHandlersForServletServicesWithSpringTx() {
        runner.run(ctx -> {
            assertThat(ctx).hasSingleBean(CommonExceptionHandler.class);
            assertThat(ctx).hasSingleBean(DataConflictExceptionHandler.class);
        });
    }

    @Test
    void aServiceCanReplaceTheConflictHandler() {
        runner.withBean(DataConflictExceptionHandler.class, DataConflictExceptionHandler::new)
                .run(ctx -> assertThat(ctx).hasSingleBean(DataConflictExceptionHandler.class));
    }
}
