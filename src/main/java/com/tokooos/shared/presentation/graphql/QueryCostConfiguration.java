package com.tokooos.shared.presentation.graphql;

import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.MaxQueryDepthInstrumentation;
import graphql.execution.instrumentation.Instrumentation;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Refuses a query that would cost more than the limits allow.
 *
 * <p>
 * One endpoint that accepts an arbitrary graph is one request away from being
 * a denial of service, and the request that does it looks exactly like a
 * legitimate one until it is executed.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(QueryCostSettings.class)
public class QueryCostConfiguration {

    /**
     * Refuses a query that nests more deeply than allowed.
     *
     * @param settings the limits this application runs with
     * @return the check, applied before anything is fetched
     */
    @Bean
    Instrumentation depthLimit(QueryCostSettings settings) {
        return new MaxQueryDepthInstrumentation(settings.maximumDepth());
    }

    /**
     * Refuses a query that resolves more fields than allowed.
     *
     * <p>
     * Depth alone is not enough: a shallow query that asks for a thousand
     * fields side by side costs as much as a deep one and passes a depth
     * check untouched.
     *
     * @param settings the limits this application runs with
     * @return the check, applied before anything is fetched
     */
    @Bean
    Instrumentation complexityLimit(QueryCostSettings settings) {
        return new MaxQueryComplexityInstrumentation(settings.maximumComplexity());
    }
}
