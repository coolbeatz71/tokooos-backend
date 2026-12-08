package com.tokooos.shared.application.aspect;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Validates the input before any handler sees it.
 *
 * <p>
 * Runs first of the aspects, so a malformed request never reaches business
 * code, is never logged, and never counts against a rate limit.
 */
@Aspect
@Component
@Order(ValidationAspect.ORDER)
@RequiredArgsConstructor
public class ValidationAspect {

    /**
     * Lowest of the aspects, so validation happens before anything else.
     */
    public static final int ORDER = 10;

    /**
     * Checks the command or query against the constraints it declares.
     */
    private final Validator validator;

    /**
     * Validates the single argument a handler takes, then lets it run.
     *
     * @param joinPoint the handler call being intercepted
     * @return whatever the handler returned
     * @throws Throwable whatever the handler threw
     */
    @Around("execution(* com.tokooos.shared.application.handler.CommandHandler+.handle(..)) || execution(* com.tokooos.shared.application.handler.QueryHandler+.handle(..))")
    public Object validateBeforeHandling(ProceedingJoinPoint joinPoint) throws Throwable {
        Object[] arguments = joinPoint.getArgs();
        if (arguments.length == 1 && arguments[0] != null) {
            Set<ConstraintViolation<Object>> violations = validator.validate(arguments[0]);
            if (!violations.isEmpty()) {
                throw new ConstraintViolationException(violations);
            }
        }
        return joinPoint.proceed();
    }
}
