package com.tokooos.shared.infrastructure.audit;

import com.tokooos.shared.application.actor.CurrentActor;
import com.tokooos.shared.kernel.AuditActor;
import com.tokooos.shared.kernel.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Stamps who touched a row and when, on the way to the database.
 *
 * <p>
 * Registered as a default entity listener in {@code META-INF/orm.xml} rather
 * than named by an annotation, because the entity it stamps lives in the
 * kernel and the kernel may not name anything in this tier.
 */
@Component
@RequiredArgsConstructor
public class AuditingListener {

    /**
     * Who the request belongs to, resolved at the edge.
     */
    private final CurrentActor currentActor;

    /**
     * The one source of time, so a test can move it.
     */
    private final Clock clock;

    /**
     * Stamps a row being created, and its first change at the same moment.
     *
     * <p>
     * Takes anything, because a default listener is called for every type in
     * the unit, and the unit holds types that are not ours: the event registry
     * keeps its own. Declaring the parameter narrowly does not filter them, it
     * fails on them.
     *
     * @param candidate the row about to be inserted, ours or not
     */
    @PrePersist
    void onInsert(Object candidate) {
        if (!(candidate instanceof Entity entity)) {
            return;
        }

        Instant now = AuditInstant.forThisTransaction(clock);
        String actor = resolveActor();

        entity.recordCreation(now, actor);
        entity.recordChange(now, actor);
    }

    /**
     * Stamps a row being changed.
     *
     * @param candidate the row about to be updated, ours or not
     */
    @PreUpdate
    void onChange(Object candidate) {
        if (!(candidate instanceof Entity entity)) {
            return;
        }

        entity.recordChange(AuditInstant.forThisTransaction(clock), resolveActor());
    }

    /**
     * Names whoever is behind the write.
     *
     * <p>
     * A signed in member is named by identifier. Without one, the request
     * itself is the evidence: a visitor who has not signed in is not the same
     * as a job nobody asked for, and an incident turns on telling them apart.
     *
     * @return the member identifier, or the name of the actor standing in
     */
    private String resolveActor() {
        return currentActor
                .memberId()
                .map(UUID::toString)
                .orElseGet(() -> currentActor.hasRequestContext()
                        ? AuditActor.ANONYMOUS.name()
                        : AuditActor.SYSTEM.name());
    }
}
