package com.tokooos.shared.application.event;

import com.tokooos.shared.kernel.AggregateRoot;

/**
 * Releases what an aggregate recorded, inside the transaction that caused it.
 *
 * <p>
 * The guarantee is both ways round: an event cannot exist without the state
 * change behind it, and the change cannot commit without the event. Delivery
 * happens after the commit and is not this port's concern.
 */
public interface DomainEventPublisher {

    /**
     * Drains an aggregate's events and publishes them.
     *
     * <p>
     * Called by the repository on save rather than by each handler, because a
     * handler that has to remember to publish is a handler that will forget.
     *
     * @param aggregate the aggregate whose events are released
     */
    void publishEventsOf(AggregateRoot aggregate);
}
