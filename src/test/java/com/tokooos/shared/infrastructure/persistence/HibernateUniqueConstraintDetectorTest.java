package com.tokooos.shared.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.sql.SQLException;
import java.time.Duration;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

/**
 * Covers how a duplicate is recognised inside whatever wrapped it.
 *
 * <p>
 * The database half is proved against a real one. This covers the shapes a
 * real database cannot be made to produce: a chain wrapped many times over,
 * a state code that means something else, and a cause that points at itself.
 */
class HibernateUniqueConstraintDetectorTest {

    /**
     * The state the standard fixes for a duplicate key.
     */
    private static final String DUPLICATE = "23505";

    /**
     * The detector under test.
     */
    private final HibernateUniqueConstraintDetector detector = new HibernateUniqueConstraintDetector();

    /**
     * Confirms a duplicate is found however deeply it was wrapped.
     *
     * <p>
     * By the time a refusal reaches the edge it has been wrapped by the
     * driver, the provider and the framework in turn. Inspecting only the
     * outermost failure finds nothing.
     */
    @Test
    void findsADuplicateUnderEveryLayerThatWrappedIt() {
        Throwable wrapped = new IllegalStateException("outermost", new RuntimeException("middle", refusal(DUPLICATE)));

        assertThat(detector.isUniqueViolation(wrapped)).isTrue();
    }

    /**
     * Confirms a constraint that is not a duplicate is left alone.
     *
     * <p>
     * A foreign key or a not null violation is a defect, and reporting one
     * as a value already being taken would tell a caller to change something
     * that was never the problem.
     */
    @Test
    void leavesAConstraintThatIsNotADuplicateAlone() {
        assertThat(detector.isUniqueViolation(refusal("23503"))).isFalse();
    }

    /**
     * Confirms a failure from somewhere else is not read as a duplicate.
     */
    @Test
    void leavesAnUnrelatedFailureAlone() {
        assertThat(detector.isUniqueViolation(new IllegalArgumentException("something else"))).isFalse();
    }

    /**
     * Confirms nothing is read as a duplicate when there is no failure at all.
     */
    @Test
    void readsNothingAsADuplicateWhenNothingFailed() {
        assertThat(detector.isUniqueViolation(null)).isFalse();
    }

    /**
     * Confirms a cause pointing at itself ends the walk rather than repeating it.
     *
     * <p>
     * The walk follows causes until there are none. A failure whose cause is
     * itself has no end, and without the guard this never returns: the whole
     * suite stops rather than fails, which is the worst way to find out.
     */
    @Test
    void stopsWalkingACauseThatPointsAtItself() {
        assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> assertThat(detector.isUniqueViolation(new SelfCausing())).isFalse());
    }

    /**
     * Builds the refusal a provider raises for one state code.
     *
     * @param state the state the database answered with
     * @return the provider's own failure
     */
    private static ConstraintViolationException refusal(String state) {
        return new ConstraintViolationException("refused", new SQLException("refused", state), "a_constraint");
    }

    /**
     * A failure that is its own cause, which a wrapping library can produce.
     */
    private static final class SelfCausing extends RuntimeException {

        /**
         * Returns this failure as its own cause.
         *
         * @return this
         */
        @Override
        public synchronized Throwable getCause() {
            return this;
        }
    }
}
