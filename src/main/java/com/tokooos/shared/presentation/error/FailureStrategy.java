package com.tokooos.shared.presentation.error;

import java.util.Map;
import org.springframework.graphql.execution.ErrorType;

/**
 * Turns one kind of failure into what a client is told about it.
 *
 * <p>
 * One implementation per failure rather than one decision with a branch per
 * failure, so adding a failure adds a class and changes nothing that already
 * works. The registry asks each in turn.
 */
public interface FailureStrategy {

    /**
     * Returns the failure this strategy speaks for.
     *
     * <p>
     * The name of this type is what the client branches on, so a strategy
     * that recognises a failure by something other than its type still names
     * the one whose meaning it is reporting.
     *
     * @return the failure this strategy describes
     */
    Class<? extends Throwable> failure();

    /**
     * Returns how the framework reports this kind of failure.
     *
     * @return the classification carried beside the code
     */
    ErrorType classification();

    /**
     * Reports whether this strategy speaks for a failure.
     *
     * @param thrown the failure that reached the edge
     * @return true when this strategy knows what to say about it
     */
    default boolean handles(Throwable thrown) {
        return failure().isInstance(thrown);
    }

    /**
     * Returns what the client branches on.
     *
     * @return the failure's own name
     */
    default String code() {
        return failure().getSimpleName();
    }

    /**
     * Returns what a person reads.
     *
     * <p>
     * The failure's own message by default, because most of them are written
     * for whoever provoked them. A strategy that recognises a failure raised
     * by something else overrides this: that message was written for a log
     * and tends to carry a statement, a column or a constraint.
     *
     * @param thrown the failure that reached the edge
     * @return what the client is shown
     */
    default String message(Throwable thrown) {
        return thrown.getMessage();
    }

    /**
     * Returns what this failure carries beyond the three every error has.
     *
     * <p>
     * Empty for most. A failure that carries more does so because a client
     * can act on it: which field was wrong, which constraint refused, how
     * long to wait.
     *
     * @param thrown the failure that reached the edge
     * @return the extra members, which may be empty
     */
    default Map<String, Object> details(Throwable thrown) {
        return Map.of();
    }
}
