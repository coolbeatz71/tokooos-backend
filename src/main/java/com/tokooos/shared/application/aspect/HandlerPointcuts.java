package com.tokooos.shared.application.aspect;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;

/**
 * Names the places every aspect attaches to.
 *
 * <p>
 * Declared once rather than repeated in each aspect, so a change to what counts
 * as a handler happens in one file. Selecting by contract is deliberate: an
 * expression matching class names would miss a slice that was named differently
 * and silently leave it unvalidated.
 */
@Aspect
public class HandlerPointcuts {

    /**
     * Matches any write, whatever the implementing class is called.
     */
    @Pointcut("execution(* com.tokooos.shared.application.handler.CommandHandler+.handle(..))")
    public void anyCommand() {
    }

    /**
     * Matches any read, whatever the implementing class is called.
     */
    @Pointcut("execution(* com.tokooos.shared.application.handler.QueryHandler+.handle(..))")
    public void anyQuery() {
    }

    /**
     * Matches every slice, which is what the cross-cutting aspects wrap.
     */
    @Pointcut("anyCommand() || anyQuery()")
    public void anyHandler() {
    }
}
