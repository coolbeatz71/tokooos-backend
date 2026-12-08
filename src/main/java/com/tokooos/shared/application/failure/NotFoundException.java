package com.tokooos.shared.application.failure;

/**
 * Raised when the thing a request addresses does not exist.
 *
 * <p>
 * The message names the kind of thing, never the query that found nothing,
 * because an error that describes the search describes the schema.
 */
public class NotFoundException extends RuntimeException {

    /**
     * Creates the failure for something that could not be found.
     *
     * @param message what kind of thing was missing
     */
    public NotFoundException(String message) {
        super(message);
    }
}
