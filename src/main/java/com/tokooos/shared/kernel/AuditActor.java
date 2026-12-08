package com.tokooos.shared.kernel;

/**
 * The non-user actors written to the audit columns when no member is signed in.
 *
 * <p>
 * Two values rather than one, because they answer different questions during an
 * incident: whether a human was involved at all, and whether one was involved
 * but had not identified themselves yet.
 */
public enum AuditActor {

    /**
     * A background job, a seeder or a migration. No request was in flight.
     */
    SYSTEM,

    /**
     * An unauthenticated request, such as registration or sign in.
     */
    ANONYMOUS
}
