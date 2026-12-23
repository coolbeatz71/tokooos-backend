package com.tokooos.shared.application.persistence;

import java.util.Optional;

/**
 * Recognises a failure the database raised because a value was already taken.
 *
 * <p>
 * Declared here and implemented against a driver below, so the code that
 * decides what a duplicate means to a caller never imports one. Which
 * constraint refused is carried out separately, because the name is what lets
 * a caller be told what to change.
 */
public interface UniqueConstraintDetector {

    /**
     * Reports whether a failure came from a value already being taken.
     *
     * @param failure the failure the provider raised
     * @return true when the database refused a duplicate
     */
    boolean isUniqueViolation(Throwable failure);

    /**
     * Names the constraint that refused.
     *
     * <p>
     * Empty when the driver did not say, which happens with some statements.
     * A caller that cannot name the constraint says the value is taken without
     * saying which one, rather than guessing.
     *
     * @param failure the failure the provider raised
     * @return the constraint name, or empty when the driver did not say
     */
    Optional<String> constraintName(Throwable failure);
}
