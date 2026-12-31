package com.tokooos.shared.infrastructure.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.tokooos.testsupport.IntegrationTestBase;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import tools.jackson.databind.ObjectMapper;

/**
 * Runs two instances against one shared level, which is the only honest shape.
 *
 * <p>
 * A single cache cannot show the failure this design exists to prevent. The
 * second instance below stands in for another running copy of the
 * application: it holds its own near level, hears the same channel, and is
 * the one that would serve a revoked answer if the signal were missing.
 */
class TwoLevelCacheIT extends IntegrationTestBase {

    /**
     * How long the value may be reused, far longer than any test takes.
     */
    private static final Duration LIFETIME = Duration.ofMinutes(10);

    /**
     * How long a thread waits before the test gives up on it.
     */
    private static final int PATIENCE_SECONDS = 10;

    /**
     * The instance the application itself uses.
     */
    @Autowired
    private TwoLevelCache here;

    /**
     * The shared level both instances read and write.
     */
    @Autowired
    private RedisTemplate<String, Object> shared;

    /**
     * How the eviction signal travels.
     */
    @Autowired
    private StringRedisTemplate signals;

    /**
     * How the second instance reaches the channel.
     */
    @Autowired
    private RedisConnectionFactory connections;

    /**
     * Reads a shared value back into the type a caller asked for.
     */
    @Autowired
    private ObjectMapper json;

    /**
     * Another running copy of the application, with its own near level.
     */
    private TwoLevelCache elsewhere;

    /**
     * Holds the second instance's subscription open.
     */
    private RedisMessageListenerContainer elsewhereSignals;

    /**
     * Starts the second instance and subscribes it to the channel.
     */
    @BeforeEach
    void startTheOtherInstance() {
        elsewhere = new TwoLevelCache(Caffeine.newBuilder().build(), shared, signals, json);

        elsewhereSignals = new RedisMessageListenerContainer();
        elsewhereSignals.setConnectionFactory(connections);
        elsewhereSignals
                .addMessageListener(
                        (message, pattern) -> elsewhere
                                .dropLocally(new String(message.getBody(), StandardCharsets.UTF_8)),
                        ChannelTopic.of(TwoLevelCache.CHANNEL));
        elsewhereSignals.afterPropertiesSet();
        elsewhereSignals.start();
    }

    /**
     * Stops the second instance, so one test's subscription is not another's.
     *
     * @throws Exception when the container refuses to shut down
     */
    @AfterEach
    void stopTheOtherInstance() throws Exception {
        elsewhereSignals.stop();
        elsewhereSignals.destroy();
    }

    /**
     * Confirms the answer is worked out once and reused after that.
     */
    @Test
    void worksTheAnswerOutOnlyOnce() {
        String key = key();
        AtomicInteger worked = new AtomicInteger();

        here.get(key, String.class, LIFETIME, () -> counted(worked));
        here.get(key, String.class, LIFETIME, () -> counted(worked));

        assertThat(worked).hasValue(1);
    }

    /**
     * Confirms an instance that has never seen a value reads it from the share.
     *
     * <p>
     * A set rather than a string, because that is what identity caches and
     * because it is the case that breaks: JSON has no sets, so a value put in
     * as one comes back as a list unless something reads it into the type the
     * caller named. A string would survive either way and prove nothing.
     *
     * <p>
     * The loader refuses to answer, so anything returned came from the shared
     * level rather than from work this instance did.
     */
    @Test
    void answersAColdInstanceFromTheSharedLevel() {
        String key = key();
        here.get(key, Set.class, LIFETIME, () -> Set.of("first.capability", "second.capability"));

        Set<?> restored = elsewhere.get(key, Set.class, LIFETIME, TwoLevelCacheIT::refuseSet);

        assertThat(restored).isEqualTo(Set.of("first.capability", "second.capability"));
    }

    /**
     * Confirms an answer of nothing is handed back and kept nowhere.
     *
     * <p>
     * Driven through the real shared level, so the absence is proved against
     * a cache that would have stored it rather than one told not to.
     */
    @Test
    void handsBackNothingWithoutKeepingIt() {
        String key = key();

        assertThat(here.get(key, Set.class, LIFETIME, () -> null)).isNull();
        assertThat(shared.opsForValue().get(key)).isNull();
    }

    /**
     * Confirms an eviction here drops the near copy over there as well.
     *
     * <p>
     * This is the failure the design exists to prevent. Without the signal the
     * other instance keeps serving the old answer until its near level expires
     * on its own, and a revoked permission stays in force on every instance
     * that happens not to be the one that revoked it.
     */
    @Test
    void dropsTheNearCopyOnEveryInstance() {
        String key = key();
        AtomicInteger workedElsewhere = new AtomicInteger();

        here.get(key, String.class, LIFETIME, () -> "held");
        elsewhere.get(key, String.class, LIFETIME, () -> counted(workedElsewhere));
        assertThat(workedElsewhere).hasValue(0);

        here.evict(key);

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            elsewhere.get(key, String.class, LIFETIME, () -> counted(workedElsewhere));
            assertThat(workedElsewhere).hasValueGreaterThan(0);
        });
    }

    /**
     * Confirms a value evicted mid-read is not written back afterwards.
     *
     * <p>
     * The reader is held inside its loader while the eviction passes, which
     * is the window that exists in production whenever a load is slower than
     * the gap between two requests. Without the guard the reader writes what
     * it fetched to both levels the moment it finishes, putting a withdrawn
     * answer back and leaving it there for every instance to read.
     *
     * @throws Exception when a thread is interrupted while waiting
     */
    @Test
    void refusesToPutBackAValueEvictedWhileItWasBeingRead() throws Exception {
        String key = key();
        CountDownLatch loading = new CountDownLatch(1);
        CountDownLatch evicted = new CountDownLatch(1);
        ExecutorService reader = Executors.newSingleThreadExecutor();

        try {
            Future<?> slow = reader.submit(() -> here.get(key, Set.class, LIFETIME, () -> {
                loading.countDown();
                awaitQuietly(evicted);

                return Set.of("withdrawn");
            }));

            assertThat(loading.await(PATIENCE_SECONDS, TimeUnit.SECONDS)).isTrue();
            here.evict(key);
            evicted.countDown();

            assertThat(slow.get(PATIENCE_SECONDS, TimeUnit.SECONDS)).isEqualTo(Set.of("withdrawn"));
            assertThat(shared.opsForValue().get(key)).isNull();

            AtomicInteger workedAgain = new AtomicInteger();
            here.get(key, Set.class, LIFETIME, () -> {
                workedAgain.incrementAndGet();

                return Set.of("current");
            });

            assertThat(workedAgain).hasValue(1);
        } finally {
            evicted.countDown();
            reader.shutdownNow();
        }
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
     * Counts that the answer had to be worked out.
     *
     * @param worked how many times it has been worked out
     * @return the answer
     */
    private static String counted(AtomicInteger worked) {
        worked.incrementAndGet();

        return "held";
    }

    /**
     * Refuses to work the answer out, so only a cached one can be returned.
     *
     * @return never returns
     */
    private static Set<String> refuseSet() {
        throw new AssertionError("The value should have come from the shared level.");
    }

    /**
     * Builds a key no other test holds.
     *
     * @return a key unique to this test
     */
    private static String key() {
        return "test:" + UUID.randomUUID();
    }
}
