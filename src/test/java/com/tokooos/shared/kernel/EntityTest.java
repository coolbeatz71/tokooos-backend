package com.tokooos.shared.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Covers the equality contract every persisted type inherits.
 *
 * <p>
 * The cases here are the ones that bite in a transaction: a field changing
 * after an object joined a set, and two types that happen to share an
 * identifier.
 */
class EntityTest {

    /**
     * Confirms two instances of a type with the same identifier are equal.
     */
    @Test
    void treatsTwoInstancesWithTheSameIdentifierAsOne() {
        UUID id = UUID.randomUUID();

        assertThat(new Member(id, "one")).isEqualTo(new Member(id, "two"));
    }

    /**
     * Confirms a changed field does not change equality or membership.
     */
    @Test
    void survivesAFieldChangingWhileTheObjectSitsInASet() {
        Member member = new Member(UUID.randomUUID(), "before");
        Set<Member> members = new HashSet<>(Set.of(member));

        member.rename("after");

        assertThat(members).contains(member);
    }

    /**
     * Confirms different identifiers are different entities.
     */
    @Test
    void treatsDifferentIdentifiersAsDifferentEntities() {
        assertThat(new Member(UUID.randomUUID(), "one")).isNotEqualTo(new Member(UUID.randomUUID(), "one"));
    }

    /**
     * Confirms an identifier shared across types does not make them equal.
     */
    @Test
    void refusesToEqualAnotherTypeHoldingTheSameIdentifier() {
        UUID id = UUID.randomUUID();

        assertThat(new Member(id, "one")).isNotEqualTo(new Session(id));
    }

    /**
     * Confirms an entity with no identifier equals only itself.
     */
    @Test
    void treatsAnUnsavedEntityAsEqualOnlyToItself() {
        Member first = new Member(null, "one");
        Member second = new Member(null, "one");

        assertThat(first).isEqualTo(first).isNotEqualTo(second);
    }

    /**
     * A member, standing in for any aggregate during the test.
     */
    private static final class Member extends Entity {

        /**
         * Changed during the test to prove it does not affect equality.
         */
        private String name;

        /**
         * Creates a member with the given identity.
         *
         * @param id the identity, which may be null before persistence
         * @param name any value, never part of equality
         */
        private Member(UUID id, String name) {
            this.id = id;
            this.name = name;
        }

        /**
         * Changes the name, which equality must ignore.
         *
         * @param replacement the new name
         */
        private void rename(String replacement) {
            this.name = replacement;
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
