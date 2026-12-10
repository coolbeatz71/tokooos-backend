package com.tokooos.shared.presentation.graphql;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * How much a single query is allowed to ask for.
 *
 * <p>
 * Both limits are set on day one. Adding them later breaks every client that
 * grew to depend on their absence, and a client cannot be asked to simplify a
 * query it has been sending successfully for a year.
 *
 * @param maximumDepth how deeply a query may nest before it is refused
 * @param maximumComplexity how many fields a query may resolve in total
 */
@Validated
@ConfigurationProperties("tokooos.graphql")
public record QueryCostSettings(@Min(1) int maximumDepth, @Min(1) int maximumComplexity) {
}
