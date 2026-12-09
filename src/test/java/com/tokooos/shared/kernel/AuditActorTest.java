package com.tokooos.shared.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Covers the two names the audit columns hold when no member is signed in.
 *
 * <p>
 * The names are written into rows and read back during an incident, so a
 * rename is a data migration rather than a refactor. The assertions below
 * exist to make that cost visible to whoever tries it.
 */
class AuditActorTest {

    /**
     * Confirms the stored names are the ones an incident report expects.
     */
    @Test
    void writesTheNamesAnIncidentReportExpects() {
        assertThat(AuditActor.SYSTEM.name()).isEqualTo("SYSTEM");
        assertThat(AuditActor.ANONYMOUS.name()).isEqualTo("ANONYMOUS");
    }

    /**
     * Confirms a stored name resolves back to its actor.
     */
    @Test
    void readsAStoredNameBackToItsActor() {
        assertThat(AuditActor.valueOf("ANONYMOUS")).isEqualTo(AuditActor.ANONYMOUS);
    }

    /**
     * Confirms the two cases are not collapsed into one.
     */
    @Test
    void keepsTheTwoCasesApart() {
        assertThat(AuditActor.values()).containsExactly(AuditActor.SYSTEM, AuditActor.ANONYMOUS);
    }

    /**
     * Confirms every name fits the column that stores it.
     */
    @Test
    void fitsTheColumnThatStoresIt() {
        for (AuditActor actor : AuditActor.values()) {
            assertThat(actor.name().length()).isLessThanOrEqualTo(64);
        }
    }
}
