package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.RateLimitExceededException;
import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
import org.springframework.graphql.execution.ErrorType;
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
     * What a person reads, in the language they asked for.
     */
    private final SharedFailureMessage wording;

    /**
     * Creates the strategy over the wording it hands out.
     *
     * @param wording what a person reads
     */
    public RateLimitStrategy(SharedFailureMessage wording) {
        this.wording = wording;
    }

    /**
     * Returns the failure this strategy speaks for.
     *
     * @return the drained bucket
     */
    @Override
    public Class<? extends Throwable> failure() {
        return RateLimitExceededException.class;
    }

    /**
     * Returns how the framework reports this kind of failure.
     *
     * @return BAD_REQUEST
     */
    @Override
    public ErrorType classification() {
        return ErrorType.BAD_REQUEST;
    }

    /**
     * Returns what a person reads, which never names the bucket.
     *
     * <p>
     * The failure's own message names which limit was reached, which is a
     * fact about how this server is configured rather than something the
     * caller can act on. It stays on the failure for the log.
     *
     * @param thrown the failure that reached the edge
     * @return a sentence saying when to come back
     */
    @Override
    public String message(Throwable thrown) {
        return wording.tooManyAttempts(((RateLimitExceededException) thrown).retryAfter().toSeconds());
    }

    /**
     * Returns what this failure carries beyond the three every error has.
     *
     * @param thrown the failure that reached the edge
     * @return how many seconds to wait
     */
    @Override
    public Map<String, Object> details(Throwable thrown) {
        return Map.of("retryAfterSeconds", ((RateLimitExceededException) thrown).retryAfter().toSeconds());
    }
}
