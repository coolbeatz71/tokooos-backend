package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.BadRequestException;
import com.tokooos.shared.presentation.error.ErrorCode;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Speaks for input that is wrong beyond what validation expresses.
 *
 * <p>
 * The field is named so a form can mark its own input rather than showing
 * one refusal at the top and leaving the person to guess.
 */
@Component
public class BadRequestStrategy implements FailureStrategy {

    /**
     * Reports whether this strategy speaks for a failure.
     *
     * @param failure the failure that reached the edge
     * @return true when it is a refused input
     */
    @Override
    public boolean handles(Throwable failure) {
        return failure instanceof BadRequestException;
    }

    /**
     * Returns the code a client branches on.
     *
     * @return BAD_REQUEST
     */
    @Override
    public ErrorCode code() {
        return ErrorCode.BAD_REQUEST;
    }

    /**
     * Returns what this failure carries beyond the four every error has.
     *
     * @param failure the failure that reached the edge
     * @return the field that was wrong
     */
    @Override
    public Map<String, Object> details(Throwable failure) {
        return Map.of("field", ((BadRequestException) failure).field());
    }
}
