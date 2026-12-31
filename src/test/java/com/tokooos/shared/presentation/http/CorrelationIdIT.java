package com.tokooos.shared.presentation.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.tokooos.testsupport.GraphQlProbe;
import com.tokooos.testsupport.WebIntegrationTestBase;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Sends a reference of the caller's own and reads what the server did with it.
 *
 * <p>
 * Driven over a real port, because the decision belongs to a filter and what
 * a filter does to a header cannot be seen from anywhere else.
 */
class CorrelationIdIT extends WebIntegrationTestBase {

    /**
     * Where the running application is listening.
     */
    @LocalServerPort
    private int port;

    /**
     * Confirms a caller's own reference is kept, so a trace spans services.
     *
     * <p>
     * The reference is read back from both the response header and the error
     * the client is handed, because the two are what a support request is
     * matched on and either one alone can go stale.
     */
    @Test
    void followsARequestThatAlreadyCarriedAReference() {
        String upstream = UUID.randomUUID().toString();
        HttpResponse<String> response = askCarrying(upstream);

        assertThat(response.headers().firstValue(CorrelationId.HEADER)).contains(upstream);
        assertThat(traceOn(response)).isEqualTo(upstream);
    }

    /**
     * Confirms a reference the caller invented never reaches the log or the response.
     *
     * <p>
     * The value is written to every log line of the request, so a caller that
     * chose it chooses what the log says. Colliding deliberately with a
     * reference already seen would merge two callers' lines into one trail.
     *
     * @param invented what a caller might send instead of a reference
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "not-a-reference",
            "1-1-1-1-1",
            "../../etc/passwd",
            "00000000-0000-0000-0000-000000000000-and-more",
            "zzzzzzzz-zzzz-zzzz-zzzz-zzzzzzzzzzzz"})
    void refusesAReferenceTheCallerInvented(String invented) {
        HttpResponse<String> response = askCarrying(invented);
        String issued = response.headers().firstValue(CorrelationId.HEADER).orElseThrow();

        assertThat(issued).isNotEqualTo(invented);
        assertThat(UUID.fromString(issued)).isNotNull();
        assertThat(traceOn(response)).isEqualTo(issued);
    }

    /**
     * Confirms a request that arrived without a reference is given one.
     */
    @Test
    void issuesAReferenceToARequestThatArrivedWithout() {
        HttpResponse<String> response = GraphQlProbe.field(port, "missing");

        assertThat(response.headers().firstValue(CorrelationId.HEADER)).isPresent();
    }

    /**
     * Asks for a failing field with a reference of the caller's own.
     *
     * @param reference what the caller sends
     * @return the response, headers included
     */
    private HttpResponse<String> askCarrying(String reference) {
        return GraphQlProbe.carrying(port, "{ missing }", Map.of(CorrelationId.HEADER, reference));
    }

    /**
     * Reads the reference the client was handed on the error.
     *
     * @param response what the server answered
     * @return the reference on the first error
     */
    private static String traceOn(HttpResponse<String> response) {
        return JsonPath.parse(response.body()).read("$.errors[0].extensions.traceId");
    }
}
