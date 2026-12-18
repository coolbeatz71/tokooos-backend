package com.tokooos.shared.domain;

import com.tokooos.shared.kernel.AggregateRoot;
import java.util.Optional;
import java.util.UUID;

/**
 * What every aggregate's repository offers before a module adds its own reads.
 *
 * <p>
 * There is no update method and no commit. A managed aggregate is flushed
 * whether or not anything asks, and the transaction boundary belongs to the
 * handler, so either would be a call that does nothing.
 *
 * @param <T> the aggregate this repository holds
 */
public interface RepositoryPort<T extends AggregateRoot> {

    /**
     * Finds an aggregate by identity.
     *
     * @param id the identity to look for
     * @return the aggregate, or empty when none exists
     */
    Optional<T> findById(UUID id);

    /**
     * Finds an aggregate by identity, or refuses.
     *
     * <p>
     * This guard exists so a handler never writes the throw itself, which is what
     * keeps a failure and its meaning in one place.
     *
     * @param id the identity to look for
     * @return the aggregate
     */
    T findByIdOrThrow(UUID id);

    /**
     * Reports whether an aggregate with this identity exists.
     *
     * @param id the identity to look for
     * @return true when one exists
     */
    boolean existsById(UUID id);

    /**
     * Refuses when no aggregate with this identity exists.
     *
     * @param id the identity to look for
     */
    void existsByIdOrThrow(UUID id);

    /**
     * Stores an aggregate, whether it is new or already known.
     *
     * @param aggregate the aggregate to store
     * @return the stored aggregate
     */
    T save(T aggregate);

    /**
     * Removes an aggregate.
     *
     * @param aggregate the aggregate to remove
     */
    void delete(T aggregate);
}
