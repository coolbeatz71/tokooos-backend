package com.tokooos.shared.kernel;

import java.time.Instant;
import java.util.UUID;

/**
 * Something that happened in the domain, recorded in the past tense.
 *
 * <p>
 * An event carries identifiers and plain data, never an entity, because any
 * module may listen to it. Once another module does, its shape is a published
 * contract: fields may be added, never removed or repurposed.
 */
public interface DomainEvent {

    /**
     * Identifies this occurrence, and nothing else.
     *
     * <p>
     * Delivery is at least once, so a consumer records this value before acting
     * and ignores an event it has already handled.
     *
     * @return the identifier assigned when the event was constructed
     */
    UUID eventId();

    /**
     * Reports when the event happened, read from the injected clock.
     *
     * @return the instant the domain recorded the event
     */
    Instant occurredAt();
}
