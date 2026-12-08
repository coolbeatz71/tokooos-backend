package com.tokooos.shared.domain;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

/**
 * A composable rule about which objects of one type qualify.
 *
 * <p>
 * Both halves are kept on purpose: the query form lets a repository push the
 * rule to the database, and the in-memory form lets a test or a handler ask the
 * same question about an object already in hand, without a round trip.
 *
 * @param <T> the type the rule applies to
 */
public interface Specification<T> {

    /**
     * Expresses the rule as query criteria.
     *
     * @param root the query root the rule reads from
     * @param query the query being built
     * @param builder the builder that creates the criteria
     * @return the predicate the repository applies
     */
    Predicate toPredicate(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder builder);

    /**
     * Answers the same question about one object, without touching the database.
     *
     * @param candidate the object to test
     * @return true when the candidate satisfies the rule
     */
    boolean isSatisfiedBy(T candidate);

    /**
     * Combines this rule with another, requiring both.
     *
     * @param other the rule to combine with
     * @return a rule satisfied only when both are
     */
    default Specification<T> and(Specification<T> other) {
        Specification<T> self = this;
        return new Specification<>() {

            @Override
            public Predicate toPredicate(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
                return builder.and(self.toPredicate(root, query, builder), other.toPredicate(root, query, builder));
            }

            @Override
            public boolean isSatisfiedBy(T candidate) {
                return self.isSatisfiedBy(candidate) && other.isSatisfiedBy(candidate);
            }
        };
    }

    /**
     * Combines this rule with another, requiring either.
     *
     * @param other the rule to combine with
     * @return a rule satisfied when either is
     */
    default Specification<T> or(Specification<T> other) {
        Specification<T> self = this;
        return new Specification<>() {

            @Override
            public Predicate toPredicate(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
                return builder.or(self.toPredicate(root, query, builder), other.toPredicate(root, query, builder));
            }

            @Override
            public boolean isSatisfiedBy(T candidate) {
                return self.isSatisfiedBy(candidate) || other.isSatisfiedBy(candidate);
            }
        };
    }

    /**
     * Inverts this rule.
     *
     * @return a rule satisfied exactly when this one is not
     */
    default Specification<T> not() {
        Specification<T> self = this;
        return new Specification<>() {

            @Override
            public Predicate toPredicate(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
                return builder.not(self.toPredicate(root, query, builder));
            }

            @Override
            public boolean isSatisfiedBy(T candidate) {
                return !self.isSatisfiedBy(candidate);
            }
        };
    }
}
