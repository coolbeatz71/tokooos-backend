package com.tokooos.shared.kernel;

import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * An entity that owns a consistency boundary and records what happened to it.
 *
 * <p>
 * Only an aggregate root has a repository. Entities inside the boundary are
 * reached through their root, which is what keeps a transaction's reach
 * predictable.
 */
@MappedSuperclass
public abstract class AggregateRoot extends Entity {

    /**
     * Held in memory only, drained by the publisher after the change commits.
     */
    @Transient
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    /**
     * Returns the events raised since the aggregate was loaded.
     *
     * @return a read-only view, in the order they were raised
     */
    public List<DomainEvent> domainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    /**
     * Records that something happened to this aggregate.
     *
     * <p>
     * Protected on purpose: nothing outside the aggregate decides what the
     * aggregate did.
     *
     * @param event the event to record
     */
    protected void raise(DomainEvent event) {
        domainEvents.add(event);
    }

    /**
     * Drains the recorded events and returns them.
     *
     * <p>
     * Returning what it cleared is what stops the publisher reading and clearing
     * in two steps, which would lose an event raised between them.
     *
     * @return the events that were recorded, now removed from the aggregate
     */
    public List<DomainEvent> clearDomainEvents() {
        List<DomainEvent> drained = List.copyOf(domainEvents);
        domainEvents.clear();
        return drained;
    }
}
