package com.tokooos.shared.application.aspect;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Records that a handler ran, how long it took, and how it ended.
 *
 * <p>
 * The arguments are never logged. A sign in command carries a password and a
 * verification command carries a one-time code, and a log is widely readable
 * and kept for a long time.
 */
@Aspect
@Component
@Order(LoggingAspect.ORDER)
@Slf4j
public class LoggingAspect {

    /**
     * After validation, so a rejected input is never reported as a run.
     */
    public static final int ORDER = 20;

    /**
     * Past this, a handler is slow enough that somebody should look at it.
     */
    private static final long SLOW_MILLIS = 3_000;

    /**
     * Times the handler and records its outcome.
     *
     * @param joinPoint the handler call being intercepted
     * @return whatever the handler returned
     * @throws Throwable whatever the handler threw
     */
    @Around("com.tokooos.shared.application.aspect.HandlerPointcuts.anyHandler()")
    public Object logOutcome(ProceedingJoinPoint joinPoint) throws Throwable {
        String handler = joinPoint
                .getSignature()
                .getDeclaringType()
                .getSimpleName();

        long startedAt = System.nanoTime();

        try {
            Object result = joinPoint.proceed();
            long elapsed = elapsedMillis(startedAt);

            if (elapsed > SLOW_MILLIS) {
                log.warn("{} succeeded in {}ms, which is slow", handler, elapsed);
            } else {
                log.info("{} succeeded in {}ms", handler, elapsed);
            }

            return result;
        } catch (Throwable failure) {
            log.warn(
                    "{} failed with {} in {}ms",
                    handler,
                    failure.getClass().getSimpleName(),
                    elapsedMillis(startedAt));

            throw failure;
        }
    }

    /**
     * Converts the elapsed time into something a log can read.
     *
     * @param startedAt the reading taken before the handler ran
     * @return how long the handler took, in milliseconds
     */
    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000;
    }
}
