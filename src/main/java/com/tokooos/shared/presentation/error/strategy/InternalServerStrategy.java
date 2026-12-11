package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.InternalServerException;
import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import com.tokooos.shared.presentation.error.FailureStrategy;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Speaks for something that broke and that the caller cannot act on.
 *
 * <p>
 * Deliberately indistinguishable from a failure nobody classified. Both say
 * the same sentence under the same name, so the set of things that can go
 * wrong inside the server is not readable from outside by provoking them one
 * at a time.
 */
@Component
public class InternalServerStrategy implements FailureStrategy {

    /**
     * What a person reads, in the language they asked for.
     */
    private final SharedFailureMessage wording;

    /**
     * Creates the strategy over the wording it hands out.
     *
     * @param wording what a person reads
     */
    public InternalServerStrategy(SharedFailureMessage wording) {
        this.wording = wording;
    }

    /**
     * Returns the failure this strategy speaks for.
     *
     * @return the break the caller cannot act on
     */
    @Override
    public Class<? extends Throwable> failure() {
        return InternalServerException.class;
    }

    /**
     * Returns how the framework reports this kind of failure.
     *
     * @return INTERNAL_ERROR
     */
    @Override
    public ErrorType classification() {
        return ErrorType.INTERNAL_ERROR;
    }

    /**
     * Returns what a person reads, which is never what broke.
     *
     * <p>
     * The failure's own message was written for whoever reads the log, and it
     * tends to name a provider, a response or a piece of the schema.
     *
     * @param thrown the failure that reached the edge
     * @return a sentence pointing at the reference and nothing else
     */
    @Override
    public String message(Throwable thrown) {
        return wording.unexpected();
    }
}
