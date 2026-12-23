package com.tokooos.shared.infrastructure.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.tokooos.shared.application.cache.CacheStore;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * An in-process level in front of a shared one, kept honest by a signal.
 *
 * <p>
 * The near level is fast and is wrong the moment another instance changes
 * something. The signal is what repairs that: an eviction anywhere publishes
 * the key, and every instance drops its own copy on hearing it.
 */
public class TwoLevelCache implements CacheStore {

    /**
     * The channel every instance announces an eviction on.
     */
    public static final String CHANNEL = "tokooos:cache-eviction";

    /**
     * The near level, private to this instance.
     */
    private final Cache<String, Object> local;

    /**
     * The shared level, which every instance reads.
     */
    private final RedisTemplate<String, Object> shared;

    /**
     * Carries the eviction signal, which is a key and nothing more.
     */
    private final StringRedisTemplate signals;

    /**
     * Reads a shared value back into the type the caller asked for.
     */
    private final ObjectMapper json;

    /**
     * Counts evictions, so a read in flight can tell whether one passed it.
     *
     * <p>
     * Bumped by any eviction rather than kept per key. That refuses a few
     * writes that were in fact still valid, which costs a reload; keeping a
     * counter per key would cost a map that has to be cleaned up, and the
     * near level is small and hot by design.
     */
    private final AtomicLong evictions = new AtomicLong();

    /**
     * Creates a cache over the two levels and the channel joining them.
     *
     * @param local the near level, private to this instance
     * @param shared the shared level
     * @param signals how an eviction is announced to the other instances
     * @param json how a shared value is read back into its own type
     */
    public TwoLevelCache(Cache<String, Object> local, RedisTemplate<String, Object> shared, StringRedisTemplate signals,
            ObjectMapper json) {
        this.local = local;
        this.shared = shared;
        this.signals = signals;
        this.json = json;
    }

    /**
     * Returns the cached value, working it out and keeping it when absent.
     *
     * @param key what the value is filed under
     * @param type the value's type
     *        <p>
     *        A value read from the shared level arrives as whatever JSON describes,
     *        which is a list for anything that was a set and a map for anything that
     *        was an object. It is read back into the type the caller named, so the
     *        instance that did the load and the instance that did not hand back the
     *        same thing.
     *
     * @param lifetime how long the value may be reused
     * @param loader how to work the value out when it is not held
     * @param <T> the value's type
     * @return the value, cached or freshly worked out
     */
    @Override
    public <T> T get(String key, Class<T> type, Duration lifetime, Supplier<T> loader) {
        Object near = local.getIfPresent(key);
        if (near != null) {
            return type.cast(near);
        }

        long before = evictions.get();

        Object far = shared.opsForValue().get(key);
        if (far != null) {
            T restored = json.convertValue(far, type);
            keepNear(key, restored, before);

            return restored;
        }

        return load(key, type, lifetime, loader, before);
    }

    /**
     * Drops a value everywhere it is held, and says so.
     *
     * @param key what the value is filed under
     */
    @Override
    public void evict(String key) {
        dropLocally(key);
        shared.delete(key);
        signals.convertAndSend(CHANNEL, key);
    }

    /**
     * Drops a value from the near level alone.
     *
     * <p>
     * Counting the eviction matters as much as dropping the value: a read
     * already in flight has to learn that what it fetched is no longer true,
     * or it writes it back the moment this returns.
     *
     * <p>
     * This is what the signal calls, and it deliberately announces nothing:
     * announcing here would rebroadcast every eviction from every instance
     * that heard it, and the message would never stop.
     *
     * @param key what the value is filed under
     */
    void dropLocally(String key) {
        evictions.incrementAndGet();
        local.invalidate(key);
    }

    /**
     * Works a value out and keeps it at both levels.
     *
     * <p>
     * A loader answering null is passed straight back and nothing is kept,
     * because a cached absence looks the same as a cached value and expires
     * on a schedule nobody chose.
     *
     * @param key what the value is filed under
     * @param type the value's type
     * @param lifetime how long the value may be reused
     * @param loader how to work the value out
     * @param before the eviction count read before the value was fetched
     * @param <T> the value's type
     * @return the freshly worked out value
     */
    private <T> T load(String key, Class<T> type, Duration lifetime, Supplier<T> loader, long before) {
        T loaded = loader.get();

        if (loaded == null) {
            return null;
        }

        if (overtaken(before)) {
            return type.cast(loaded);
        }

        shared.opsForValue().set(key, loaded, lifetime);
        local.put(key, loaded);

        return type.cast(loaded);
    }

    /**
     * Keeps a value near, unless an eviction passed while it was being read.
     *
     * @param key what the value is filed under
     * @param value the value to keep
     * @param before the eviction count read before the value was fetched
     */
    private void keepNear(String key, Object value, long before) {
        if (overtaken(before)) {
            return;
        }

        local.put(key, value);
    }

    /**
     * Reports whether an eviction happened while a value was being fetched.
     *
     * <p>
     * A value fetched before an eviction is still handed to the caller that
     * asked for it, because it was true when it was read. It is not written
     * anywhere, because writing it would put it back after it was withdrawn
     * and leave it there until something else evicts it.
     *
     * @param before the eviction count read before the value was fetched
     * @return true when an eviction has happened since
     */
    private boolean overtaken(long before) {
        return evictions.get() != before;
    }
}
