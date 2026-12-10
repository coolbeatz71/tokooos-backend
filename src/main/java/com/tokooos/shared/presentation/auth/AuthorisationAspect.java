package com.tokooos.shared.presentation.auth;

import com.tokooos.shared.application.actor.CurrentActor;
import com.tokooos.shared.application.failure.AuthenticationException;
import com.tokooos.shared.application.failure.AuthorizationException;
import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import java.lang.reflect.Method;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Refuses a caller before the work behind a field is started.
 *
 * <p>
 * Enforced here rather than inside a handler, so a handler is never written
 * with a check in it that another handler forgets. What is refused says as
 * little as it can: naming the role that was missing tells a caller what to
 * go looking for.
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuthorisationAspect {

    /**
     * Who is behind the request.
     */
    private final CurrentActor actor;

    /**
     * What a person reads, in the language they asked for.
     */
    private final SharedFailureMessage wording;

    /**
     * Creates the aspect over the actor it asks and the wording it refuses with.
     *
     * @param actor who is behind the request
     * @param wording what a person reads
     */
    public AuthorisationAspect(CurrentActor actor, SharedFailureMessage wording) {
        this.actor = actor;
        this.wording = wording;
    }

    /**
     * Refuses a caller who has not signed in.
     *
     * @param joinPoint the field being resolved
     * @return whatever the field returns
     * @throws Throwable whatever the field throws
     */
    @Around("execution(* *(..)) && @annotation(com.tokooos.shared.presentation.auth.RequiresAuthentication)")
    public Object requireAMember(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!actor.isAuthenticated()) {
            throw new AuthenticationException(wording.notSignedIn());
        }

        return joinPoint.proceed();
    }

    /**
     * Refuses a caller who does not hold the named role.
     *
     * <p>
     * A caller who has not signed in is refused as unauthenticated rather
     * than as forbidden, because the two mean different things to a client:
     * one is told to sign in, the other that signing in would not help.
     *
     * @param joinPoint the field being resolved
     * @return whatever the field returns
     * @throws Throwable whatever the field throws
     */
    @Around("execution(* *(..)) && @annotation(com.tokooos.shared.presentation.auth.RequiresRole)")
    public Object requireARole(ProceedingJoinPoint joinPoint) throws Throwable {
        return enforce(joinPoint, declaredOn(joinPoint));
    }

    /**
     * Refuses a caller who does not hold the role the field declares.
     *
     * <p>
     * Visible to the tests in this package so each outcome can be driven
     * directly, rather than through a join point stubbed to carry an
     * annotation that the stubbing itself would then be proving.
     *
     * @param joinPoint the field being resolved
     * @param required the role the field declares
     * @return whatever the field returns
     * @throws Throwable whatever the field throws
     */
    Object enforce(ProceedingJoinPoint joinPoint, RequiresRole required) throws Throwable {
        if (!actor.isAuthenticated()) {
            throw new AuthenticationException(wording.notSignedIn());
        }

        if (!actor.roles().contains(required.value())) {
            throw new AuthorizationException(wording.notAllowed());
        }

        return joinPoint.proceed();
    }

    /**
     * Reads the role a field declares.
     *
     * <p>
     * Read from the method rather than bound by the pointcut, because the
     * binding form needs the advice and the expression to agree about an
     * argument and fails at run time rather than at compile time when they
     * do not.
     *
     * @param joinPoint the field being resolved
     * @return the annotation the field carries
     */
    private static RequiresRole declaredOn(ProceedingJoinPoint joinPoint) {
        Method field = ((MethodSignature) joinPoint.getSignature()).getMethod();

        return AnnotatedElementUtils.findMergedAnnotation(field, RequiresRole.class);
    }
}
