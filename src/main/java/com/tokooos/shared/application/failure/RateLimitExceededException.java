package com.tokooos.shared.application.failure;

import java.time.Duration;

/**
 * Raised when something has been attempted too often.
 *
 * <p>
 * Carries when to try again, because a client that does not know will either
 * retry immediately and stay blocked, or give up on an attempt that would have
 * succeeded a moment later.
 */
public class RateLimitExceededException extends RuntimeException {

    /**
     * How long the caller should wait before trying again.
     */
    private final Duration retryAfter;

    /**
     * Creates the failure for an attempt that exceeded its limit.
     *
     * @param bucket the limit that was reached
     * @param retryAfter how long to wait before trying again
     */
    public RateLimitExceededException(String bucket, Duration retryAfter) {
        super("Too many attempts against " + bucket + ".");
        this.retryAfter = retryAfter;
    }

    /**
     * Returns how long the caller should wait.
     *
     * @return the wait before another attempt is accepted
     */
    public Duration retryAfter() {
        return retryAfter;
    }
}
