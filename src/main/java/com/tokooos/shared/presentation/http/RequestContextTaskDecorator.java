package com.tokooos.shared.presentation.http;

import java.util.Locale;
import java.util.Map;
import org.slf4j.MDC;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.task.TaskDecorator;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Carries what a request knows onto the thread that does its work.
 *
 * <p>
 * Work handed to the application's executor runs on a thread that never saw
 * the request. Everything the framework keeps per thread is therefore absent
 * there: who the caller is, which request this belongs to, the reference the
 * log is keyed by, and the language the answer is owed in. Each of those
 * reads as a plain answer rather than as an error, so without this a signed
 * in caller looks anonymous, a request looks like a scheduled job, a log line
 * belongs to nobody, and every message comes back in the default language.
 *
 * <p>
 * Only copies travel. The servlet container reuses its request objects as
 * soon as a response is written, so work still running would be reading
 * whichever caller arrived next.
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
        SecurityContext caller = SecurityContextHolder.getContext();
        Map<String, String> diagnostics = MDC.getCopyOfContextMap();
        Locale language = LocaleContextHolder.getLocale();

        return () -> runKnowing(work, caller, diagnostics, language);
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
     * @param caller who the work is being done for
     * @param diagnostics what the log should carry
     * @param language what the answer is owed in
     */
    private static void runKnowing(
            Runnable work,
            SecurityContext caller,
            Map<String, String> diagnostics,
            Locale language) {
        SecurityContextHolder.setContext(caller);
        LocaleContextHolder.setLocale(language);

        if (diagnostics != null) {
            MDC.setContextMap(diagnostics);
        }

        try {
            work.run();
        } finally {
            SecurityContextHolder.clearContext();
            LocaleContextHolder.resetLocaleContext();
            MDC.clear();
        }
    }
}
