package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.RateLimitExceededException;
import com.tokooos.shared.presentation.error.ErrorCode;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Speaks for a caller who has tried too often.
 *
 * <p>
 * The wait is carried so a client can stop rather than keep asking, which
 * is the only thing that makes the limit work.
 */
@Component
public class RateLimitStrategy implements FailureStrategy {

    /**
     * Reports whether this strategy speaks for a failure.
     *
     * @param failure the failure that reached the edge
     * @return true when it is a drained bucket
     */
    @Override
    public boolean handles(Throwable failure) {
        return failure instanceof RateLimitExceededException;
    }

    /**
     * Returns the code a client branches on.
     *
     * @return RATE_LIMITED
     */
    @Override
    public ErrorCode code() {
        return ErrorCode.RATE_LIMITED;
    }

    /**
     * Returns what this failure carries beyond the four every error has.
     *
     * @param failure the failure that reached the edge
     * @return how many seconds to wait
     */
    @Override
    public Map<String, Object> details(Throwable failure) {
        return Map.of("retryAfterSeconds", ((RateLimitExceededException) failure).retryAfter().toSeconds());
    }
}
