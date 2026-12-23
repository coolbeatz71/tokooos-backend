package com.tokooos.shared.kernel;

import java.time.Instant;

/**
 * A persisted type the product withdraws rather than destroys.
 *
 * <p>
 * Implementing this is a declaration, not a mechanism: the filter and the
 * rewritten delete are mapping annotations the concrete type carries, because
 * the provider has no way to apply either across a hierarchy. An architecture
 * test holds every implementation to carrying both.
 */
public interface SoftDeletable {

    /**
     * Returns when the row was withdrawn.
     *
     * @return the moment of withdrawal, or null while the row is in use
     */
    Instant deletedAt();
}
