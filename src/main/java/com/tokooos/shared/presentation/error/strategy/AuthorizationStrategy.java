package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.AuthorizationException;
import com.tokooos.shared.presentation.error.ErrorCode;
import com.tokooos.shared.presentation.error.FailureStrategy;
import org.springframework.stereotype.Component;

/**
 * Speaks for a caller who is known and not allowed.
 *
 * <p>
 * Carries nothing. Naming the capability that was missing tells a caller
 * what to go looking for.
 */
@Component
public class AuthorizationStrategy implements FailureStrategy {

    /**
     * Reports whether this strategy speaks for a failure.
     *
     * @param failure the failure that reached the edge
     * @return true when it is a refusal to allow
     */
    @Override
    public boolean handles(Throwable failure) {
        return failure instanceof AuthorizationException;
    }

    /**
     * Returns the code a client branches on.
     *
     * @return FORBIDDEN
     */
    @Override
    public ErrorCode code() {
        return ErrorCode.FORBIDDEN;
    }
}
