package com.tokooos.shared.presentation.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.tokooos.testsupport.GraphQlProbe;
import com.tokooos.testsupport.WebIntegrationTestBase;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Pins the wire form of the three types every module writes.
 *
 * <p>
 * This is a contract with every installed copy of the application, not an
 * implementation detail. A client that parsed one form cannot be asked to
 * parse another, so a change here is a change nobody can deploy.
 */
class ScalarContractIT extends WebIntegrationTestBase {

    /**
     * Where the running application is listening.
     */
    @LocalServerPort
    private int port;

    /**
     * Confirms an identifier is written the way a person would recognise it.
     */
    @Test
    void writesAnIdentifierInItsCanonicalForm() {
        assertThat(read("identifier")).isEqualTo("3f2504e0-4f89-41d3-9a0c-0305e82c3301");
    }

    /**
     * Confirms a moment is written as a readable instant, never as a number.
     *
     * <p>
     * Epoch milliseconds would read as a number in every log, report and
     * error, and would silently lose the zone the value was always in.
     */
    @Test
    void writesAMomentAsAnInstantInUtc() {
        assertThat(read("moment")).isEqualTo("2026-03-04T05:06:07Z");
    }

    /**
     * Confirms a calendar date carries no time and no zone.
     */
    @Test
    void writesACalendarDateWithNothingElse() {
        assertThat(read("day")).isEqualTo("2026-03-04");
    }

    /**
     * Reads one field's value as the client would receive it.
     *
     * @param field the field to ask for
     * @return the value, as text
     */
    private String read(String field) {
        return JsonPath.parse(GraphQlProbe.field(port, field).body()).read("$.data." + field, String.class);
    }
}
