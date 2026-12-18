package com.tokooos.shared.application.handler;

/**
 * Marks a command or query that is limited by how often it may be attempted.
 *
 * <p>
 * The bucket names a limit and a window declared in configuration, so changing
 * a limit is a setting rather than a code review. The edge keys the bucket by
 * account where there is one and by address where there is not.
 */
public interface RateLimited {

    /**
     * Names the bucket this attempt counts against.
     *
     * @return the bucket name, as configuration declares it
     */
    String rateLimitBucket();
}
