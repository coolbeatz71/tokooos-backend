package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.NotFoundException;
import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import com.tokooos.shared.presentation.error.FailureStrategy;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Speaks for something the client addressed that does not exist.
 *
 * <p>
 * The kind of thing is named, never the lookup that found nothing. An
 * error that describes the search describes the schema, and an error
 * repeating the value that was searched on answers whether that value
 * exists, which is the question a stranger is asking.
 */
@Component
public class NotFoundStrategy implements FailureStrategy {

    /**
     * What a person reads, in the language they asked for.
     */
    private final SharedFailureMessage wording;

    /**
     * Creates the strategy over the wording it hands out.
     *
     * @param wording what a person reads
     */
    public NotFoundStrategy(SharedFailureMessage wording) {
        this.wording = wording;
    }

    /**
     * Returns the failure this strategy speaks for.
     *
     * @return the miss
     */
    @Override
    public Class<? extends Throwable> failure() {
        return NotFoundException.class;
    }

    /**
     * Returns how the framework reports this kind of failure.
     *
     * @return NOT_FOUND
     */
    @Override
    public ErrorType classification() {
        return ErrorType.NOT_FOUND;
    }

    /**
     * Returns what a person reads, naming the kind of thing and no more.
     *
     * <p>
     * The failure's own message repeats what was searched on and the value
     * that matched nothing. Handing that back answers whether a value is
     * registered, so it stays on the failure for the log and goes no
     * further. A message written at the call site is passed through, since
     * nothing structured it.
     *
     * @param thrown the failure that reached the edge
     * @return a sentence naming the kind of thing that was missing
     */
    @Override
    public String message(Throwable thrown) {
        String subject = ((NotFoundException) thrown).subject();

        if (subject == null) {
            return thrown.getMessage();
        }

        return wording.notFound(subject);
    }

}
