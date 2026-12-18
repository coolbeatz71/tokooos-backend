package com.tokooos.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;

/**
 * Covers how rules combine, through the in-memory half of the contract.
 *
 * <p>
 * Both halves are covered: the in-memory answer, and which builder call each
 * combinator makes. The second matters because an {@code and} wired to
 * {@code builder.or} still passes every in-memory test and silently widens a
 * query. Whether the resulting SQL is right is the repository's own test.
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
     * A rule that refuses to answer, standing in for one that is costly or unsafe to ask.
     */
    private static final Specification<String> UNANSWERABLE = new Specification<>() {

        @Override
        public Predicate toPredicate(Root<String> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
            throw new UnsupportedOperationException("Never reached.");
        }

        @Override
        public boolean isSatisfiedBy(String candidate) {
            throw new AssertionError("The other side already decided this.");
        }
    };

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
     * Confirms a failed left side of an and is never asked about the right.
     *
     * <p>
     * A rule can be expensive or can refuse to answer about a candidate the
     * left side already excluded, so combining with a bitwise and, or
     * evaluating both sides up front, is a defect this catches.
     */
    @Test
    void stopsAtTheFirstRefusalOfAnAnd() {
        assertThat(NONE.and(UNANSWERABLE).isSatisfiedBy("x")).isFalse();
    }

    /**
     * Confirms a satisfied left side of an or is never asked about the right.
     */
    @Test
    void stopsAtTheFirstAcceptanceOfAnOr() {
        assertThat(ANY.or(UNANSWERABLE).isSatisfiedBy("x")).isTrue();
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
     * Confirms an and asks the builder for a conjunction of both sides.
     */
    @Test
    void buildsAConjunctionForAnAnd() {
        CriteriaBuilder builder = mock(CriteriaBuilder.class);
        Predicate left = mock(Predicate.class);
        Predicate right = mock(Predicate.class);
        Predicate combined = mock(Predicate.class);
        when(builder.and(left, right)).thenReturn(combined);

        Specification<String> rule = producing(left).and(producing(right));

        assertThat(rule.toPredicate(null, null, builder)).isSameAs(combined);
    }

    /**
     * Confirms an or asks the builder for a disjunction of both sides.
     */
    @Test
    void buildsADisjunctionForAnOr() {
        CriteriaBuilder builder = mock(CriteriaBuilder.class);
        Predicate left = mock(Predicate.class);
        Predicate right = mock(Predicate.class);
        Predicate combined = mock(Predicate.class);
        when(builder.or(left, right)).thenReturn(combined);

        Specification<String> rule = producing(left).or(producing(right));

        assertThat(rule.toPredicate(null, null, builder)).isSameAs(combined);
    }

    /**
     * Confirms a not asks the builder to invert the one side it has.
     */
    @Test
    void buildsANegationForANot() {
        CriteriaBuilder builder = mock(CriteriaBuilder.class);
        Predicate only = mock(Predicate.class);
        Predicate inverted = mock(Predicate.class);
        when(builder.not(only)).thenReturn(inverted);

        Specification<String> rule = producing(only).not();

        assertThat(rule.toPredicate(null, null, builder)).isSameAs(inverted);
    }

    /**
     * Builds a rule whose query half returns a known predicate.
     *
     * @param predicate what the rule contributes to a query
     * @return a rule that answers nothing in memory
     */
    private static Specification<String> producing(Predicate predicate) {
        return new Specification<>() {

            @Override
            public Predicate toPredicate(Root<String> root, CriteriaQuery<?> query, CriteriaBuilder builder) {
                return predicate;
            }

            @Override
            public boolean isSatisfiedBy(String candidate) {
                throw new UnsupportedOperationException("The in-memory half is proved separately.");
            }
        };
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
