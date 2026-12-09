package com.tokooos.shared.infrastructure.job;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.shared.application.job.JobLock;
import com.tokooos.testsupport.BaseIntegrationTest;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Runs two attempts at once, which is the only way this can be proved.
 *
 * <p>
 * A lock tested one call at a time always looks like it works. The second
 * thread below stands in for the other instance running the same schedule at
 * the same moment, which is the situation the lock exists for.
 */
class AdvisoryJobLockIT extends BaseIntegrationTest {

    /**
     * How long a thread waits before the test gives up on it.
     */
    private static final int PATIENCE_SECONDS = 10;

    /**
     * The lock under test.
     */
    @Autowired
    private JobLock lock;

    /**
     * Confirms the second instance stands down rather than running as well.
     */
    @Test
    void letsOnlyOneInstanceRunTheSameJob() throws Exception {
        String job = name();
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean ranTwice = new AtomicBoolean();

        ExecutorService other = Executors.newSingleThreadExecutor();

        try {
            Future<Boolean> first = other.submit(() -> lock.runExclusively(job, () -> {
                holding.countDown();
                awaitQuietly(release);
            }));

            assertThat(holding.await(PATIENCE_SECONDS, TimeUnit.SECONDS)).isTrue();

            boolean second = lock.runExclusively(job, () -> ranTwice.set(true));
            release.countDown();

            assertThat(second).isFalse();
            assertThat(ranTwice).isFalse();
            assertThat(first.get(PATIENCE_SECONDS, TimeUnit.SECONDS)).isTrue();
        } finally {
            release.countDown();
            other.shutdownNow();
        }
    }

    /**
     * Confirms one job holding its lock does not hold up a different one.
     */
    @Test
    void leavesADifferentJobAlone() {
        AtomicBoolean ran = new AtomicBoolean();

        assertThat(lock.runExclusively(name(), () -> {
        })).isTrue();
        assertThat(lock.runExclusively(name(), () -> ran.set(true))).isTrue();
        assertThat(ran).isTrue();
    }

    /**
     * Waits without making the caller handle being interrupted.
     *
     * @param latch what is being waited on
     */
    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(PATIENCE_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Builds a job name no other test holds.
     *
     * @return a name unique to this test
     */
    private static String name() {
        return "job:" + UUID.randomUUID();
    }
}
