package com.tokooos.shared.infrastructure.persistence;

import com.tokooos.shared.application.failure.NotFoundException;
import com.tokooos.shared.application.paging.Cursor;
import com.tokooos.shared.application.paging.CursorPage;
import com.tokooos.shared.application.paging.PageSize;
import com.tokooos.shared.application.port.SharedRepository;
import com.tokooos.shared.domain.Specification;
import com.tokooos.shared.kernel.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.support.JpaEntityInformation;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;

/**
 * The repository every module's inherits, satisfying the shared port.
 *
 * <p>
 * Registered as the base class for the whole application, so a module
 * declares an interface and gets the guards, the rule execution and the
 * paging without writing or wiring anything.
 *
 * @param <T> the aggregate this repository holds
 */
public class SharedJpaRepository<T extends Entity> extends SimpleJpaRepository<T, UUID>
        implements
            SharedRepository<T, UUID> {

    /**
     * The column a page is ordered by, inherited by every persisted type.
     */
    private static final String SORT_KEY = "createdAt";

    /**
     * The identity, which breaks ties between rows sharing a sort key.
     */
    private static final String TIE_BREAK = "id";

    /**
     * Builds queries this repository cannot express through a derived name.
     */
    private final EntityManager entityManager;

    /**
     * Creates the repository Spring Data hands each declared interface.
     *
     * @param information what the provider knows about the aggregate
     * @param entityManager the session this repository reads and writes through
     */
    public SharedJpaRepository(JpaEntityInformation<T, UUID> information, EntityManager entityManager) {
        super(information, entityManager);
        this.entityManager = entityManager;
    }

    /**
     * Finds an aggregate by its identity, or refuses.
     *
     * @param id the identity to look for
     * @return the aggregate
     */
    @Override
    public T findByIdOrThrow(UUID id) {
        return findById(id).orElseThrow(() -> new NotFoundException(getDomainClass().getSimpleName(), id));
    }

    /**
     * Refuses when no aggregate with this identity exists.
     *
     * <p>
     * Asks the database whether the row is there rather than loading it, for
     * the slices that need the thing to exist but never read it.
     *
     * @param id the identity to look for
     */
    @Override
    public void existsByIdOrThrow(UUID id) {
        if (!existsById(id)) {
            throw new NotFoundException(getDomainClass().getSimpleName(), id);
        }
    }

    /**
     * Finds the one aggregate a rule accepts.
     *
     * @param specification the rule to match on
     * @return the aggregate, or empty when the rule accepts none
     */
    @Override
    public Optional<T> findOneMatching(Specification<T> specification) {
        return entityManager
                .createQuery(selectWhere(specification))
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst();
    }

    /**
     * Finds every aggregate a rule accepts.
     *
     * @param specification the rule to match on
     * @return every aggregate the rule accepts
     */
    @Override
    public List<T> findAllMatching(Specification<T> specification) {
        return entityManager.createQuery(selectWhere(specification)).getResultList();
    }

    /**
     * Reports whether a rule accepts anything at all.
     *
     * @param specification the rule to match on
     * @return true when at least one aggregate matches
     */
    @Override
    public boolean existsMatching(Specification<T> specification) {
        return findOneMatching(specification).isPresent();
    }

    /**
     * Reads one page of the aggregates a rule accepts, newest first.
     *
     * <p>
     * One row beyond the page is read, which is how the page knows whether
     * another follows without counting the whole set.
     *
     * @param specification the rule to match on
     * @param after where the previous page ended, or null for the first page
     * @param size how many to return, before clamping
     * @return the page, carrying the marker for the next one
     */
    @Override
    public CursorPage<T> pageAfter(Specification<T> specification, Cursor after, int size) {
        int wanted = PageSize.clamp(size);

        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<T> query = builder.createQuery(getDomainClass());
        Root<T> root = query.from(getDomainClass());

        query.where(pagePredicate(specification, after, root, query, builder));
        query.orderBy(builder.desc(root.get(SORT_KEY)), builder.desc(root.get(TIE_BREAK)));

        List<T> found = entityManager.createQuery(query).setMaxResults(wanted + 1).getResultList();

        return found.size() > wanted ? pageOf(found.subList(0, wanted)) : CursorPage.last(found);
    }

    /**
     * Builds a select over every aggregate a rule accepts.
     *
     * @param specification the rule to match on
     * @return the query, ready to run
     */
    private CriteriaQuery<T> selectWhere(Specification<T> specification) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<T> query = builder.createQuery(getDomainClass());
        Root<T> root = query.from(getDomainClass());

        query.where(specification.toPredicate(root, query, builder));

        return query;
    }

    /**
     * Narrows a rule to the rows that follow a page marker.
     *
     * @param specification the rule to match on
     * @param after where the previous page ended, or null for the first page
     * @param root the aggregate being queried
     * @param query the query being built
     * @param builder the builder the predicate is made with
     * @return the rule, with the marker applied when there is one
     */
    private Predicate pagePredicate(
            Specification<T> specification,
            Cursor after,
            Root<T> root,
            CriteriaQuery<?> query,
            CriteriaBuilder builder) {
        Predicate matching = specification.toPredicate(root, query, builder);

        if (after == null) {
            return matching;
        }

        return builder.and(matching, beyond(after, root, builder));
    }

    /**
     * Builds the comparison that places a row after a page marker.
     *
     * <p>
     * The identity is compared as well as the sort key, because rows sharing a
     * timestamp would otherwise repeat on one page and vanish from the next.
     * The comparison runs in the database, so it orders identities the same
     * way the ordering clause does rather than the way Java would.
     *
     * @param after where the previous page ended
     * @param root the aggregate being queried
     * @param builder the builder the predicate is made with
     * @return a predicate accepting only rows beyond the marker
     */
    private Predicate beyond(Cursor after, Root<T> root, CriteriaBuilder builder) {
        var sortKey = root.<Instant>get(SORT_KEY);
        var identity = root.<UUID>get(TIE_BREAK);

        return builder
                .or(builder.lessThan(sortKey, after.sortedAt()),
                        builder.and(builder.equal(sortKey, after.sortedAt()), builder.lessThan(identity, after.id())));
    }

    /**
     * Wraps a full page in the marker a reader continues from.
     *
     * @param items the page's rows
     * @return the page, declaring that another follows
     */
    private CursorPage<T> pageOf(List<T> items) {
        T last = items.get(items.size() - 1);

        return new CursorPage<>(items, new Cursor(last.createdAt(), last.id()).encoded(), true);
    }
}
