package com.tokooos.shared.presentation.http;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives every request a reference, and gives it back on the response.
 *
 * <p>
 * An identifier the caller sent is kept rather than replaced, so a request
 * that crossed another service can still be followed end to end. Anything
 * else gets a fresh one.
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
        String inbound = request.getHeader(CorrelationId.HEADER);
        String reference = StringUtils.hasText(inbound) ? inbound : CorrelationId.fresh();

        MDC.put(CorrelationId.KEY, reference);
        response.setHeader(CorrelationId.HEADER, reference);

        try {
            chain.doFilter(carrying(request, reference), response);
        } finally {
            MDC.remove(CorrelationId.KEY);
        }
    }

    /**
     * Presents the request as though the caller had sent the reference.
     *
     * <p>
     * Anything downstream that reads request headers then sees the same
     * reference whether the caller supplied one or this filter made it up.
     * Without this, work that happens after the filter returns has no way to
     * learn the reference the caller was given.
     *
     * @param request the request being handled
     * @param reference the identifier this request is known by
     * @return the request, with the reference among its headers
     */
    private static HttpServletRequest carrying(HttpServletRequest request, String reference) {
        return new HttpServletRequestWrapper(request) {

            @Override
            public String getHeader(String name) {
                return CorrelationId.HEADER.equalsIgnoreCase(name) ? reference : super.getHeader(name);
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                return CorrelationId.HEADER.equalsIgnoreCase(name)
                        ? Collections.enumeration(List.of(reference))
                        : super.getHeaders(name);
            }
        };
    }
}
