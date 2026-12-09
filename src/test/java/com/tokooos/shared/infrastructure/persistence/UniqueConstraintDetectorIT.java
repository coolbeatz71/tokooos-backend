package com.tokooos.shared.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.tokooos.shared.application.persistence.UniqueConstraintDetector;
import com.tokooos.testsupport.AuditProbe;
import com.tokooos.testsupport.AuditProbeRepository;
import com.tokooos.testsupport.BaseIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Provokes a real duplicate and reads what came back.
 *
 * <p>
 * Written against the database rather than a hand built exception, because
 * the thing being proved is how far the driver's failure is wrapped by the
 * time anything sees it, which no stand-in can reproduce honestly.
 */
class UniqueConstraintDetectorIT extends BaseIntegrationTest {

    /**
     * The detector under test.
     */
    @Autowired
    private UniqueConstraintDetector detector;

    /**
     * Writes the rows that provoke the refusal.
     */
    @Autowired
    private AuditProbeRepository probes;

    /**
     * Confirms a duplicate is told apart from every other write failure.
     */
    @Test
    void recognisesAValueThatWasAlreadyTaken() {
        assertThat(detector.isUniqueViolation(duplicate())).isTrue();
    }

    /**
     * Confirms the constraint that refused is carried out by name.
     *
     * <p>
     * The name is what lets a caller be told which value to change. Without
     * it the only honest message is that something was taken.
     */
    @Test
    void namesTheConstraintThatRefused() {
        assertThat(detector.constraintName(duplicate())).contains("uq_audit_probe_label");
    }

    /**
     * Confirms an unrelated failure is not read as a duplicate.
     */
    @Test
    void leavesAnUnrelatedFailureAlone() {
        assertThat(detector.isUniqueViolation(new IllegalStateException("something else"))).isFalse();
    }

    /**
     * Writes the same label twice and returns what the database refused with.
     *
     * @return the failure raised by the second write
     */
    private Throwable duplicate() {
        String taken = UUID.randomUUID().toString().substring(0, 8);
        probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), taken));

        return catchThrowable(() -> probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), taken)));
    }
}
