package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.ConflictException;
import com.tokooos.shared.presentation.error.ErrorCode;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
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
     * Reports whether this strategy speaks for a failure.
     *
     * @param failure the failure that reached the edge
     * @return true when it is a conflict
     */
    @Override
    public boolean handles(Throwable failure) {
        return failure instanceof ConflictException;
    }

    /**
     * Returns the code a client branches on.
     *
     * @return CONFLICT
     */
    @Override
    public ErrorCode code() {
        return ErrorCode.CONFLICT;
    }

    /**
     * Returns what this failure carries beyond the four every error has.
     *
     * @param failure the failure that reached the edge
     * @return the constraint that refused
     */
    @Override
    public Map<String, Object> details(Throwable failure) {
        return Map.of("constraint", ((ConflictException) failure).constraint());
    }
}
