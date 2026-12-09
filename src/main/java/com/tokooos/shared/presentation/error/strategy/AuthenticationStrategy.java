package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.AuthenticationException;
import com.tokooos.shared.presentation.error.ErrorCode;
import com.tokooos.shared.presentation.error.FailureStrategy;
import org.springframework.stereotype.Component;

/**
 * Speaks for a caller who did not prove who they are.
 *
 * <p>
 * Carries nothing. Saying a token is expired rather than invalid tells an
 * attacker their stolen token was real.
 */
@Component
public class AuthenticationStrategy implements FailureStrategy {

    /**
     * Reports whether this strategy speaks for a failure.
     *
     * @param failure the failure that reached the edge
     * @return true when it is a failed credential
     */
    @Override
    public boolean handles(Throwable failure) {
        return failure instanceof AuthenticationException;
    }

    /**
     * Returns the code a client branches on.
     *
     * @return UNAUTHENTICATED
     */
    @Override
    public ErrorCode code() {
        return ErrorCode.UNAUTHENTICATED;
    }
}
