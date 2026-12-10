package com.tokooos.shared.presentation.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.tokooos.testsupport.GraphQlProbe;
import com.tokooos.testsupport.WebIntegrationTestBase;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Asks for more than one request is allowed to, and reads the refusal.
 *
 * <p>
 * One endpoint accepting an arbitrary graph is one request away from being a
 * denial of service, and the request that does it is indistinguishable from
 * a legitimate one until it has already run.
 */
class QueryCostIT extends WebIntegrationTestBase {

    /**
     * Where the running application is listening.
     */
    @LocalServerPort
    private int port;

    /**
     * Confirms a query within the limits is answered.
     */
    @Test
    void answersAQueryThatStaysWithinTheLimits() {
        assertThat(wasRefused(nested(3))).isFalse();
    }

    /**
     * Confirms a query nested past the limit is refused before it runs.
     *
     * <p>
     * Refused during analysis rather than while fetching, so nothing is read
     * from the database on behalf of a request that was never going to be
     * answered.
     */
    @Test
    void refusesAQueryNestedPastTheLimit() {
        assertThat(wasRefused(nested(20))).isTrue();
    }

    /**
     * Reports whether a query came back refused.
     *
     * <p>
     * The whole document is read rather than the errors alone, because a
     * question that was answered has no errors member at all and asking for
     * a member that is not there is itself a failure.
     *
     * @param query the question to ask
     * @return true when the answer carried errors
     */
    private boolean wasRefused(String query) {
        Map<String, Object> answer = JsonPath.parse(GraphQlProbe.query(port, query).body()).read("$", Map.class);

        return answer.containsKey("errors");
    }

    /**
     * Builds a query nested to a given depth.
     *
     * @param depth how many levels down to ask
     * @return the question
     */
    private static String nested(int depth) {
        StringBuilder query = new StringBuilder("{ root ");

        for (int level = 0; level < depth; level++) {
            query.append("{ child ");
        }

        query.append("{ name }");
        query.append(" }".repeat(depth));

        return query.append(" }").toString();
    }
}
