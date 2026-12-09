package com.tokooos.shared.presentation.error;

import java.util.Map;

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
     * Reports whether this strategy speaks for a failure.
     *
     * @param failure the failure that reached the edge
     * @return true when this strategy knows what to say about it
     */
    boolean handles(Throwable failure);

    /**
     * Returns the code a client branches on.
     *
     * @return the code for this kind of failure
     */
    ErrorCode code();

    /**
     * Returns what this failure carries beyond the four every error has.
     *
     * <p>
     * Empty for most. A failure that carries more does so because a client
     * can act on it: which field was wrong, which constraint refused, how
     * long to wait.
     *
     * @param failure the failure that reached the edge
     * @return the extra members, which may be empty
     */
    default Map<String, Object> details(Throwable failure) {
        return Map.of();
    }
}
