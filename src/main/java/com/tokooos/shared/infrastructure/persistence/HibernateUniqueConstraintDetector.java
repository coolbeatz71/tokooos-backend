package com.tokooos.shared.infrastructure.persistence;

import com.tokooos.shared.application.persistence.UniqueConstraintDetector;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Component;

/**
 * Reads a unique violation out of whatever the provider wrapped it in.
 *
 * <p>
 * The cause chain is walked rather than the outermost failure inspected,
 * because a duplicate surfaces wrapped several times over by the time anything
 * above the persistence tier sees it. The state code is matched rather than
 * the message, so the server's language and wording are never load bearing.
 */
@Component
public class HibernateUniqueConstraintDetector implements UniqueConstraintDetector {

    /**
     * The SQL state for a duplicate key, which the standard fixes rather than the driver.
     */
    private static final String UNIQUE_VIOLATION = "23505";

    /**
     * Reports whether a failure came from a value already being taken.
     *
     * @param failure the failure the provider raised
     * @return true when the database refused a duplicate
     */
    @Override
    public boolean isUniqueViolation(Throwable failure) {
        Throwable current = failure;

        while (current != null) {
            if (current instanceof ConstraintViolationException violation
                    && UNIQUE_VIOLATION.equals(violation.getSQLState())) {
                return true;
            }

            current = current.getCause() == current ? null : current.getCause();
        }

        return false;
    }
}
