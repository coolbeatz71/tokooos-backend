package com.tokooos.shared.presentation.http;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives every request a reference, and gives it back on the response.
 *
 * <p>
 * A reference the caller sent is kept rather than replaced, so a request that
 * crossed another service can still be followed end to end. It is kept only
 * when it is shaped like one this server would have issued; anything else
 * gets a fresh reference, because the value is written to every log line of
 * the request and echoed on the response.
 *
 * <p>
 * First in the chain on purpose: a failure in a later filter should still be
 * logged against a reference the caller was given.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    /**
     * Tags the request, then clears the tag however the request ends.
     *
     * <p>
     * The clear is not optional. Threads are pooled, so an identifier left
     * behind is attributed to whichever request runs next.
     *
     * @param request the request being handled
     * @param response the response being built
     * @param chain the rest of the chain
     * @throws ServletException when the chain does
     * @throws IOException when the chain does
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String reference = CorrelationId.accepted(request.getHeader(CorrelationId.HEADER));

        MDC.put(CorrelationId.KEY, reference);
        response.setHeader(CorrelationId.HEADER, reference);

        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(CorrelationId.KEY);
        }
    }
}
