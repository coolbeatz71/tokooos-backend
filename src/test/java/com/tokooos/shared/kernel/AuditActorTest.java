package com.tokooos.shared.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.Column;
import org.junit.jupiter.api.Test;

/**
 * Holds the stand-in actors to the column that stores them.
 *
 * <p>
 * These names are written into rows and read back during an incident, so a
 * rename is a data migration rather than a refactor, and a column narrowed
 * below the longest of them truncates silently on write.
 */
class AuditActorTest {

    /**
     * Confirms the stored names are the ones already written in existing rows.
     */
    @Test
    void writesTheNamesAlreadyInExistingRows() {
        assertThat(AuditActor.SYSTEM.name()).isEqualTo("SYSTEM");
        assertThat(AuditActor.ANONYMOUS.name()).isEqualTo("ANONYMOUS");
    }

    /**
     * Confirms every name fits the audit column as the entity declares it.
     *
     * <p>
     * The limit is read from the mapping rather than repeated here, so
     * narrowing the column fails this test instead of truncating a row.
     *
     * @throws NoSuchFieldException when the audit column is renamed
     */
    @Test
    void fitsTheAuditColumnAsTheEntityDeclaresIt() throws NoSuchFieldException {
        int limit = Entity.class.getDeclaredField("createdBy").getAnnotation(Column.class).length();

        for (AuditActor actor : AuditActor.values()) {
            assertThat(actor.name().length()).isLessThanOrEqualTo(limit);
        }
    }
}
