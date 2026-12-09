package com.tokooos.shared.application.cache;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Somewhere to keep an answer that is read often and changes rarely.
 *
 * <p>
 * One port over two levels, because a caller has no useful opinion about
 * which level answered. What a caller must care about is eviction: a value
 * that outlives the fact behind it is worse than one that was never cached.
 */
public interface CacheStore {

    /**
     * Returns the cached value, working it out and keeping it when absent.
     *
     * @param key what the value is filed under
     * @param type the value's type, so the caller is handed it back as itself
     * @param lifetime how long the value may be reused
     * @param loader how to work the value out when it is not held
     * @param <T> the value's type
     * @return the value, cached or freshly worked out
     */
    <T> T get(String key, Class<T> type, Duration lifetime, Supplier<T> loader);

    /**
     * Drops a value everywhere it is held.
     *
     * <p>
     * Everywhere means every instance, not only this one. A revocation that
     * takes effect on one instance and not the others is the failure this
     * whole design exists to prevent, and it looks exactly like success.
     *
     * @param key what the value is filed under
     */
    void evict(String key);
}
