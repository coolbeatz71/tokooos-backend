package com.tokooos.shared.application.actor;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Who is behind the operation being handled.
 *
 * <p>
 * Implemented at the edge, where the credential is verified once. No handler
 * parses a token, reads a header, or touches the request, which is what lets a
 * handler be tested without one.
 */
public interface CurrentActor {

    /**
     * Returns the member the operation is being carried out for.
     *
     * <p>
     * Empty is a normal answer rather than an error, and it covers two different
     * situations: a visitor who has not signed in, and work with no caller at
     * all. {@link #hasRequestContext()} is what tells those apart.
     *
     * @return the member, or empty when nobody is signed in
     */
    Optional<UUID> memberId();

    /**
     * Returns the roles the caller holds.
     *
     * <p>
     * Roles describe who someone is in the team. They are not what a decision is
     * made on: a role is a bundle that changes, so code asks about a permission
     * instead.
     *
     * @return the role names, empty when nobody is signed in
     */
    Set<String> roles();

    /**
     * Returns every capability the caller holds.
     *
     * <p>
     * Resolved once at the edge rather than asked for one at a time, because a
     * screen that renders what a member may do needs the whole set, and
     * answering individually would ask the same question repeatedly.
     *
     * @return the permission names, empty when nobody is signed in
     */
    Set<String> permissions();

    /**
     * Reports whether the caller holds a named capability.
     *
     * <p>
     * This is what authorisation asks. Checking a role name couples the decision
     * to a bundle that will be renamed or split, while a permission is the thing
     * the code actually needs.
     *
     * @param permission the capability being checked, such as a dotted capability name
     * @return true when the caller holds it
     */
    boolean hasPermission(String permission);

    /**
     * Reports whether the caller proved who they are.
     *
     * @return true when a valid credential was presented
     */
    boolean isAuthenticated();

    /**
     * Reports whether a request is in flight at all.
     *
     * <p>
     * False inside a scheduled job, a startup runner or a migration, where there
     * is no caller to attribute anything to. The auditing listener needs this to
     * tell {@code SYSTEM} from {@code ANONYMOUS}: without it, an unauthenticated
     * visitor and a background job are indistinguishable, because both have no
     * member.
     *
     * @return true when the operation came from a request
     */
    boolean hasRequestContext();
}
