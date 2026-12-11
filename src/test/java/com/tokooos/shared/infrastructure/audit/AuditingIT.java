package com.tokooos.shared.infrastructure.audit;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.shared.kernel.AuditActor;
import com.tokooos.shared.presentation.http.CorrelationId;
import com.tokooos.testsupport.AuditProbe;
import com.tokooos.testsupport.AuditProbeRepository;
import com.tokooos.testsupport.IntegrationTestBase;
import com.tokooos.testsupport.MovableTime;
import com.tokooos.testsupport.MutableClock;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Drives a real save and reads back what nobody wrote.
 *
 * <p>
 * The probe carries no audit values of its own, so anything found on it came
 * from the listener, the actor port and the clock working together through a
 * real provider and a real database.
 */
@Import(MovableTime.class)
class AuditingIT extends IntegrationTestBase {

    /**
     * Reaches the probe table the way a module's repository would.
     */
    @Autowired
    private AuditProbeRepository probes;

    /**
     * Runs work inside one transaction, so the boundary is the test's to set.
     */
    @Autowired
    private TransactionTemplate transaction;

    /**
     * The clock the listener reads, standing still until moved.
     */
    @Autowired
    private Clock clock;

    /**
     * Confirms a row arrives stamped although the caller set nothing.
     */
    @Test
    void stampsARowThatNobodyStamped() {
        AuditProbe saved = probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), label()));

        AuditProbe found = probes.findById(saved.id()).orElseThrow();

        assertThat(found.createdAt()).isNotNull();
        assertThat(found.updatedAt()).isNotNull();
    }

    /**
     * Confirms work with no request behind it is recorded as the system.
     *
     * <p>
     * The distinction this proves is the one an incident turns on: nobody
     * signed in and no request arrived, which is a different thing from a
     * visitor who simply has not signed in.
     *
     * <p>
     * The reference is cleared first because a thread that has served a
     * request may still carry one. Without that, this test runs in exactly
     * the situation it claims to be testing the absence of.
     */
    @Test
    void recordsWorkWithNoRequestBehindItAsTheSystem() {
        MDC.remove(CorrelationId.KEY);

        AuditProbe saved = probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), label()));

        AuditProbe found = probes.findById(saved.id()).orElseThrow();

        assertThat(found.createdBy()).isEqualTo(AuditActor.SYSTEM.name());
        assertThat(found.updatedBy()).isEqualTo(AuditActor.SYSTEM.name());
    }

    /**
     * Confirms a row is created and first changed at the same moment.
     *
     * <p>
     * A row whose first change predates or follows its creation reads as
     * having been touched by something nobody can find.
     */
    @Test
    void createsAndFirstChangesARowAtOneMoment() {
        AuditProbe saved = probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), label()));

        AuditProbe found = probes.findById(saved.id()).orElseThrow();

        assertThat(found.updatedAt()).isEqualTo(found.createdAt());
    }

    /**
     * Confirms a change moves only the change stamps.
     */
    @Test
    void leavesTheCreationStampAloneWhenARowChanges() {
        UUID id = UUID.randomUUID();
        AuditProbe saved = probes.saveAndFlush(new AuditProbe(id, label()));
        Instant created = saved.createdAt();

        ((MutableClock) clock).advanceBy(Duration.ofMinutes(5));
        transaction.executeWithoutResult(status -> probes.findById(id).orElseThrow().relabel(label()));

        AuditProbe found = probes.findById(id).orElseThrow();

        assertThat(found.createdAt()).isEqualTo(created);
        assertThat(found.updatedAt()).isEqualTo(created.plus(Duration.ofMinutes(5)));
    }

    /**
     * Confirms rows saved together cannot disagree about when it happened.
     *
     * <p>
     * The clock is moved between the two saves on purpose, so a listener that
     * reads it per row would stamp them five minutes apart and this would
     * fail. Reading it once per transaction is what keeps them together.
     */
    @Test
    void givesEveryRowInOneTransactionTheSameMoment() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        transaction.executeWithoutResult(status -> {
            probes.save(new AuditProbe(first, label()));
            ((MutableClock) clock).advanceBy(Duration.ofMinutes(5));
            probes.save(new AuditProbe(second, label()));
        });

        assertThat(probes.findById(first).orElseThrow().createdAt())
                .isEqualTo(probes.findById(second).orElseThrow().createdAt());
    }

    /**
     * Builds a label no other row in the suite holds.
     *
     * @return a value the unique index will accept
     */
    private static String label() {
        return UUID.randomUUID().toString();
    }
}
