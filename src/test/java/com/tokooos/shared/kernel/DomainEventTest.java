package com.tokooos.shared.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Covers the two things an event promises its consumers.
 *
 * <p>
 * Delivery is at least once, so a consumer records the identifier before
 * acting. Two occurrences of the same fact must therefore be told apart, and
 * the moment must come from the injected clock rather than the wall clock.
 */
class DomainEventTest {

    /**
     * Fixed, so the test can assert the instant rather than tolerate it.
     */
    private final Clock clock = Clock.fixed(Instant.ofEpochSecond(1_700_000_000), ZoneOffset.UTC);

    /**
     * Confirms two occurrences of the same fact are different events.
     */
    @Test
    void tellsTwoOccurrencesOfTheSameFactApart() {
        UUID member = UUID.randomUUID();

        assertThat(new MemberRegistered(member, clock).eventId()).isNotEqualTo(
                new MemberRegistered(member, clock).eventId());
    }

    /**
     * Confirms an identifier is present without anyone supplying one.
     */
    @Test
    void identifiesItselfWithoutBeingAsked() {
        assertThat(new MemberRegistered(UUID.randomUUID(), clock).eventId()).isNotNull();
    }

    /**
     * Confirms the moment comes from the clock the caller supplied.
     */
    @Test
    void takesItsMomentFromTheClockItWasGiven() {
        assertThat(new MemberRegistered(UUID.randomUUID(), clock).occurredAt()).isEqualTo(
                Instant.ofEpochSecond(1_700_000_000));
    }

    /**
     * An event shaped the way every real one will be.
     *
     * @param memberId who the fact is about
     * @param eventId identifies this occurrence
     * @param occurredAt when it happened
     */
    private record MemberRegistered(UUID memberId, UUID eventId, Instant occurredAt) implements DomainEvent {

        /**
         * Records the fact, taking the moment from the supplied clock.
         *
         * @param memberId who the fact is about
         * @param clock the clock the application injects
         */
        private MemberRegistered(UUID memberId, Clock clock) {
            this(memberId, UUID.randomUUID(), clock.instant());
        }
    }
}
