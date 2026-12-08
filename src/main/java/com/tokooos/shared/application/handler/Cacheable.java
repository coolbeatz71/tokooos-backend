package com.tokooos.shared.application.handler;

import java.time.Duration;

/**
 * Marks a query whose answer may be held for a while.
 *
 * <p>
 * Nothing is cached by default. A query opts in and states both halves of the
 * bargain: what makes an answer unique, and how long a stale one is tolerable.
 */
public interface Cacheable {

    /**
     * Builds the key that makes one answer different from another.
     *
     * @return a key covering every input the answer depends on
     */
    String cacheKey();

    /**
     * States how long a stale answer is acceptable.
     *
     * @return the lifetime of a cached answer
     */
    Duration cacheFor();
}
