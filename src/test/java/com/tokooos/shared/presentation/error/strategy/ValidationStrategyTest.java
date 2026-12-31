package com.tokooos.shared.presentation.error.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.testsupport.Wording;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Covers what a client is told about input the validator refused.
 *
 * <p>
 * Driven through a real validator rather than a described one, because the
 * shape being reported on is the validator's own and a hand built violation
 * would be the test asserting what the test decided.
 */
class ValidationStrategyTest {

    /**
     * The strategy under test.
     */
    private final ValidationStrategy strategy = new ValidationStrategy(Wording.fromTheBundles());

    /**
     * Confirms every refused input is reported, each under its own name.
     *
     * <p>
     * One sentence at the top of a form leaves the person to work out which
     * box is wrong. A client marks its own inputs from these.
     */
    @Test
    void reportsEveryRefusedInputUnderItsOwnName() {
        assertThat(refusalsFor(new Command("", "far too long for this", new Nested("fine"))))
                .containsOnlyKeys("label", "note");
    }

    /**
     * Confirms an input inside another keeps the path that finds it.
     *
     * <p>
     * A client marks the box a refusal belongs to. Reporting only the last
     * segment collapses two different inputs onto one name as soon as a
     * command carries a nested object, and the form then marks the wrong box.
     */
    @Test
    void keepsThePathThatFindsAnInputInsideAnother() {
        assertThat(refusalsFor(new Command("fine", "fine", new Nested("")))).containsOnlyKeys("nested.inner");
    }

    /**
     * Confirms a refusal carries the validator's reason for each input.
     */
    @Test
    void carriesWhyEachInputWasRefused() {
        assertThat(refusalsFor(new Command("", "fine", new Nested("fine"))).get("label")).asString().isNotBlank();
    }

    /**
     * Confirms nothing is reported when the validator refused nothing.
     */
    @Test
    void reportsNoInputWhenNothingWasRefused() {
        assertThat(reported(new ConstraintViolationException(Set.of()))).isEmpty();
    }

    /**
     * Refuses a command through a real validator and reads back what a client is told.
     *
     * @param command what to validate
     * @return the refusals, keyed by the input each belongs to
     */
    private Map<String, String> refusalsFor(Command command) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            Set<ConstraintViolation<Command>> refused = validator.validate(command);

            return reported(new ConstraintViolationException(refused));
        }
    }

    /**
     * Reads the per input entries out of what the strategy reported.
     *
     * @param thrown the failure the validator's refusals amount to
     * @return the entries, keyed by input
     */
    @SuppressWarnings("unchecked")
    private Map<String, String> reported(ConstraintViolationException thrown) {
        return (Map<String, String>) strategy.details(thrown).get("fields");
    }

    /**
     * A command with inputs a validator can refuse, one of them nested.
     *
     * @param label an input that may not be blank
     * @param note an input with a length the validator holds it to
     * @param nested an input that is itself validated
     */
    private record Command(@NotBlank String label, @Size(max = 4) String note, @NotNull @Valid Nested nested) {
    }

    /**
     * An input inside another, so a path with more than one segment exists.
     *
     * @param inner an input that may not be blank
     */
    private record Nested(@NotBlank String inner) {
    }
}
