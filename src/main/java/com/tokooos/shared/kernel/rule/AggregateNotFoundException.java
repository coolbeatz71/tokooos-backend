package com.tokooos.shared.kernel.rule;

import java.util.UUID;

/**
 * Raised when an aggregate addressed by identity does not exist.
 *
 * <p>
 * Declared here rather than beside the other failures because the repository
 * port raises it, and that port may not see the application layer. The edge
 * maps it to the not-found error like any other.
 */
public class AggregateNotFoundException extends RuntimeException {

    /**
     * The simple name of the aggregate type that was not found.
     */
    private final String aggregate;

    /**
     * The identity that matched nothing.
     */
    private final UUID id;

    /**
     * Creates the failure for an aggregate that does not exist.
     *
     * @param aggregate the aggregate type that was searched
     * @param id the identity that matched nothing
     */
    public AggregateNotFoundException(Class<?> aggregate, UUID id) {
        super(aggregate.getSimpleName() + " " + id + " does not exist.");
        this.aggregate = aggregate.getSimpleName();
        this.id = id;
    }

    /**
     * Returns the aggregate type that was searched.
     *
     * @return the simple name of the type
     */
    public String aggregate() {
        return aggregate;
    }

    /**
     * Returns the identity that matched nothing.
     *
     * @return the identity searched for
     */
    public UUID id() {
        return id;
    }
}
