package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.BadRequestException;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
import org.springframework.graphql.execution.ErrorType;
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
     * Returns the failure this strategy speaks for.
     *
     * @return the refused input
     */
    @Override
    public Class<? extends Throwable> failure() {
        return BadRequestException.class;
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
     * Returns what this failure carries beyond the three every error has.
     *
     * @param thrown the failure that reached the edge
     * @return the field that was wrong
     */
    @Override
    public Map<String, Object> details(Throwable thrown) {
        return Map.of("field", ((BadRequestException) thrown).field());
    }
}
