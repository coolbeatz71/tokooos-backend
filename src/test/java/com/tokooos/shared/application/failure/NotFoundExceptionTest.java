package com.tokooos.shared.application.failure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Covers the message a client reads when something was not found.
 *
 * <p>
 * The structured constructors exist so the wording is the same wherever the
 * failure is raised. A message written freehand at each call site drifts, and
 * a client that matches on it breaks without anyone noticing.
 */
class NotFoundExceptionTest {

    /**
     * Confirms a lookup by identity reads the same way every time.
     */
    @Test
    void wordsALookupByIdentityTheSameWayEveryTime() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");

        assertThat(new NotFoundException("Member", id))
                .hasMessage("Could not find Member with id: 00000000-0000-0000-0000-000000000001");
    }

    /**
     * Confirms a lookup by something else names what was searched on.
     */
    @Test
    void namesWhatWasSearchedOnWhenItIsNotTheIdentity() {
        assertThat(new NotFoundException("Member", "email", "ada@example.test"))
                .hasMessage("Could not find Member with email: ada@example.test");
    }

    /**
     * Confirms the subject is carried for the edge to use.
     */
    @Test
    void carriesTheSubjectForTheEdge() {
        assertThat(new NotFoundException("Session", UUID.randomUUID()).subject()).isEqualTo("Session");
    }

    /**
     * Confirms a freehand message is left exactly as written.
     */
    @Test
    void leavesAFreehandMessageAlone() {
        NotFoundException failure = new NotFoundException("That page no longer exists.");

        assertThat(failure).hasMessage("That page no longer exists.");
        assertThat(failure.subject()).isNull();
    }
}
