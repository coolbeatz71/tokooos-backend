package com.tokooos.shared.application.failure;

/**
 * Raised when the input is wrong in a way validation does not express.
 *
 * <p>
 * Validation covers shape and range. This covers the rest: a combination that
 * cannot hold, or a value that is only wrong given another.
 */
public class BadRequestException extends RuntimeException {

    /**
     * The input that was wrong, so a form can mark it.
     */
    private final String field;

    /**
     * Creates the failure for an input that cannot be accepted.
     *
     * @param field the input that was wrong
     * @param message why it cannot be accepted
     */
    public BadRequestException(String field, String message) {
        super(message);
        this.field = field;
    }

    /**
     * Returns the input that was wrong.
     *
     * @return the field name
     */
    public String field() {
        return field;
    }
}
