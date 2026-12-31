package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.AuthenticationException;
import com.tokooos.shared.presentation.error.FailureStrategy;
import org.springframework.graphql.execution.ErrorType;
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
     * Returns the failure this strategy speaks for.
     *
     * @return the failed credential
     */
    @Override
    public Class<? extends Throwable> failure() {
        return AuthenticationException.class;
    }

    /**
     * Returns how the framework reports this kind of failure.
     *
     * @return UNAUTHORIZED
     */
    @Override
    public ErrorType classification() {
        return ErrorType.UNAUTHORIZED;
    }
}
