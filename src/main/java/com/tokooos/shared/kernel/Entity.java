package com.tokooos.shared.kernel;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import java.util.UUID;

/**
 * The base every persisted type extends.
 *
 * <p>
 * Identity is the identifier and nothing else, so equality is defined on it by
 * hand. Generated equality over every field loads lazy relations and changes
 * across a flush, which breaks set membership inside a transaction.
 */
@MappedSuperclass
public abstract class Entity {

    /**
     * What every entity hashes to, so proxying and persistence cannot change it.
     */
    private static final int CONSTANT_HASH = 31;

    /**
     * Assigned by the application, never by a database sequence.
     */
    @Id
    @Column(nullable = false, updatable = false)
    protected UUID id;

    /**
     * Written by the auditing listener. Application code never assigns it.
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    protected Instant createdAt;

    /**
     * Who created the row: a member identifier, or an {@link AuditActor} name.
     *
     * <p>
     * Text rather than an identifier, because a row created by a background job
     * or by a visitor who has not signed in still has an author worth naming.
     * A null here would collapse those two cases into one.
     */
    @Column(name = "created_by", updatable = false, length = 64)
    protected String createdBy;

    /**
     * Written by the auditing listener on every change.
     */
    @Column(name = "updated_at", nullable = false)
    protected Instant updatedAt;

    /**
     * Who last changed the row: a member identifier, or an {@link AuditActor} name.
     */
    @Column(name = "updated_by", length = 64)
    protected String updatedBy;

    /**
     * Returns the identity of this entity.
     *
     * @return the identifier, assigned once at construction
     */
    public UUID id() {
        return id;
    }

    /**
     * Returns when the row was created.
     *
     * @return the creation instant
     */
    public Instant createdAt() {
        return createdAt;
    }

    /**
     * Returns who created the row.
     *
     * @return a member identifier, or the name of the actor that stood in for one
     */
    public String createdBy() {
        return createdBy;
    }

    /**
     * Returns when the row last changed.
     *
     * @return the last change instant
     */
    public Instant updatedAt() {
        return updatedAt;
    }

    /**
     * Returns who last changed the row.
     *
     * @return a member identifier, or the name of the actor that stood in for one
     */
    public String updatedBy() {
        return updatedBy;
    }

    /**
     * Records who created this row and when.
     *
     * <p>
     * Called by the auditing listener on the way to the database and by
     * nothing else. An architecture test holds every other package to that,
     * because a caller that stamps its own row writes a history nobody can
     * trust afterwards.
     *
     * @param at when the row was created
     * @param by the member identifier, or the name of the actor standing in
     */
    public void recordCreation(Instant at, String by) {
        this.createdAt = at;
        this.createdBy = by;
    }

    /**
     * Records who last changed this row and when.
     *
     * @param at when the row changed
     * @param by the member identifier, or the name of the actor standing in
     */
    public void recordChange(Instant at, String by) {
        this.updatedAt = at;
        this.updatedBy = by;
    }

    /**
     * Compares on identity alone, never on field values.
     *
     * <p>
     * Two entities of the same type are the same entity when they carry the same
     * identifier. An entity without one equals only itself, so an unsaved object
     * never collides with another. A lazily loaded association is a generated
     * subclass rather than the type itself, so the check accepts either side
     * being a subtype of the other.
     *
     * @param other the object to compare against
     * @return true when both are the same type and carry the same identifier
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Entity that)) {
            return false;
        }
        // A lazily loaded association is a generated subclass, so compare both ways round.
        if (!getClass().isInstance(other) && !other.getClass().isInstance(this)) {
            return false;
        }
        return id != null && id.equals(that.id());
    }

    /**
     * Hashes the same for every entity, on purpose.
     *
     * <p>
     * Neither the identifier nor the type can be used. The identifier may be
     * null until persistence, and a hash that changes while the object sits in
     * a set loses it. The type is worse: a lazily loaded association is a
     * generated subclass, so an entity and its stand-in would hash differently
     * while comparing equal, which breaks the contract in the one place it
     * matters.
     *
     * <p>
     * The cost is that entities in a hash collection all land in one bucket.
     * Domain collections are small, and correctness is not negotiable.
     *
     * @return a hash stable for the life of the object and shared by all of them
     */
    @Override
    public int hashCode() {
        return CONSTANT_HASH;
    }
}
