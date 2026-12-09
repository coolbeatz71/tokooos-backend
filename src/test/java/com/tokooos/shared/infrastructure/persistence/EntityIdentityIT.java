package com.tokooos.shared.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.testsupport.AuditProbe;
import com.tokooos.testsupport.AuditProbeRepository;
import com.tokooos.testsupport.BaseIntegrationTest;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Compares the same row loaded twice, which is where identity is decided.
 *
 * <p>
 * Inside one transaction the provider hands back the object it already has,
 * so equality is never asked. Two transactions produce two objects for one
 * row, and whether they are the same thing is a question only the base can
 * answer. A wrong answer shows up as a row appearing twice in a collection.
 */
class EntityIdentityIT extends BaseIntegrationTest {

    /**
     * Writes and reads the rows under test.
     */
    @Autowired
    private AuditProbeRepository probes;

    /**
     * Gives each load a transaction of its own.
     */
    @Autowired
    private TransactionTemplate transaction;

    /**
     * Confirms one row loaded twice is one thing, in a collection as well.
     */
    @Test
    void treatsOneRowLoadedTwiceAsOneThing() {
        UUID id = probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), label())).id();

        AuditProbe first = loadInItsOwnTransaction(id);
        AuditProbe second = loadInItsOwnTransaction(id);

        assertThat(first).isNotSameAs(second).isEqualTo(second).hasSameHashCodeAs(second);
        assertThat(new HashSet<>(Set.of(first))).contains(second);
    }

    /**
     * Confirms two rows are two things however alike they otherwise are.
     */
    @Test
    void keepsTwoRowsApart() {
        UUID one = probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), label())).id();
        UUID other = probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), label())).id();

        assertThat(loadInItsOwnTransaction(one)).isNotEqualTo(loadInItsOwnTransaction(other));
    }

    /**
     * Loads a row in a transaction nothing else shares.
     *
     * @param id the row to load
     * @return the loaded row, a different object each time
     */
    private AuditProbe loadInItsOwnTransaction(UUID id) {
        return transaction.execute(status -> probes.findByIdOrThrow(id));
    }

    /**
     * Builds a label no other row in the suite holds.
     *
     * @return a value the unique index will accept
     */
    private static String label() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
