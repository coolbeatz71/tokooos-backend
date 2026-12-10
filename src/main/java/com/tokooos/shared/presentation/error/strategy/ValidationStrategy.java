package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.BadRequestException;
import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import com.tokooos.shared.presentation.error.FailureStrategy;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Speaks for input the validator refused before any work began.
 *
 * <p>
 * Reported as a bad request, because that is what it is to the caller. The
 * type actually thrown belongs to the validation library, and naming it
 * would tell a client which library this happens to use.
 *
 * <p>
 * Each refused field is carried separately so a form can mark its own
 * inputs, rather than showing one sentence at the top and leaving the person
 * to work out which box is wrong.
 */
@Component
public class ValidationStrategy implements FailureStrategy {

    /**
     * What a person reads, in the language they asked for.
     */
    private final SharedFailureMessage wording;

    /**
     * Creates the strategy over the wording it hands out.
     *
     * @param wording what a person reads
     */
    public ValidationStrategy(SharedFailureMessage wording) {
        this.wording = wording;
    }

    /**
     * Returns the failure this strategy speaks for.
     *
     * @return the bad request a refused input amounts to
     */
    @Override
    public Class<? extends Throwable> failure() {
        return BadRequestException.class;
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
     * @param thrown the failure that reached the edge
     * @return true when the validator refused the input
     */
    @Override
    public boolean handles(Throwable thrown) {
        return thrown instanceof ConstraintViolationException;
    }

    /**
     * Returns what a person reads.
     *
     * <p>
     * A sentence of its own rather than the library's summary, which strings
     * every refusal together and names the method and parameter it checked.
     *
     * @param thrown the failure that reached the edge
     * @return a fixed sentence
     */
    @Override
    public String message(Throwable thrown) {
        return wording.refusedInput();
    }

    /**
     * Returns which inputs were refused, and why each one was.
     *
     * @param thrown the failure that reached the edge
     * @return the refusals, keyed by the input they belong to
     */
    @Override
    public Map<String, Object> details(Throwable thrown) {
        Map<String, String> byField = ((ConstraintViolationException) thrown)
                .getConstraintViolations()
                .stream()
                .collect(Collectors
                        .toMap(ValidationStrategy::fieldOf, ConstraintViolation::getMessage, (first, second) -> first));

        return Map.of("fields", byField);
    }

    /**
     * Names the input a refusal belongs to.
     *
     * <p>
     * The last segment of the path only. The rest names the method and the
     * parameter the validator walked through to reach it, which is a shape
     * the client did not send and cannot act on.
     *
     * @param violation one refusal
     * @return the input's name
     */
    private static String fieldOf(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        int lastSegment = path.lastIndexOf('.');

        return lastSegment < 0 ? path : path.substring(lastSegment + 1);
    }
}
