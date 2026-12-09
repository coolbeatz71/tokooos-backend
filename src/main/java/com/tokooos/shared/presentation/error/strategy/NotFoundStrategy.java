package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.NotFoundException;
import com.tokooos.shared.presentation.error.ErrorCode;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Speaks for something the client addressed that does not exist.
 *
 * <p>
 * The kind of thing is named, never the lookup that found nothing. An
 * error that describes the search describes the schema.
 */
@Component
public class NotFoundStrategy implements FailureStrategy {

    /**
     * Reports whether this strategy speaks for a failure.
     *
     * @param failure the failure that reached the edge
     * @return true when it is a miss
     */
    @Override
    public boolean handles(Throwable failure) {
        return failure instanceof NotFoundException;
    }

    /**
     * Returns the code a client branches on.
     *
     * @return NOT_FOUND
     */
    @Override
    public ErrorCode code() {
        return ErrorCode.NOT_FOUND;
    }

    /**
     * Returns what this failure carries beyond the four every error has.
     *
     * @param failure the failure that reached the edge
     * @return the kind of thing, when the failure named one
     */
    @Override
    public Map<String, Object> details(Throwable failure) {
        String subject = ((NotFoundException) failure).subject();

        return subject == null ? Map.of() : Map.of("subject", subject);
    }
}
