package com.tokooos.shared.application.failure;

/**
 * Raised when the caller is signed in but not allowed.
 *
 * <p>
 * Distinct from the authentication failure because the answer differs: one
 * asks the caller to sign in, the other tells them signing in will not help.
 */
public class AuthorizationException extends RuntimeException {

    /**
     * Creates the failure for a caller who may not do this.
     *
     * @param message what was refused
     */
    public AuthorizationException(String message) {
        super(message);
    }
}
