package com.tokooos.shared.infrastructure.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.json.JsonMapper;

/**
 * Covers the two refusals the cache makes, which a database cannot show.
 *
 * <p>
 * Both are about what is deliberately not written. Proving something was not
 * stored needs the shared level stubbed, so the moment of the write can be
 * observed rather than inferred from what a later read happens to return.
 */
class TwoLevelCacheTest {

    /**
     * How long a value would be reused, were one ever kept here.
     */
    private static final Duration LIFETIME = Duration.ofMinutes(10);

    /**
     * The key both tests file against.
     */
    private static final String KEY = "role:1:permissions";

    /**
     * The near level, real so the test can read what it holds.
     */
    private final Cache<String, Object> near = Caffeine.newBuilder().build();

    /**
     * The shared level, stubbed so a write can be observed.
     */
    private final RedisTemplate<String, Object> shared = mock(RedisTemplate.class);

    /**
     * What the shared level reads and writes through.
     */
    private final ValueOperations<String, Object> values = mock(ValueOperations.class);

    /**
     * The cache under test.
     */
    private final TwoLevelCache cache = new TwoLevelCache(
            near,
            shared,
            mock(StringRedisTemplate.class),
            JsonMapper.builder().build());

    /**
     * Confirms an answer of nothing is never kept.
     *
     * <p>
     * A cached absence looks exactly like a cached value and expires on a
     * schedule nobody chose, so the next caller is told nothing exists long
     * after something does.
     */
    @Test
    void keepsNothingWhenThereIsNothingToKeep() {
        when(shared.opsForValue()).thenReturn(values);
        when(values.get(KEY)).thenReturn(null);

        Object answer = cache.get(KEY, String.class, LIFETIME, () -> null);

        assertThat(answer).isNull();
        assertThat(near.getIfPresent(KEY)).isNull();
        verify(values, never())
                .set(org.mockito.ArgumentMatchers.eq(KEY),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(Duration.class));
    }

    /**
     * Confirms a value withdrawn mid read is not kept near afterwards.
     *
     * <p>
     * The eviction is made to happen inside the shared read, which is the
     * window this guard exists for. Keeping the value would put a withdrawn
     * answer back on this instance until it expired on its own.
     */
    @Test
    void keepsNothingWithdrawnWhileItWasBeingRead() {
        when(shared.opsForValue()).thenReturn(values);
        when(values.get(KEY)).thenAnswer(reading -> {
            cache.dropLocally(KEY);

            return "withdrawn";
        });

        Object answer = cache.get(KEY, String.class, LIFETIME, () -> "worked out");

        assertThat(answer).isEqualTo("withdrawn");
        assertThat(near.getIfPresent(KEY)).isNull();
    }
}
