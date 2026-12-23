package com.tokooos.shared.infrastructure.actor;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Holds background work to having no authority of its own.
 *
 * <p>
 * This actor answers for every scheduled job, startup runner and migration.
 * An implementation that said yes to a capability would hand all of them the
 * right to do anything, without any of them asking for it.
 */
class SystemActorTest {

    /**
     * The actor under test.
     */
    private final SystemActor actor = new SystemActor();

    /**
     * Confirms background work holds no capability whatsoever.
     */
    @Test
    void holdsNoCapability() {
        assertThat(actor.hasPermission("content.publish")).isFalse();
        assertThat(actor.permissions()).isEmpty();
        assertThat(actor.roles()).isEmpty();
    }

    /**
     * Confirms background work never counts as somebody who signed in.
     */
    @Test
    void neverCountsAsSignedIn() {
        assertThat(actor.isAuthenticated()).isFalse();
        assertThat(actor.memberId()).isEmpty();
    }

    /**
     * Confirms background work is told apart from a visitor.
     *
     * <p>
     * Both lack a member. Only this tells the auditing listener which of the
     * two to record, and an incident turns on the difference.
     */
    @Test
    void isToldApartFromAVisitor() {
        assertThat(actor.hasRequestContext()).isFalse();
    }
}
