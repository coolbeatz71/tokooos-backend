package com.tokooos.shared.application.port;

import com.tokooos.shared.application.paging.Cursor;
import com.tokooos.shared.application.paging.CursorPage;
import com.tokooos.shared.domain.RepositoryPort;
import com.tokooos.shared.domain.Specification;
import java.util.List;
import java.util.Optional;

/**
 * The identity operations every repository offers, plus reads driven by a rule.
 *
 * <p>
 * A module's own port extends this and adds the few lookups that module needs.
 * The provider interface in the infrastructure tier extends both, so a handler
 * injects a port and never sees a framework type, and nothing has to be
 * written to make that true.
 *
 * <p>
 * What a repository offers by identity is declared beside the aggregate it
 * holds and inherited here. Rules and pages belong to this tier instead,
 * because a specification is something a use case composes.
 *
 * @param <T> the aggregate this repository holds
 * @param <I> the type of its identity
 */
public interface SharedRepository<T, I> extends RepositoryPort<T, I> {

    /**
     * Finds the one aggregate a rule accepts.
     *
     * @param specification the rule to match on
     * @return the aggregate, or empty when the rule accepts none
     */
    Optional<T> findOneMatching(Specification<T> specification);

    /**
     * Finds every aggregate a rule accepts.
     *
     * <p>
     * Unpaged on purpose: this is for a set the domain knows is small, such as
     * the permissions on a role. Anything a member scrolls uses a page.
     *
     * @param specification the rule to match on
     * @return every aggregate the rule accepts
     */
    List<T> findAllMatching(Specification<T> specification);

    /**
     * Reports whether a rule accepts anything at all.
     *
     * @param specification the rule to match on
     * @return true when at least one aggregate matches
     */
    boolean existsMatching(Specification<T> specification);

    /**
     * Reads one page of the aggregates a rule accepts, newest first.
     *
     * <p>
     * Ordered by creation time with the identity breaking ties, because rows
     * sharing a timestamp otherwise repeat or vanish between pages. A slice
     * that needs another order writes its own query rather than widening this.
     *
     * @param specification the rule to match on
     * @param after where the previous page ended, or null for the first page
     * @param size how many to return, before clamping
     * @return the page, carrying the marker for the next one
     */
    CursorPage<T> pageAfter(Specification<T> specification, Cursor after, int size);
}
