package com.tokooos.shared.presentation.error;

/**
 * What a client branches on when an operation fails.
 *
 * <p>
 * The code is the contract and the message is not. A message is prose and
 * will be reworded, translated and shortened; a client that matches on it
 * breaks the first time somebody improves it.
 */
public enum ErrorCode {

    /**
     * The thing addressed does not exist.
     */
    NOT_FOUND,

    /**
     * The state does not allow this now.
     */
    CONFLICT,

    /**
     * The input is wrong beyond what validation expresses.
     */
    BAD_REQUEST,

    /**
     * Not signed in, or the credential is not valid.
     */
    UNAUTHENTICATED,

    /**
     * Signed in, and not allowed.
     */
    FORBIDDEN,

    /**
     * Too many attempts.
     */
    RATE_LIMITED,

    /**
     * A rule in the domain refused.
     */
    RULE_VIOLATION,

    /**
     * Nobody classified this, so the client is told nothing about it.
     */
    INTERNAL
}
