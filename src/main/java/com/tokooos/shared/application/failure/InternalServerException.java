package com.tokooos.shared.application.failure;

/**
 * Raised when something went wrong that the caller cannot act on.
 *
 * <p>
 * Also the name reported for any failure nobody classified, so a client sees
 * one answer for everything it can do nothing about rather than the name of
 * whatever happened to break.
 */
public class InternalServerException extends RuntimeException {

    /**
     * Creates the failure with a message for whoever reads the log.
     *
     * @param message what went wrong
     */
    public InternalServerException(String message) {
        super(message);
    }

    /**
     * Creates the failure around the one that caused it.
     *
     * @param message what went wrong
     * @param cause what caused it
     */
    public InternalServerException(String message, Throwable cause) {
        super(message, cause);
    }
}
