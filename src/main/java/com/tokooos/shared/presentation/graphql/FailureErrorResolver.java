package com.tokooos.shared.presentation.graphql;

import com.tokooos.shared.presentation.error.ClientFailure;
import com.tokooos.shared.presentation.error.ErrorCode;
import com.tokooos.shared.presentation.error.FailureCatalogue;
import com.tokooos.shared.presentation.http.CorrelationId;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * The one place a thrown failure becomes something a client reads.
 *
 * <p>
 * No resolver builds an error of its own. A handler throws, this decides what
 * is said, and the wording of a refusal is therefore the same wherever it
 * came from.
 */
@Component
@Slf4j
public class FailureErrorResolver extends DataFetcherExceptionResolverAdapter {

    /**
     * What the framework's own classification says, per code.
     *
     * <p>
     * Without this every error is classified as a fetching failure, which
     * tells a reader nothing and disagrees with the code beside it.
     */
    private static final Map<ErrorCode, ErrorType> CLASSIFICATIONS = classifications();

    /**
     * Decides what a client is told about a failure.
     */
    private final FailureCatalogue catalogue;

    /**
     * The one source of time, so a test can say when a failure happened.
     */
    private final Clock clock;

    /**
     * Creates the resolver over the catalogue and the clock.
     *
     * @param catalogue what decides the code and the message
     * @param clock where the moment on each error comes from
     */
    public FailureErrorResolver(FailureCatalogue catalogue, Clock clock) {
        this.catalogue = catalogue;
        this.clock = clock;
    }

    /**
     * Describes one failure to the client that provoked it.
     *
     * @param failure the failure a handler threw
     * @param environment what was being resolved when it threw
     * @return the error the client receives
     */
    @Override
    protected GraphQLError resolveToSingleError(Throwable failure, DataFetchingEnvironment environment) {
        ClientFailure described = catalogue.describe(failure);
        String reference = environment.getGraphQlContext().getOrDefault(CorrelationId.KEY, CorrelationId.current());

        if (described.code() == ErrorCode.INTERNAL) {
            log.error("Unclassified failure on {}", environment.getExecutionStepInfo().getPath(), failure);
        }

        return GraphqlErrorBuilder
                .newError(environment)
                .errorType(CLASSIFICATIONS.getOrDefault(described.code(), ErrorType.INTERNAL_ERROR))
                .message(described.message())
                .extensions(membersOf(described, reference))
                .build();
    }

    /**
     * Builds what the error carries beside its message.
     *
     * <p>
     * The code, the reference and the moment are on every error, whatever its
     * kind. Support cannot ask for a reference that is only present on the
     * failures nobody classified.
     *
     * @param described what the client is told
     * @param reference the identifier the log carries for this request
     * @return the members of the error
     */
    private Map<String, Object> membersOf(ClientFailure described, String reference) {
        Map<String, Object> members = new LinkedHashMap<>(described.details());

        members.put("code", described.code().name());
        members.put("traceId", reference);
        members.put("timestamp", Instant.now(clock).toString());

        return members;
    }

    /**
     * Builds the classification each code is reported under.
     *
     * @return the classification per code
     */
    private static Map<ErrorCode, ErrorType> classifications() {
        Map<ErrorCode, ErrorType> byCode = new EnumMap<>(ErrorCode.class);

        byCode.put(ErrorCode.NOT_FOUND, ErrorType.NOT_FOUND);
        byCode.put(ErrorCode.CONFLICT, ErrorType.BAD_REQUEST);
        byCode.put(ErrorCode.BAD_REQUEST, ErrorType.BAD_REQUEST);
        byCode.put(ErrorCode.RULE_VIOLATION, ErrorType.BAD_REQUEST);
        byCode.put(ErrorCode.RATE_LIMITED, ErrorType.BAD_REQUEST);
        byCode.put(ErrorCode.UNAUTHENTICATED, ErrorType.UNAUTHORIZED);
        byCode.put(ErrorCode.FORBIDDEN, ErrorType.FORBIDDEN);
        byCode.put(ErrorCode.INTERNAL, ErrorType.INTERNAL_ERROR);

        return Map.copyOf(byCode);
    }
}
