package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.AuthorizationException;
import com.tokooos.shared.presentation.error.FailureStrategy;
import org.springframework.graphql.execution.ErrorType;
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
     * Returns the failure this strategy speaks for.
     *
     * @return the refusal to allow
     */
    @Override
    public Class<? extends Throwable> failure() {
        return AuthorizationException.class;
    }

    /**
     * Returns how the framework reports this kind of failure.
     *
     * @return FORBIDDEN
     */
    @Override
    public ErrorType classification() {
        return ErrorType.FORBIDDEN;
    }
}
