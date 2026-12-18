package com.tokooos.shared.application.failure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Covers the failure raised when the state does not allow an operation now.
 *
 * <p>
 * The constraint is carried beside the message because a client branches on
 * the name and shows the message. A client reading the message to work out
 * which rule fired breaks the first time the wording improves.
 */
class ConflictExceptionTest {

    /**
     * Confirms the message reaches the edge exactly as it was written.
     */
    @Test
    void carriesTheMessageItWasGiven() {
        assertThat(new ConflictException("email_unique", "That address is already in use."))
                .hasMessage("That address is already in use.");
    }

    /**
     * Confirms the constraint is carried separately from the message.
     */
    @Test
    void namesTheConstraintThatRefused() {
        assertThat(new ConflictException("email_unique", "any").constraint()).isEqualTo("email_unique");
    }
}
