package com.tokooos.shared.application.failure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Covers the failure raised for input that is wrong beyond what validation says.
 *
 * <p>
 * The field is carried so the edge can attach the message to the input that
 * caused it. Without it a form shows one refusal at the top and the person
 * has to guess which box to fix.
 */
class BadRequestExceptionTest {

    /**
     * Confirms the message reaches the edge exactly as it was written.
     */
    @Test
    void carriesTheMessageItWasGiven() {
        assertThat(new BadRequestException("cursor", "That page marker cannot be read."))
                .hasMessage("That page marker cannot be read.");
    }

    /**
     * Confirms the field is carried so the edge can point at the input.
     */
    @Test
    void namesTheInputThatWasWrong() {
        assertThat(new BadRequestException("cursor", "any").field()).isEqualTo("cursor");
    }
}
