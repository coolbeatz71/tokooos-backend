package com.tokooos.shared.application.failure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Covers what a caller is told when a credential did not hold.
 *
 * <p>
 * The message is carried unchanged, because the one place it is written is a
 * sign in slice that has to word it without saying whether the account exists.
 * Rewording it here would undo that.
 */
class AuthenticationExceptionTest {

    /**
     * Confirms the message reaches the edge exactly as it was written.
     */
    @Test
    void carriesTheMessageItWasGiven() {
        assertThat(new AuthenticationException("Those details do not match."))
                .hasMessage("Those details do not match.");
    }

    /**
     * Confirms the failure is unchecked, so no slice is forced to declare it.
     */
    @Test
    void travelsWithoutBeingDeclared() {
        assertThat(new AuthenticationException("any")).isInstanceOf(RuntimeException.class);
    }
}
