package com.tokooos.shared.presentation.http;

import java.util.UUID;
import org.slf4j.MDC;

/**
 * The reference that ties a client's report to a line in the log.
 *
 * <p>
 * Support cannot ask a member for a stack trace, and a client must never be
 * shown one. This is the one thing both sides can hold: the client sees it on
 * the error, the log carries it on every line of the request, and neither
 * reveals anything about the server.
 */
public final class CorrelationId {

    /**
     * Where the identifier sits for the logging pattern to find it.
     */
    public static final String KEY = "correlationId";

    /**
     * The header the identifier is accepted on and returned on.
     */
    public static final String HEADER = "X-Correlation-Id";

    /**
     * The length of the canonical form, which the parser alone does not insist on.
     */
    private static final int CANONICAL_LENGTH = 36;

    /**
     * Holds no state of its own.
     */
    private CorrelationId() {
    }

    /**
     * Returns the identifier for the request being handled.
     *
     * @return the identifier, or null outside a request
     */
    public static String current() {
        return MDC.get(KEY);
    }

    /**
     * Builds an identifier for a request that arrived without one.
     *
     * @return a new identifier
     */
    public static String fresh() {
        return UUID.randomUUID().toString();
    }

    /**
     * Returns the reference a request will be known by.
     *
     * <p>
     * A caller's own reference is kept only when it is shaped like one this
     * server issues. The value is written to every log line of the request
     * and returned on the response, so an unchecked one lets a caller put
     * whatever they like into both, and lets them collide deliberately with
     * a reference they have seen.
     *
     * @param inbound what the caller sent, which may be null
     * @return the caller's reference when it is well formed, a fresh one otherwise
     */
    public static String accepted(String inbound) {
        if (inbound == null || inbound.length() != CANONICAL_LENGTH) {
            return fresh();
        }

        try {
            return UUID.fromString(inbound).toString();
        } catch (IllegalArgumentException malformed) {
            return fresh();
        }
    }
}
