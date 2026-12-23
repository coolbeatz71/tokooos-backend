package com.tokooos.shared.infrastructure.audit;

import java.time.Clock;
import java.time.Instant;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * The single moment every row written by one transaction is stamped with.
 *
 * <p>
 * The clock is read once and held until the transaction ends, so two rows
 * saved together cannot disagree about when it happened. Reading the clock
 * per row would separate them by whatever the flush took, which is enough to
 * make an incident timeline read in the wrong order.
 */
final class AuditInstant {

    /**
     * Identifies the held moment among the transaction's other resources.
     */
    private static final String KEY = AuditInstant.class.getName();

    /**
     * Holds no state of its own.
     */
    private AuditInstant() {
    }

    /**
     * Returns the moment this transaction stamps its rows with.
     *
     * <p>
     * Outside a transaction the clock is simply read, which covers a direct
     * save in a test and leaves nothing bound to the thread afterwards.
     *
     * @param clock the one source of time
     * @return the moment to write, the same one for every row in this transaction
     */
    static Instant forThisTransaction(Clock clock) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return clock.instant();
        }

        Instant held = (Instant) TransactionSynchronizationManager.getResource(KEY);
        if (held != null) {
            return held;
        }

        Instant now = clock.instant();
        TransactionSynchronizationManager.bindResource(KEY, now);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

            @Override
            public void afterCompletion(int status) {
                TransactionSynchronizationManager.unbindResourceIfPossible(KEY);
            }
        });

        return now;
    }
}
