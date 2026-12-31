package com.tokooos.shared.presentation.error;

import com.tokooos.shared.application.failure.InternalServerException;
import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import java.util.List;
import java.util.Map;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Decides what a client is told about a failure that reached the edge.
 *
 * <p>
 * Every strategy is asked in turn, and anything none of them claims is
 * reported as internal. That default is the important half: a failure nobody
 * classified is the one most likely to describe the inside of the server, so
 * it is the one that says least.
 */
@Component
public class FailureCatalogue {

    /**
     * Everything that knows what to say about one kind of failure.
     */
    private final List<FailureStrategy> strategies;

    /**
     * What a person reads, in the language they asked for.
     */
    private final SharedFailureMessage wording;

    /**
     * Creates the catalogue over every strategy the application registered.
     *
     * @param strategies one per kind of failure
     * @param wording what a person reads
     */
    public FailureCatalogue(List<FailureStrategy> strategies, SharedFailureMessage wording) {
        this.strategies = List.copyOf(strategies);
        this.wording = wording;
    }

    /**
     * Describes a failure in the terms a client is given.
     *
     * @param failure the failure that reached the edge
     * @return the code, the message and anything the client can act on
     */
    public ClientFailure describe(Throwable failure) {
        return strategies
                .stream()
                .filter(strategy -> strategy.handles(failure))
                .findFirst()
                .map(strategy -> known(strategy, failure))
                .orElseGet(this::unclassified);
    }

    /**
     * Describes a failure a strategy claimed.
     *
     * @param strategy the strategy that claimed it
     * @param failure the failure that reached the edge
     * @return what the client is told
     */
    private static ClientFailure known(FailureStrategy strategy, Throwable failure) {
        return new ClientFailure(
                strategy.code(),
                strategy.classification(),
                strategy.message(failure),
                strategy.details(failure));
    }

    /**
     * Describes a failure nobody claimed.
     *
     * <p>
     * The cause's own message is dropped rather than passed on. It was
     * written for whoever reads the log, and it tends to name a class, a
     * column or a constraint.
     *
     * @return what the client is told when nothing classified the failure
     */
    private ClientFailure unclassified() {
        return new ClientFailure(
                InternalServerException.class.getSimpleName(),
                ErrorType.INTERNAL_ERROR,
                wording.unexpected(),
                Map.of());
    }
}
