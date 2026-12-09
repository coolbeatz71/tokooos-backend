package com.tokooos.shared.presentation.http;

import java.util.Map;
import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * Carries what a request knows onto the thread that does its work.
 *
 * <p>
 * Work handed to the application's executor runs on a thread that never saw
 * the request. Everything the framework keeps per thread is therefore absent
 * there: who the caller is, which request this belongs to, and the reference
 * the log is keyed by. Each of those reads as a plain answer rather than as
 * an error, so without this a signed in caller looks anonymous, a request
 * looks like a scheduled job, and a log line belongs to nobody.
 */
@Component
public class RequestContextTaskDecorator implements TaskDecorator {

    /**
     * Wraps work so it runs knowing what the thread that submitted it knew.
     *
     * @param work what was submitted
     * @return the same work, with the request's knowledge around it
     */
    @Override
    public Runnable decorate(Runnable work) {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        SecurityContext caller = SecurityContextHolder.getContext();
        Map<String, String> diagnostics = MDC.getCopyOfContextMap();

        return () -> runKnowing(work, request, caller, diagnostics);
    }

    /**
     * Runs the work with the captured context installed, then takes it away.
     *
     * <p>
     * The clearing matters as much as the setting. A thread that keeps any of
     * this attributes the next piece of work to the wrong caller, which is a
     * fault nobody sees until the two happen to differ.
     *
     * @param work what was submitted
     * @param request the request the work belongs to, if any
     * @param caller who the work is being done for
     * @param diagnostics what the log should carry
     */
    private static void runKnowing(
            Runnable work,
            RequestAttributes request,
            SecurityContext caller,
            Map<String, String> diagnostics) {
        if (request != null) {
            RequestContextHolder.setRequestAttributes(request);
        }

        SecurityContextHolder.setContext(caller);

        if (diagnostics != null) {
            MDC.setContextMap(diagnostics);
        }

        try {
            work.run();
        } finally {
            RequestContextHolder.resetRequestAttributes();
            SecurityContextHolder.clearContext();
            MDC.clear();
        }
    }
}
