package com.tokooos.shared.presentation.error;

import java.util.Map;

/**
 * What a client is told about one failure.
 *
 * @param code what the client branches on
 * @param message what a person reads, never what a log would have said
 * @param details anything the client can act on, which is usually nothing
 */
public record ClientFailure(ErrorCode code, String message, Map<String, Object> details) {

    /**
     * Holds the details against change after the failure is described.
     *
     * @param code what the client branches on
     * @param message what a person reads
     * @param details anything the client can act on
     */
    public ClientFailure {
        details = Map.copyOf(details);
    }
}
