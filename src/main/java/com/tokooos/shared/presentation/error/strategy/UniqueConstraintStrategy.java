package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.ConflictException;
import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import com.tokooos.shared.application.persistence.UniqueConstraintDetector;
import com.tokooos.shared.presentation.error.FailureStrategy;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Speaks for a value the database refused because it was already taken.
 *
 * <p>
 * The refusal is raised when the work is written, which is after the handler
 * has returned, so no handler can catch it and no handler should have to. It
 * arrives here wrapped several times over and is recognised rather than
 * matched on by message.
 *
 * <p>
 * It is reported as a conflict, because that is what it means to the caller.
 * Naming the type that was actually thrown would hand a client the name of
 * whichever library happened to raise it.
 */
@Component
public class UniqueConstraintStrategy implements FailureStrategy {

    /**
     * Recognises the refusal inside whatever wrapped it.
     */
    private final UniqueConstraintDetector detector;

    /**
     * What a person reads, in the language they asked for.
     */
    private final SharedFailureMessage wording;

    /**
     * Creates the strategy over the detector and the wording.
     *
     * @param detector what recognises a duplicate
     * @param wording what a person reads
     */
    public UniqueConstraintStrategy(UniqueConstraintDetector detector, SharedFailureMessage wording) {
        this.detector = detector;
        this.wording = wording;
    }

    /**
     * Returns the failure this strategy speaks for.
     *
     * @return the conflict a duplicate amounts to
     */
    @Override
    public Class<? extends Throwable> failure() {
        return ConflictException.class;
    }

    /**
     * Returns how the framework reports this kind of failure.
     *
     * @return BAD_REQUEST
     */
    @Override
    public ErrorType classification() {
        return ErrorType.BAD_REQUEST;
    }

    /**
     * Reports whether this strategy speaks for a failure.
     *
     * <p>
     * Recognised by what the database said rather than by the type thrown,
     * which is why this is not left to the type alone.
     *
     * @param thrown the failure that reached the edge
     * @return true when the database refused a duplicate
     */
    @Override
    public boolean handles(Throwable thrown) {
        return detector.isUniqueViolation(thrown);
    }

    /**
     * Returns what a person reads, which is never what the driver said.
     *
     * <p>
     * The failure here is raised by the persistence layer and its message is
     * the statement that failed, naming the table, its columns, the
     * constraint and the value that collided. All of that describes the
     * schema to whoever provoked it.
     *
     * @param thrown the failure that reached the edge
     * @return a fixed sentence
     */
    @Override
    public String message(Throwable thrown) {
        return wording.alreadyTaken();
    }
}
