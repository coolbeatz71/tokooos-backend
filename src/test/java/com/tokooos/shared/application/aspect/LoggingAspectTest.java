package com.tokooos.shared.application.aspect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/**
 * Covers what reaches the log when a handler runs.
 *
 * <p>
 * The argument test is the one that matters: a sign in command carries a
 * password and a verification command carries a one-time code, and a log is
 * widely readable and kept for a long time.
 */
class LoggingAspectTest {

    /**
     * Long enough to cross the aspect's threshold without slowing the suite.
     */
    private static final long SLOW_ENOUGH_MILLIS = 3_010;

    /**
     * Collects what the aspect logged, so the test can read it back.
     */
    private final ListAppender<ILoggingEvent> recorded = new ListAppender<>();

    /**
     * The aspect under test.
     */
    private final LoggingAspect aspect = new LoggingAspect();

    /**
     * Attaches the recorder before each case.
     */
    @BeforeEach
    void listenToTheAspect() {
        recorded.start();
        ((Logger) LoggerFactory.getLogger(LoggingAspect.class)).addAppender(recorded);
    }

    /**
     * Detaches the recorder so cases cannot see each other's output.
     */
    @AfterEach
    void stopListening() {
        ((Logger) LoggerFactory.getLogger(LoggingAspect.class)).detachAppender(recorded);
    }

    /**
     * Confirms a successful run is recorded with the handler's name.
     *
     * @throws Throwable when the join point does
     */
    @Test
    void recordsThatAHandlerSucceeded() throws Throwable {
        ProceedingJoinPoint joinPoint = joinPointReturning("handled");

        assertThat(aspect.logOutcome(joinPoint)).isEqualTo("handled");
        assertThat(messages()).singleElement().asString().contains("ClientSignInHandler", "succeeded");
    }

    /**
     * Confirms a failure is recorded and then rethrown unchanged.
     *
     * @throws Throwable when the join point does
     */
    @Test
    void recordsAFailureAndLetsItThrough() throws Throwable {
        ProceedingJoinPoint joinPoint = joinPointReturning("ignored");
        when(joinPoint.proceed()).thenThrow(new IllegalStateException("no"));

        assertThatThrownBy(() -> aspect.logOutcome(joinPoint)).isInstanceOf(IllegalStateException.class);
        assertThat(messages()).singleElement().asString().contains("failed", "IllegalStateException");
    }

    /**
     * Confirms a handler that runs long is reported as slow rather than fine.
     *
     * @throws Throwable when the join point does
     */
    @Test
    void reportsASlowHandlerAsSlow() throws Throwable {
        ProceedingJoinPoint joinPoint = joinPointReturning("handled");
        when(joinPoint.proceed()).then(invocation -> {
            Thread.sleep(SLOW_ENOUGH_MILLIS);
            return "handled";
        });

        aspect.logOutcome(joinPoint);

        assertThat(messages()).singleElement().asString().contains("which is slow");
    }

    /**
     * Confirms nothing the caller passed reaches the log.
     *
     * @throws Throwable when the join point does
     */
    @Test
    void neverRecordsWhatTheHandlerWasCalledWith() throws Throwable {
        ProceedingJoinPoint joinPoint = joinPointReturning("handled");
        when(joinPoint.getArgs()).thenReturn(new Object[]{"correct horse battery staple"});

        aspect.logOutcome(joinPoint);

        assertThat(messages()).noneMatch(message -> message.contains("correct horse battery staple"));
    }

    /**
     * Builds a join point that names a handler and returns a value.
     *
     * @param result what the intercepted handler returns
     * @return a join point the aspect can time
     * @throws Throwable when the stub does
     */
    private ProceedingJoinPoint joinPointReturning(String result) throws Throwable {
        Signature signature = mock(Signature.class);
        when(signature.getDeclaringType()).then(invocation -> ClientSignInHandler.class);

        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(joinPoint.proceed()).thenReturn(result);
        return joinPoint;
    }

    /**
     * Returns what the aspect logged, as plain text.
     *
     * @return the formatted messages, in order
     */
    private java.util.List<String> messages() {
        return recorded.list.stream().map(ILoggingEvent::getFormattedMessage).toList();
    }

    /**
     * A handler name the test asserts on, standing in for a real slice.
     */
    private static final class ClientSignInHandler {
    }
}
