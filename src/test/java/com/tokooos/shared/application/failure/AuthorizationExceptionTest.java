package com.tokooos.shared.application.failure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Covers what a caller is told when they are known but not allowed.
 *
 * <p>
 * Separate from authentication on purpose: the edge maps this one to a
 * refusal rather than a challenge, so a signed in member is never asked to
 * sign in again for something they simply may not do.
 */
class AuthorizationExceptionTest {

    /**
     * Confirms the message reaches the edge exactly as it was written.
     */
    @Test
    void carriesTheMessageItWasGiven() {
        assertThat(new AuthorizationException("Editors only.")).hasMessage("Editors only.");
    }

    /**
     * Confirms the failure is unchecked, so no slice is forced to declare it.
     */
    @Test
    void travelsWithoutBeingDeclared() {
        assertThat(new AuthorizationException("any")).isInstanceOf(RuntimeException.class);
    }
}
