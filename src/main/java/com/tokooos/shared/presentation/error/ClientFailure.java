package com.tokooos.shared.presentation.error;

import java.util.Map;
import org.springframework.graphql.execution.ErrorType;

/**
 * What a client is told about one failure.
 *
 * @param code the failure's own name, which the client branches on
 * @param classification how the framework reports it
 * @param message what a person reads, never what a log would have said
 * @param details anything the client can act on, which is usually nothing
 */
public record ClientFailure(String code, ErrorType classification, String message, Map<String, Object> details) {

    /**
     * Holds the details against change after the failure is described.
     *
     * @param code the failure's own name
     * @param classification how the framework reports it
     * @param message what a person reads
     * @param details anything the client can act on
     */
    public ClientFailure {
        details = Map.copyOf(details);
    }
}
