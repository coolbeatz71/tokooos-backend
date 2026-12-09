package com.tokooos.shared.infrastructure.job;

import com.tokooos.shared.application.job.JobLock;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Holds a job's lock in the database, where every instance can see it.
 *
 * <p>
 * An in-process lock on a multi-instance deployment is not a lock; it is a
 * comment that looks like one. This one is released by the database when the
 * transaction ends, including when the instance holding it dies, so a crashed
 * job cannot block its own schedule forever.
 */
@Component
public class AdvisoryJobLock implements JobLock {

    /**
     * Asks for the lock without waiting for whoever may hold it.
     */
    private static final String TRY_LOCK = "SELECT pg_try_advisory_xact_lock(hashtext(:name))";

    /**
     * Runs the statements this lock is made of.
     */
    private final JdbcClient database;

    /**
     * Creates the lock over a database connection.
     *
     * @param database how the lock is taken
     */
    public AdvisoryJobLock(JdbcClient database) {
        this.database = database;
    }

    /**
     * Runs the work only if this instance holds the lock.
     *
     * <p>
     * A transaction of its own, because the lock lives exactly as long as one
     * and joining a caller's transaction would hold it for work that has
     * nothing to do with the job.
     *
     * @param name what the lock is held under
     * @param work what to do while holding it
     * @return true when this instance held the lock and ran the work
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean runExclusively(String name, Runnable work) {
        boolean held = database.sql(TRY_LOCK).param("name", name).query(Boolean.class).single();

        if (!held) {
            return false;
        }

        work.run();

        return true;
    }
}
