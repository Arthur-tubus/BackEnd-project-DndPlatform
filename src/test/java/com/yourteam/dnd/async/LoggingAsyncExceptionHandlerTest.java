package com.yourteam.dnd.async;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class LoggingAsyncExceptionHandlerTest {

    private final LoggingAsyncExceptionHandler handler = new LoggingAsyncExceptionHandler();

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    static class Fixtures {
        void sendMail() {
        }
    }

    @BeforeEach
    void attachAppender() {
        logger = (Logger) LoggerFactory.getLogger(LoggingAsyncExceptionHandler.class);
        appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detachAppender() {
        logger.detachAppender(appender);
    }

    @Test
    void handleUncaughtException_asyncMethodFailed_logsErrorWithMethodNameAndCause() throws Exception {
        // Arrange
        Method method = Fixtures.class.getDeclaredMethod("sendMail");

        // Act
        handler.handleUncaughtException(new IllegalStateException("smtp down"), method);

        // Assert
        assertThat(appender.list).hasSize(1);
        ILoggingEvent event = appender.list.get(0);
        assertThat(event.getLevel()).isEqualTo(Level.ERROR);
        assertThat(event.getFormattedMessage()).contains("sendMail").contains("smtp down");
        assertThat(event.getThrowableProxy()).isNotNull();
    }
}
