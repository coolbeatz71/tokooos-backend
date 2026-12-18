package com.tokooos.shared.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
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
     * Confirms something that is not an entity at all is never equal.
     */
    @Test
    void refusesToEqualSomethingThatIsNotAnEntity() {
        assertThat(new Member(UUID.randomUUID(), "one")).isNotEqualTo("not an entity").isNotEqualTo(null);
    }

    /**
     * Confirms the audit columns are readable once the listener has written them.
     */
    @Test
    void readsBackWhatTheAuditingListenerWrote() {
        Member member = new Member(UUID.randomUUID(), "one");
        Instant written = Instant.ofEpochSecond(1_700_000_000);

        member.recordAudit(written, "SYSTEM", written.plusSeconds(60), "ANONYMOUS");

        assertThat(member.createdAt()).isEqualTo(written);
        assertThat(member.createdBy()).isEqualTo("SYSTEM");
        assertThat(member.updatedAt()).isEqualTo(written.plusSeconds(60));
        assertThat(member.updatedBy()).isEqualTo("ANONYMOUS");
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

        /**
         * Writes what the auditing listener writes, so the accessors can be read.
         *
         * @param created when the row was created
         * @param creator who created it
         * @param updated when the row last changed
         * @param updater who last changed it
         */
        private void recordAudit(Instant created, String creator, Instant updated, String updater) {
            this.createdAt = created;
            this.createdBy = creator;
            this.updatedAt = updated;
            this.updatedBy = updater;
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
