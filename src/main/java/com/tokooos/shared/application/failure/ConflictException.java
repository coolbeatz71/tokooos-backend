package com.tokooos.shared.application.failure;

/**
 * Raised when the current state does not allow what was asked.
 *
 * <p>
 * Carries the constraint by a name the client already knows, so a form can
 * mark the field that clashed rather than showing a database message.
 */
public class ConflictException extends RuntimeException {

    /**
     * The constraint that refused, named as the client knows it.
     */
    private final String constraint;

    /**
     * Creates the failure for a state that refuses the operation.
     *
     * @param constraint the constraint that refused
     * @param message what the caller may do about it
     */
    public ConflictException(String constraint, String message) {
        super(message);
        this.constraint = constraint;
    }

    /**
     * Returns the constraint that refused.
     *
     * @return the constraint name
     */
    public String constraint() {
        return constraint;
    }
}
