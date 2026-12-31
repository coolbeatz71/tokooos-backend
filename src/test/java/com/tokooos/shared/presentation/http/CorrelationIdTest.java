package com.tokooos.shared.presentation.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Holds the reference a request is known by to a shape nobody can choose.
 *
 * <p>
 * The value reaches every log line of the request and the response header, so
 * what the caller is allowed to put there is the whole of the question.
 */
class CorrelationIdTest {

    /**
     * Confirms a caller's own reference survives, so a trace spans services.
     */
    @Test
    void keepsAReferenceTheCallerAlreadyHad() {
        String upstream = UUID.randomUUID().toString();

        assertThat(CorrelationId.accepted(upstream)).isEqualTo(upstream);
    }

    /**
     * Confirms a request that arrived without one is given one.
     */
    @Test
    void issuesOneWhenTheCallerSentNothing() {
        assertThat(CorrelationId.accepted(null)).isNotNull().hasSize(36);
    }

    /**
     * Confirms anything the caller invented is replaced, not carried.
     *
     * <p>
     * Control characters and escape sequences would otherwise be written into
     * every log line of the request, and an over-long value pads each of them
     * to whatever the header limit allows.
     *
     * @param invented what a caller might send instead of a reference
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "not-a-reference",
            "1-1-1-1-1",
            "0000000000000000000000000000000000000000000000000000000000000000",
            "zzzzzzzz-zzzz-zzzz-zzzz-zzzzzzzzzzzz"})
    void replacesAnythingThatIsNotOneOfItsOwn(String invented) {
        String reference = CorrelationId.accepted(invented);

        assertThat(reference).isNotEqualTo(invented).hasSize(36);
        assertThat(UUID.fromString(reference)).isNotNull();
    }

    /**
     * Confirms an escape sequence never reaches a log line through the header.
     *
     * <p>
     * Written as a code point rather than as a literal, because the character
     * itself does not survive a file anyone has to read.
     */
    @Test
    void replacesAValueCarryingAControlCharacter() {
        String invented = (char) 27 + "[2J wiped the screen";

        assertThat(CorrelationId.accepted(invented)).isNotEqualTo(invented).hasSize(36);
    }

    /**
     * Confirms two requests arriving bare are told apart.
     */
    @Test
    void issuesADifferentReferenceEachTime() {
        assertThat(CorrelationId.accepted(null)).isNotEqualTo(CorrelationId.accepted(null));
    }
}
