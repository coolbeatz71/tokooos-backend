package com.tokooos.shared.domain;

import java.util.Optional;

/**
 * What every aggregate's repository offers before a module adds its own reads.
 *
 * <p>
 * Only an aggregate root is given one, which is what keeps a transaction's
 * reach predictable: an entity inside a boundary is reached through its root
 * rather than loaded on its own. That is stated rather than bounded, because
 * a bound here changes what {@code save} erases to and the provider interface
 * a module mixes in then no longer satisfies it.
 *
 * <p>
 * There is no update method and no commit. A managed aggregate is flushed
 * whether or not anything asks, and the transaction boundary belongs to the
 * handler, so either would be a call that does nothing.
 *
 * @param <T> the aggregate this repository holds
 * @param <I> the type of its identity
 */
public interface RepositoryPort<T, I> {

    /**
     * Finds an aggregate by identity.
     *
     * @param id the identity to look for
     * @return the aggregate, or empty when none exists
     */
    Optional<T> findById(I id);

    /**
     * Finds an aggregate by identity, or refuses.
     *
     * <p>
     * The guard exists so a handler never writes the throw itself, which is
     * what keeps a failure and its wording in one place. Which failure is
     * raised is the adapter's to decide, because naming one here would point
     * this tier outwards.
     *
     * @param id the identity to look for
     * @return the aggregate
     */
    T findByIdOrThrow(I id);

    /**
     * Reports whether an aggregate with this identity exists.
     *
     * @param id the identity to look for
     * @return true when one exists
     */
    boolean existsById(I id);

    /**
     * Refuses when no aggregate with this identity exists.
     *
     * <p>
     * For the case where a slice needs the thing to be there but not loaded,
     * such as a write addressed by identity alone.
     *
     * @param id the identity to look for
     */
    void existsByIdOrThrow(I id);

    /**
     * Stores an aggregate, whether it is new or already known.
     *
     * @param aggregate the aggregate to store
     * @param <S> the aggregate's own type, so a subtype is returned as itself
     * @return the stored aggregate
     */
    <S extends T> S save(S aggregate);

    /**
     * Removes an aggregate.
     *
     * <p>
     * For a type the product withdraws rather than destroys, this is the soft
     * delete its mapping declares, not a row leaving the table.
     *
     * @param aggregate the aggregate to remove
     */
    void delete(T aggregate);
}
