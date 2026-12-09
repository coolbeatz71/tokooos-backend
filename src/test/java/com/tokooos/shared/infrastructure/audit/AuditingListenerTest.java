package com.tokooos.shared.infrastructure.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.tokooos.shared.application.actor.CurrentActor;
import com.tokooos.shared.kernel.AuditActor;
import com.tokooos.shared.kernel.Entity;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Covers which of the three actors a write is recorded against.
 *
 * <p>
 * The database proves the stamping happens; this proves the choice, which is
 * the part that has three outcomes and only one of them is reachable without
 * an edge to sign somebody in.
 */
class AuditingListenerTest {

    /**
     * The moment every stamp in this class is made at.
     */
    private static final Instant NOW = Instant.parse("2026-02-02T10:00:00Z");

    /**
     * Who the request belongs to, answered differently per test.
     */
    private final CurrentActor actor = mock(CurrentActor.class);

    /**
     * The listener under test, reading a clock that does not move.
     */
    private final AuditingListener listener = new AuditingListener(actor, Clock.fixed(NOW, ZoneOffset.UTC));

    /**
     * Confirms a signed in member is recorded by identifier.
     */
    @Test
    void recordsASignedInMemberByIdentifier() {
        UUID member = UUID.randomUUID();
        when(actor.memberId()).thenReturn(Optional.of(member));

        Probe probe = stamped();

        assertThat(probe.createdBy()).isEqualTo(member.toString());
        assertThat(probe.createdAt()).isEqualTo(NOW);
    }

    /**
     * Confirms a visitor who has not signed in is recorded as anonymous.
     *
     * <p>
     * The only difference from the case below is that a request is in flight.
     * Collapsing the two would make a stranger's write and a job's write
     * indistinguishable afterwards.
     */
    @Test
    void recordsAVisitorWithNoAccountAsAnonymous() {
        when(actor.memberId()).thenReturn(Optional.empty());
        when(actor.hasRequestContext()).thenReturn(true);

        assertThat(stamped().createdBy()).isEqualTo(AuditActor.ANONYMOUS.name());
    }

    /**
     * Confirms work that no request asked for is recorded as the system.
     */
    @Test
    void recordsWorkWithNoRequestAsTheSystem() {
        when(actor.memberId()).thenReturn(Optional.empty());
        when(actor.hasRequestContext()).thenReturn(false);

        assertThat(stamped().createdBy()).isEqualTo(AuditActor.SYSTEM.name());
    }

    /**
     * Confirms a change moves only the change stamp.
     */
    @Test
    void movesOnlyTheChangeStamp() {
        when(actor.memberId()).thenReturn(Optional.empty());
        Probe probe = new Probe();

        listener.onChange(probe);

        assertThat(probe.updatedAt()).isEqualTo(NOW);
        assertThat(probe.createdAt()).isNull();
    }

    /**
     * Confirms a type that is not ours is left alone rather than failing.
     *
     * <p>
     * The listener is registered for every type in the unit, and the unit
     * holds types this project did not write. Throwing on one of them stops
     * that type being persisted at all, which is how domain events were once
     * silently impossible.
     */
    @Test
    void leavesATypeThatIsNotOursAlone() {
        assertThatCode(() -> listener.onInsert("not an entity")).doesNotThrowAnyException();
        assertThatCode(() -> listener.onChange(42)).doesNotThrowAnyException();
    }

    /**
     * Stamps a fresh probe as though it were being inserted.
     *
     * @return the stamped probe
     */
    private Probe stamped() {
        Probe probe = new Probe();
        listener.onInsert(probe);

        return probe;
    }

    /**
     * A persisted type, standing in for any the product will hold.
     */
    private static final class Probe extends Entity {
    }
}
