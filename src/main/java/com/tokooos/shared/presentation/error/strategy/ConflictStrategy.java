package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.ConflictException;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Speaks for a state that does not allow the operation now.
 *
 * <p>
 * The constraint is named so a client can say which value to change. It is
 * the name the client knows, never the one the database uses.
 */
@Component
public class ConflictStrategy implements FailureStrategy {

    /**
     * Returns the failure this strategy speaks for.
     *
     * @return the conflict
     */
    @Override
    public Class<? extends Throwable> failure() {
        return ConflictException.class;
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
     * @return the constraint that refused
     */
    @Override
    public Map<String, Object> details(Throwable thrown) {
        return Map.of("constraint", ((ConflictException) thrown).constraint());
    }
}
