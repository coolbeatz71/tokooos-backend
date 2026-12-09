package com.tokooos.shared.infrastructure.actor;

import com.tokooos.shared.application.actor.CurrentActor;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The actor behind work that no request asked for.
 *
 * <p>
 * Answers for a scheduled job, a startup runner and a migration, where there
 * is nobody to attribute a write to. The web implementation replaces it for
 * anything arriving over the wire.
 */
public class SystemActor implements CurrentActor {

    /**
     * Returns no member, because no member asked for this.
     *
     * @return always empty
     */
    @Override
    public Optional<UUID> memberId() {
        return Optional.empty();
    }

    /**
     * Returns no roles, because authorisation is a question about a caller.
     *
     * @return always empty
     */
    @Override
    public Set<String> roles() {
        return Set.of();
    }

    /**
     * Returns no permissions, so background work cannot borrow a capability.
     *
     * @return always empty
     */
    @Override
    public Set<String> permissions() {
        return Set.of();
    }

    /**
     * Refuses every capability.
     *
     * <p>
     * Background work that needs to bypass a check does so deliberately in its
     * own code, rather than by holding an actor that says yes to everything.
     *
     * @param permission the capability being checked
     * @return always false
     */
    @Override
    public boolean hasPermission(String permission) {
        return false;
    }

    /**
     * Reports that nobody proved who they are.
     *
     * @return always false
     */
    @Override
    public boolean isAuthenticated() {
        return false;
    }

    /**
     * Reports that there is no request behind this work.
     *
     * <p>
     * This is what separates a background write, recorded as {@code SYSTEM},
     * from a visitor who has not signed in, recorded as {@code ANONYMOUS}.
     *
     * @return always false
     */
    @Override
    public boolean hasRequestContext() {
        return false;
    }
}
