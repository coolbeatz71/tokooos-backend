package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.persistence.UniqueConstraintDetector;
import com.tokooos.shared.presentation.error.ErrorCode;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Speaks for a value the database refused because it was already taken.
 *
 * <p>
 * The refusal is raised when the work is written, which is after the handler
 * has returned, so no handler can catch it and no handler should have to. It
 * arrives here wrapped several times over and is recognised rather than
 * matched on by message.
 */
@Component
public class UniqueConstraintStrategy implements FailureStrategy {

    /**
     * What a client is told when the driver did not name the constraint.
     */
    private static final String UNNAMED = "unknown";

    /**
     * Recognises the refusal inside whatever wrapped it.
     */
    private final UniqueConstraintDetector detector;

    /**
     * Creates the strategy over the detector.
     *
     * @param detector what recognises a duplicate
     */
    public UniqueConstraintStrategy(UniqueConstraintDetector detector) {
        this.detector = detector;
    }

    /**
     * Reports whether this strategy speaks for a failure.
     *
     * @param failure the failure that reached the edge
     * @return true when the database refused a duplicate
     */
    @Override
    public boolean handles(Throwable failure) {
        return detector.isUniqueViolation(failure);
    }

    /**
     * Returns the code a client branches on.
     *
     * @return CONFLICT
     */
    @Override
    public ErrorCode code() {
        return ErrorCode.CONFLICT;
    }

    /**
     * Returns the constraint that refused.
     *
     * @param failure the failure that reached the edge
     * @return the constraint name
     */
    @Override
    public Map<String, Object> details(Throwable failure) {
        return Map.of("constraint", detector.constraintName(failure).orElse(UNNAMED));
    }
}
