package com.tokooos.shared.application.persistence;

/**
 * Recognises a failure the database raised because a value was already taken.
 *
 * <p>
 * Declared here and implemented against a driver below, so the code that
 * decides what a duplicate means to a caller never imports one. What the
 * constraint is called is deliberately not carried: it is a schema identifier,
 * and a caller that learns one has learned a table and a column.
 */
public interface UniqueConstraintDetector {

    /**
     * Reports whether a failure came from a value already being taken.
     *
     * @param failure the failure the provider raised
     * @return true when the database refused a duplicate
     */
    boolean isUniqueViolation(Throwable failure);
}
