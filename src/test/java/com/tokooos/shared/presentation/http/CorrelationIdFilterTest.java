package com.tokooos.shared.presentation.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Covers what the filter leaves on the thread, and what it takes away again.
 *
 * <p>
 * Driven here rather than only over a real port because the case that breaks
 * silently is the one where the request fails: the reference has to come off
 * the thread whether the work succeeded or not, and a real request that
 * fails cleans up by ending.
 */
class CorrelationIdFilterTest {

    /**
     * The filter under test.
     */
    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    /**
     * Leaves the thread as it was found, whatever a test did to it.
     */
    @AfterEach
    void clear() {
        MDC.clear();
    }

    /**
     * Confirms the work behind the filter runs knowing the request's reference.
     *
     * @throws ServletException when the chain does
     * @throws IOException when the chain does
     */
    @Test
    void tagsTheThreadForAsLongAsTheWorkRuns() throws ServletException, IOException {
        AtomicReference<String> seen = new AtomicReference<>();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(new MockHttpServletRequest(), response, chainThat(() -> seen.set(CorrelationId.current())));

        assertThat(seen.get()).isNotNull();
        assertThat(response.getHeader(CorrelationId.HEADER)).isEqualTo(seen.get());
    }

    /**
     * Confirms a caller's own reference is the one the work and the response carry.
     *
     * @throws ServletException when the chain does
     * @throws IOException when the chain does
     */
    @Test
    void keepsAReferenceTheCallerBrought() throws ServletException, IOException {
        String upstream = UUID.randomUUID().toString();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> seen = new AtomicReference<>();

        request.addHeader(CorrelationId.HEADER, upstream);
        filter.doFilter(request, response, chainThat(() -> seen.set(CorrelationId.current())));

        assertThat(seen.get()).isEqualTo(upstream);
        assertThat(response.getHeader(CorrelationId.HEADER)).isEqualTo(upstream);
    }

    /**
     * Confirms the thread is left clean when the work finished.
     *
     * @throws ServletException when the chain does
     * @throws IOException when the chain does
     */
    @Test
    void takesTheTagOffWhenTheWorkFinished() throws ServletException, IOException {
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), new MockFilterChain());

        assertThat(CorrelationId.current()).isNull();
    }

    /**
     * Confirms the thread is left clean when the work failed.
     *
     * <p>
     * This is the one that breaks quietly. Threads are pooled, so a reference
     * left behind by a failed request is attributed to whichever request runs
     * next, and the log then says two callers were one.
     */
    @Test
    void takesTheTagOffEvenWhenTheWorkFailed() {
        assertThatThrownBy(
                () -> filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chainThat(() -> {
                    throw new IllegalStateException("the work failed");
                }))).isInstanceOf(IllegalStateException.class);

        assertThat(CorrelationId.current()).isNull();
    }

    /**
     * Builds a chain that runs one piece of work and nothing else.
     *
     * @param work what the chain should do
     * @return the chain
     */
    private static MockFilterChain chainThat(Runnable work) {
        return new MockFilterChain() {

            @Override
            public void doFilter(jakarta.servlet.ServletRequest request, jakarta.servlet.ServletResponse response) {
                work.run();
            }
        };
    }
}
