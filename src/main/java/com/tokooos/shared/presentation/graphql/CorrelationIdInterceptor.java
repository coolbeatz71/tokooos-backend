package com.tokooos.shared.presentation.graphql;

import com.tokooos.shared.presentation.http.CorrelationId;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Carries the request's reference into the execution that answers it.
 *
 * <p>
 * The reference is put on the thread by a servlet filter, and the filter
 * takes it off again the moment it returns. Execution does not always finish
 * first, so reading it from the thread later finds it sometimes and not
 * others. Here it is handed to the execution itself, which outlives the
 * filter and carries it wherever the work goes.
 */
@Component
public class CorrelationIdInterceptor implements WebGraphQlInterceptor {

    /**
     * Copies the reference out of the request and into the execution.
     *
     * @param request the request being answered
     * @param chain the rest of the chain
     * @return the response
     */
    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        String reference = request.getHeaders().getFirst(CorrelationId.HEADER);

        if (reference != null) {
            request
                    .configureExecutionInput((input, builder) -> builder
                            .graphQLContext(context -> context.put(CorrelationId.KEY, reference))
                            .build());
        }

        return chain.next(request);
    }
}
