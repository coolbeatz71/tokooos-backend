package com.tokooos.shared.application.failure;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/**
 * Covers the failure raised when a bucket has been drained.
 *
 * <p>
 * The wait is carried as a duration rather than an instant, so the edge can
 * render it without knowing when the window opened and a client never has to
 * reconcile its clock with the server's.
 */
class RateLimitExceededExceptionTest {

    /**
     * Confirms the message names the bucket rather than the caller.
     */
    @Test
    void namesTheBucketThatRanOut() {
        assertThat(new RateLimitExceededException("sign-in", Duration.ofSeconds(30)))
                .hasMessage("Too many attempts against sign-in.");
    }

    /**
     * Confirms the wait is carried for the edge to render.
     */
    @Test
    void carriesHowLongToWait() {
        RateLimitExceededException failure = new RateLimitExceededException("sign-in", Duration.ofSeconds(30));

        assertThat(failure.retryAfter()).isEqualTo(Duration.ofSeconds(30));
    }
}
