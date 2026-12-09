package com.tokooos.testsupport;

import java.time.Clock;
import java.time.Instant;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Replaces the application clock with one a test can move.
 *
 * <p>
 * Imported only by the tests that need time to pass, so everything else keeps
 * the real clock and nothing is quietly frozen.
 */
@TestConfiguration(proxyBeanMethods = false)
public class MovableTime {

    /**
     * The moment every test using this configuration starts from.
     *
     * <p>
     * Deliberately inside a millisecond, because the database keeps
     * microseconds. A page marker that rounds to the millisecond hides every
     * row written in the remainder, and a round moment would never show it.
     */
    private static final Instant START = Instant.parse("2026-01-01T00:00:00.000166Z");

    /**
     * Supplies the clock in place of the application's.
     *
     * @return a clock standing at a fixed, known moment
     */
    @Bean
    @Primary
    Clock movableClock() {
        return new MutableClock(START);
    }
}
