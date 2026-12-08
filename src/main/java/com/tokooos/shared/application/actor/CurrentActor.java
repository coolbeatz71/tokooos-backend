package com.tokooos.shared.application.actor;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Who is making the request being handled.
 *
 * <p>
 * Implemented at the edge, where the credential is verified once. No handler
 * parses a token, reads a header, or touches the request, which is what lets a
 * handler be tested without one.
 */
public interface CurrentActor {

    /**
     * Returns the member making the request.
     *
     * <p>
     * Empty is a normal answer, not an error: a visitor without an account may
     * read, and the auditing listener records that case deliberately.
     *
     * @return the member, or empty when the caller is anonymous
     */
    Optional<UUID> memberId();

    /**
     * Returns the roles the caller holds.
     *
     * @return the role names, empty for an anonymous caller
     */
    Set<String> roles();

    /**
     * Reports whether the caller proved who they are.
     *
     * @return true when a valid credential was presented
     */
    boolean isAuthenticated();
}
