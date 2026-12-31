package com.tokooos.shared.presentation.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Submits work from one thread and reads what the other thread knew.
 *
 * <p>
 * Two threads are the whole point: everything carried here is held per
 * thread, so work run on the submitting thread would pass whatever the
 * decorator did or did not do.
 */
class RequestContextTaskDecoratorTest {

    /**
     * The decorator under test.
     */
    private final RequestContextTaskDecorator decorator = new RequestContextTaskDecorator();

    /**
     * Leaves the submitting thread as it was found.
     */
    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    /**
     * Confirms the caller is still the caller on the thread doing the work.
     *
     * <p>
     * Without this a signed in member is anonymous everywhere a resolver
     * runs, which is every field this product serves.
     *
     * @throws InterruptedException when the worker is interrupted
     */
    @Test
    void takesTheCallerOntoTheWorkingThread() throws InterruptedException {
        SecurityContextHolder.setContext(contextFor("ada"));

        assertThat(nameSeenByAWorker()).isEqualTo("ada");
    }

    /**
     * Confirms the reference the log is keyed by travels with the work.
     *
     * @throws InterruptedException when the worker is interrupted
     */
    @Test
    void takesTheRequestsReferenceOntoTheWorkingThread() throws InterruptedException {
        MDC.put(CorrelationId.KEY, "a-reference");

        AtomicReference<String> seen = new AtomicReference<>();
        runOnAnotherThread(decorator.decorate(() -> seen.set(MDC.get(CorrelationId.KEY))));

        assertThat(seen.get()).isEqualTo("a-reference");
    }

    /**
     * Confirms nothing is left behind for whatever runs next on that thread.
     *
     * <p>
     * Threads are reused. Anything still installed when the work ends is
     * attributed to the next piece of work, which is a fault nobody sees
     * until the two callers differ.
     *
     * @throws InterruptedException when the worker is interrupted
     */
    @Test
    void leavesNothingBehindOnTheWorkingThread() throws InterruptedException {
        SecurityContextHolder.setContext(contextFor("ada"));
        MDC.put(CorrelationId.KEY, "a-reference");

        Runnable decorated = decorator.decorate(() -> {
        });

        AtomicReference<String> afterwards = new AtomicReference<>("still there");
        AtomicReference<Authentication> left = new AtomicReference<>();

        runOnAnotherThread(() -> {
            decorated.run();
            afterwards.set(MDC.get(CorrelationId.KEY));
            left.set(SecurityContextHolder.getContext().getAuthentication());
        });

        assertThat(afterwards.get()).isNull();
        assertThat(left.get()).isNull();
    }

    /**
     * Confirms work submitted by no request at all still runs.
     *
     * <p>
     * A scheduled job carries no caller and no reference. Decorating its work
     * must not depend on either being there.
     *
     * @throws InterruptedException when the worker is interrupted
     */
    @Test
    void runsWorkThatNoRequestSubmitted() throws InterruptedException {
        SecurityContextHolder.clearContext();
        MDC.clear();

        AtomicReference<Boolean> ran = new AtomicReference<>(false);
        runOnAnotherThread(decorator.decorate(() -> ran.set(true)));

        assertThat(ran.get()).isTrue();
    }

    /**
     * Runs decorated work on a fresh thread and reads the caller it saw.
     *
     * @return the name the working thread saw, or null when it saw nobody
     * @throws InterruptedException when the worker is interrupted
     */
    private String nameSeenByAWorker() throws InterruptedException {
        AtomicReference<String> seen = new AtomicReference<>();

        runOnAnotherThread(decorator.decorate(() -> {
            Authentication found = SecurityContextHolder.getContext().getAuthentication();
            seen.set(found == null ? null : found.getName());
        }));

        return seen.get();
    }

    /**
     * Runs work on a thread of its own and waits for it.
     *
     * @param work what to run
     * @throws InterruptedException when the worker is interrupted
     */
    private static void runOnAnotherThread(Runnable work) throws InterruptedException {
        Thread worker = new Thread(work);

        worker.start();
        worker.join();
    }

    /**
     * Builds a context holding one signed in caller.
     *
     * @param name who the caller is
     * @return the context to install
     */
    private static SecurityContext contextFor(String name) {
        Authentication signedIn = new UsernamePasswordAuthenticationToken(
                name,
                "credential",
                List.of(new SimpleGrantedAuthority("ROLE_MEMBER")));

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(signedIn);

        return context;
    }
}
