package com.tokooos.shared.presentation.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.testsupport.WebIntegrationTestBase;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Asks the running application for each management endpoint, as a stranger.
 *
 * <p>
 * The chain lets every request through, so whatever is exposed is public.
 * What is reachable is therefore decided by the exposure list alone, and this
 * is the only place that decision is visible from outside.
 */
class ManagementExposureIT extends WebIntegrationTestBase {

    /**
     * Sends the requests.
     */
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    /**
     * Where the running application is listening.
     */
    @LocalServerPort
    private int port;

    /**
     * Confirms liveness and readiness answer, because the platform asks for them.
     */
    @Test
    void answersWhetherItIsRunning() {
        assertThat(statusOf("/actuator/health")).isEqualTo(200);
    }

    /**
     * Confirms nothing describing the inside of the server is reachable.
     *
     * <p>
     * Metrics names the pool sizes, the JVM internals and every route in use,
     * and an exposed endpoint here has nothing in front of it.
     *
     * @param endpoint what a stranger might try
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "/actuator/metrics",
            "/actuator/env",
            "/actuator/beans",
            "/actuator/configprops",
            "/actuator/mappings",
            "/actuator/heapdump",
            "/actuator/threaddump",
            "/actuator/loggers"})
    void describesNothingAboutItselfToAStranger(String endpoint) {
        assertThat(statusOf(endpoint)).isEqualTo(404);
    }

    /**
     * Asks for one path and returns what the server answered with.
     *
     * @param path what to ask for
     * @return the status code
     */
    private int statusOf(String path) {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();

        try {
            return CLIENT.send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while asking for " + path, interrupted);
        } catch (IOException unreachable) {
            throw new AssertionError("The application did not answer for " + path, unreachable);
        }
    }
}
