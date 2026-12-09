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
}
