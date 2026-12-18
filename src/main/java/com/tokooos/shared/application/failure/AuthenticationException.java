package com.tokooos.shared.application.failure;

/**
 * Raised when the caller is not signed in, or the credential is not valid.
 *
 * <p>
 * Carries no detail on purpose. Telling a caller whether the account exists,
 * or whether a token was expired rather than forged, turns sign in into a way
 * to discover accounts and confirm stolen credentials.
 */
public class AuthenticationException extends RuntimeException {

    /**
     * Creates the failure for a caller who is not authenticated.
     *
     * @param message a reason that is the same for every cause
     */
    public AuthenticationException(String message) {
        super(message);
    }
}
