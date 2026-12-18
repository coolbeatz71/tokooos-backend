package com.tokooos.shared.application.handler;

/**
 * Answers one question, without changing anything.
 *
 * <p>
 * The implementation declares its transaction read-only, which lets the driver
 * skip dirty checking on everything it loads.
 *
 * @param <Q> the query this handler accepts
 * @param <R> what the caller receives, owned by the slice and never an entity
 */
public interface QueryHandler<Q extends Query, R> {

    /**
     * Answers the question the query asks.
     *
     * @param query the validated input
     * @return the result the slice declares
     */
    R handle(Q query);
}
