package com.tokooos.shared.application.failure;

/**
 * Raised when the thing a request addresses does not exist.
 *
 * <p>
 * The message names the kind of thing and what was looked up, and is written
 * for whoever reads the log. The edge replaces it before anything is sent,
 * because a value repeated back answers whether that value is registered.
 * The structured constructors exist so the line reads the same wherever it is
 * raised, rather than drifting with whoever wrote the call.
 */
public class NotFoundException extends RuntimeException {

    /**
     * The kind of thing that was looked for, when it was given.
     */
    private final String subject;

    /**
     * Creates the failure with a message written at the call site.
     *
     * <p>
     * Prefer one of the structured constructors. This one is for the rare case
     * where neither a subject nor a key describes what was missing.
     *
     * @param message what kind of thing was missing
     */
    public NotFoundException(String message) {
        super(message);
        this.subject = null;
    }

    /**
     * Creates the failure for something looked up by its identity.
     *
     * @param subject the kind of thing, such as Member
     * @param id the identity that matched nothing
     */
    public NotFoundException(String subject, Object id) {
        super("Could not find " + subject + " with id: " + id);
        this.subject = subject;
    }

    /**
     * Creates the failure for something looked up by something other than its identity.
     *
     * @param subject the kind of thing, such as Member
     * @param keyName what was searched on, such as email
     * @param keyValue the value that matched nothing
     */
    public NotFoundException(String subject, String keyName, Object keyValue) {
        super("Could not find " + subject + " with " + keyName + ": " + keyValue);
        this.subject = subject;
    }

    /**
     * Returns the kind of thing that was looked for.
     *
     * @return the subject, or null when the message was written at the call site
     */
    public String subject() {
        return subject;
    }
}
