package com.tokooos.shared.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Covers the case a lazily loaded association creates.
 *
 * <p>
 * The persistence layer hands back a generated subclass rather than the type
 * itself, so an entity and its proxy would compare unequal under a plain class
 * check. That is the set membership failure equality exists to prevent, so it
 * is proved here with a subclass standing in for the generated one.
 */
class EntityProxyEqualityTest {

    /**
     * Confirms an entity equals the subclass that stands in for it.
     */
    @Test
    void treatsAStandInForAnEntityAsThatEntity() {
        UUID id = UUID.randomUUID();

        Entity member = new Member(id);
        Entity standIn = new LazilyLoadedMember(id);

        assertThat(member).isEqualTo(standIn);
    }

    /**
     * Confirms equality holds whichever side is the stand-in.
     */
    @Test
    void holdsWhicheverSideIsTheStandIn() {
        UUID id = UUID.randomUUID();

        Entity standIn = new LazilyLoadedMember(id);
        Entity member = new Member(id);

        assertThat(standIn).isEqualTo(member);
    }

    /**
     * Confirms an entity and its stand-in hash alike, as equality demands.
     *
     * <p>
     * Equal objects must hash alike or a collection loses them. The stand-in
     * is a generated subclass, so anything derived from the type would hash
     * differently and break that in exactly the case the subclass exists for.
     */
    @Test
    void hashesAStandInTheSameAsTheEntityItStandsFor() {
        UUID id = UUID.randomUUID();

        Entity member = new Member(id);
        Entity standIn = new LazilyLoadedMember(id);

        assertThat(standIn).hasSameHashCodeAs(member);
    }

    /**
     * Confirms two unrelated types are still told apart.
     */
    @Test
    void stillSeparatesTwoUnrelatedTypes() {
        UUID id = UUID.randomUUID();

        Entity member = new Member(id);
        Entity session = new Session(id);

        assertThat(member).isNotEqualTo(session);
    }

    /**
     * A member, standing in for any aggregate.
     */
    private static class Member extends Entity {

        /**
         * Creates a member with the given identity.
         *
         * @param id the identity to carry
         */
        private Member(UUID id) {
            this.id = id;
        }
    }

    /**
     * What the persistence layer hands back for a lazy association.
     */
    private static final class LazilyLoadedMember extends Member {

        /**
         * Creates the stand-in for a member with the given identity.
         *
         * @param id the identity to carry
         */
        private LazilyLoadedMember(UUID id) {
            super(id);
        }
    }

    /**
     * A second type, used to prove equality is not identifier alone.
     */
    private static final class Session extends Entity {

        /**
         * Creates a session with the given identity.
         *
         * @param id the identity to carry
         */
        private Session(UUID id) {
            this.id = id;
        }
    }
}
