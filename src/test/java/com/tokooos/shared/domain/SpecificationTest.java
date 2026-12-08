package com.tokooos.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;

/**
 * Covers how rules combine, through the in-memory half of the contract.
 *
 * <p>
 * The query half is proved by the repository method that uses it, in the
 * integration suite, because that is where a wrong predicate shows up.
 */
class SpecificationTest {

    /**
     * A rule that accepts everything.
     */
    private static final Specification<String> ANY = of(true);

    /**
     * A rule that accepts nothing.
     */
    private static final Specification<String> NONE = of(false);

    /**
     * Confirms both rules must hold.
     */
    @Test
    void requiresBothSidesOfAnAnd() {
        assertThat(ANY.and(ANY).isSatisfiedBy("x")).isTrue();
        assertThat(ANY.and(NONE).isSatisfiedBy("x")).isFalse();
    }

    /**
     * Confirms either rule is enough.
     */
    @Test
    void acceptsEitherSideOfAnOr() {
        assertThat(NONE.or(ANY).isSatisfiedBy("x")).isTrue();
        assertThat(NONE.or(NONE).isSatisfiedBy("x")).isFalse();
    }

    /**
     * Confirms inversion flips the answer.
     */
    @Test
    void invertsARule() {
        assertThat(NONE.not().isSatisfiedBy("x")).isTrue();
    }

    /**
     * Confirms a combination of combinations still resolves.
     */
    @Test
    void combinesRulesThatAreThemselvesCombinations() {
        assertThat(ANY.and(NONE.or(ANY)).not().isSatisfiedBy("x")).isFalse();
    }

    /**
     * Builds a rule with a fixed answer, so the test states intent not mechanics.
     *
     * @param answer what the rule always replies
     * @return a rule that ignores its candidate
     */
    private static Specification<String> of(boolean answer) {
        return new Specification<>() {

            @Override
            public Predicate toPredicate(Root<String> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
                throw new UnsupportedOperationException("The query half is proved against a database.");
            }

            @Override
            public boolean isSatisfiedBy(String candidate) {
                return answer;
            }
        };
    }
}
