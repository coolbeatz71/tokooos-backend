package com.tokooos.testsupport;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * A clock a test moves on purpose.
 *
 * <p>
 * Anything that stamps a row or expires a token is arithmetic on an instant,
 * and a test that waits for the real clock to move is both slow and flaky.
 * This makes the passage of time an instruction instead.
 */
public final class MutableClock extends Clock {

    /**
     * Where the clock currently stands.
     */
    private Instant now;

    /**
     * Creates a clock standing at the given moment.
     *
     * @param start the moment to begin at
     */
    public MutableClock(Instant start) {
        this.now = start;
    }

    /**
     * Moves the clock forward.
     *
     * @param amount how far forward to move
     */
    public void advanceBy(Duration amount) {
        this.now = now.plus(amount);
    }

    /**
     * Returns the zone, which is always UTC.
     *
     * @return the UTC offset
     */
    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    /**
     * Refuses to be moved to another zone.
     *
     * <p>
     * Everything stored is UTC, so a zoned copy would only let a test prove
     * something the application never does.
     *
     * @param zone the requested zone
     * @return never returns
     */
    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException("Everything is stored in UTC.");
    }

    /**
     * Returns where the clock stands.
     *
     * @return the current moment
     */
    @Override
    public Instant instant() {
        return now;
    }
}
