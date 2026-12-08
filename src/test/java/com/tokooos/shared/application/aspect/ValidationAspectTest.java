package com.tokooos.shared.application.aspect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;

/**
 * Covers the gate that stands between a malformed command and business code.
 *
 * <p>
 * The case that matters is the refusal: a handler must never run on input that
 * broke a constraint, because everything after it assumes the input is sound.
 */
class ValidationAspectTest {

    /**
     * The real validator, so the test proves the wiring and not a stub.
     */
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    /**
     * The aspect under test.
     */
    private final ValidationAspect aspect = new ValidationAspect(validator);

    /**
     * Confirms a sound command reaches the handler and its result comes back.
     *
     * @throws Throwable when the join point does
     */
    @Test
    void letsASoundCommandThrough() throws Throwable {
        ProceedingJoinPoint joinPoint = joinPointFor(new Register("ada@example.test"));
        when(joinPoint.proceed()).thenReturn("handled");

        assertThat(aspect.validateBeforeHandling(joinPoint)).isEqualTo("handled");
    }

    /**
     * Confirms a broken command never reaches the handler at all.
     *
     * @throws Throwable when the join point does
     */
    @Test
    void stopsABrokenCommandBeforeTheHandlerRuns() throws Throwable {
        ProceedingJoinPoint joinPoint = joinPointFor(new Register("  "));

        assertThatThrownBy(() -> aspect.validateBeforeHandling(joinPoint)).isInstanceOf(
                ConstraintViolationException.class);

        verify(joinPoint, never()).proceed();
    }

    /**
     * Confirms a handler taking no input is left alone.
     *
     * @throws Throwable when the join point does
     */
    @Test
    void leavesAHandlerWithNoInputAlone() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.getArgs()).thenReturn(new Object[0]);
        when(joinPoint.proceed()).thenReturn("handled");

        assertThat(aspect.validateBeforeHandling(joinPoint)).isEqualTo("handled");
    }

    /**
     * Confirms a null argument is passed on rather than treated as a violation.
     *
     * @throws Throwable when the join point does
     */
    @Test
    void passesANullArgumentOnRatherThanRefusingIt() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.getArgs()).thenReturn(new Object[]{null});
        when(joinPoint.proceed()).thenReturn("handled");

        assertThat(aspect.validateBeforeHandling(joinPoint)).isEqualTo("handled");
    }

    /**
     * Builds a join point carrying one argument.
     *
     * @param argument what the intercepted handler was called with
     * @return a join point the aspect can inspect
     */
    private ProceedingJoinPoint joinPointFor(Object argument) {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.getArgs()).thenReturn(new Object[]{argument});
        return joinPoint;
    }

    /**
     * A command with one constraint, standing in for any other.
     *
     * @param email must be present, which is what the test breaks
     */
    private record Register(@NotBlank String email) {
    }
}
