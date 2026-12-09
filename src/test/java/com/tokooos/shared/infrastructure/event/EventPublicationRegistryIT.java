package com.tokooos.shared.infrastructure.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.tokooos.testsupport.BaseIntegrationTest;
import com.tokooos.testsupport.ProbeHappened;
import com.tokooos.testsupport.RegistryProbe;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Proves an event and the change that caused it commit together.
 *
 * <p>
 * The registry is the framework's, but the table is ours: it is a versioned
 * migration rather than something created at runtime, so a column the
 * framework expects and the migration lacks would surface here and nowhere
 * else until the first event was published in production.
 */
class EventPublicationRegistryIT extends BaseIntegrationTest {

    /**
     * How long to wait for a listener that runs after the commit.
     */
    private static final Duration PATIENCE = Duration.ofSeconds(10);

    /**
     * Publishes the event the registry records.
     */
    @Autowired
    private ApplicationEventPublisher events;

    /**
     * Sets the transaction boundary the publication belongs to.
     */
    @Autowired
    private TransactionTemplate transaction;

    /**
     * Reads the registry's own table directly.
     */
    @Autowired
    private JdbcClient database;

    /**
     * The listener the registry records a publication for.
     */
    @Autowired
    private RegistryProbe probe;

    /**
     * Forgets what earlier tests delivered.
     */
    @BeforeEach
    void forgetEarlierDeliveries() {
        probe.forget();
    }

    /**
     * Confirms a committed event is recorded and then completed.
     *
     * <p>
     * Recorded inside the transaction and completed after the listener
     * returns, which is what makes an event impossible without the change
     * that caused it.
     */
    @Test
    void recordsACommittedEventAndCompletesIt() {
        UUID id = UUID.randomUUID();

        transaction.executeWithoutResult(status -> events.publishEvent(new ProbeHappened(id)));

        await().atMost(PATIENCE).untilAsserted(() -> assertThat(probe.deliveries()).isEqualTo(1));
        await().atMost(PATIENCE).untilAsserted(() -> assertThat(incomplete(id)).isZero());
        assertThat(publications(id)).isEqualTo(1);
    }

    /**
     * Confirms a change that never committed leaves no event behind.
     *
     * <p>
     * This is the half that cannot be tested by publishing alone: an event
     * surviving a rolled back transaction would tell every other module that
     * something happened which did not.
     */
    @Test
    void leavesNothingBehindWhenTheChangeIsAbandoned() {
        UUID id = UUID.randomUUID();

        transaction.executeWithoutResult(status -> {
            events.publishEvent(new ProbeHappened(id));
            status.setRollbackOnly();
        });

        assertThat(publications(id)).isZero();
        assertThat(probe.deliveries()).isZero();
    }

    /**
     * Counts the publications recorded for one occurrence.
     *
     * @param id what distinguishes the occurrence
     * @return how many publications the registry holds for it
     */
    private int publications(UUID id) {
        return database
                .sql("SELECT count(*) FROM events.event_publication WHERE serialized_event LIKE :needle")
                .param("needle", "%" + id + "%")
                .query(Integer.class)
                .single();
    }

    /**
     * Counts the publications for one occurrence that are not finished.
     *
     * @param id what distinguishes the occurrence
     * @return how many are still outstanding
     */
    private int incomplete(UUID id) {
        return database
                .sql("SELECT count(*) FROM events.event_publication"
                        + " WHERE serialized_event LIKE :needle AND completion_date IS NULL")
                .param("needle", "%" + id + "%")
                .query(Integer.class)
                .single();
    }
}
