package com.tokooos.shared.presentation.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.tokooos.testsupport.GraphQlProbe;
import com.tokooos.testsupport.WebIntegrationTestBase;
import java.util.Map;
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
     * Confirms each type is read back from a literal the client wrote.
     *
     * <p>
     * The half of the contract a serialising field cannot reach. A client
     * sends these as arguments, and a server that writes them correctly but
     * cannot read them back refuses every request that carries one.
     */
    @Test
    void readsEachTypeBackFromWhatAClientSent() {
        assertThat(echo("echoIdentifier(id: \"3f2504e0-4f89-41d3-9a0c-0305e82c3301\")", "echoIdentifier"))
                .isEqualTo("3f2504e0-4f89-41d3-9a0c-0305e82c3301");
        assertThat(echo("echoMoment(at: \"2026-03-04T05:06:07Z\")", "echoMoment")).isEqualTo("2026-03-04T05:06:07Z");
        assertThat(echo("echoDay(on: \"2026-03-04\")", "echoDay")).isEqualTo("2026-03-04");
    }

    /**
     * Confirms each type is read back from a value sent beside the query.
     *
     * <p>
     * A variable travels as JSON and a literal travels inside the query, and
     * the server reads them through different halves of the same coercion.
     * A client library sends variables, so this is the common path.
     */
    @Test
    void readsEachTypeBackFromAValueSentBesideTheQuery() {
        assertThat(withVariable("echoIdentifier", "id", "UUID", "3f2504e0-4f89-41d3-9a0c-0305e82c3301"))
                .isEqualTo("3f2504e0-4f89-41d3-9a0c-0305e82c3301");
        assertThat(withVariable("echoMoment", "at", "DateTime", "2026-03-04T05:06:07Z"))
                .isEqualTo("2026-03-04T05:06:07Z");
        assertThat(withVariable("echoDay", "on", "Date", "2026-03-04")).isEqualTo("2026-03-04");
    }

    /**
     * Confirms a value this server cannot read is refused, not guessed at.
     *
     * <p>
     * The same field is asked once with a value it accepts, so a refusal
     * caused by the field not existing cannot pass for a refusal caused by
     * the value.
     */
    @Test
    void refusesAValueItCannotRead() {
        assertThat(echo("echoIdentifier(id: \"3f2504e0-4f89-41d3-9a0c-0305e82c3301\")", "echoIdentifier"))
                .isEqualTo("3f2504e0-4f89-41d3-9a0c-0305e82c3301");
        assertThat(answerTo("{ echoIdentifier(id: \"not-an-identifier\") }")).isNull();
    }

    /**
     * Confirms a value written as something other than text is refused.
     *
     * <p>
     * Each of these three travels as text. A client sending a number has
     * either hand written the query or changed library, and guessing at what
     * it meant would accept a second shape in a contract that allows one.
     */
    @Test
    void refusesAValueThatWasNotWrittenAsText() {
        assertThat(answerTo("{ echoIdentifier(id: 42) }")).isNull();
        assertThat(answerTo("{ echoDay(on: true) }")).isNull();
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

    /**
     * Returns what a query answered with, which is nothing when it was refused.
     *
     * @param query the question, as a client would write it
     * @return the data the server answered with, or null when it answered none
     */
    @SuppressWarnings("unchecked")
    private Object answerTo(String query) {
        Map<String, Object> document = JsonPath.parse(GraphQlProbe.query(port, query).body()).read("$");

        assertThat(document).containsKey("errors");

        return document.get("data");
    }

    /**
     * Sends one field with its argument written into the query.
     *
     * @param call the field and its argument, as a client would write them
     * @param field the field's name, for reading the answer back
     * @return the value the server answered with
     */
    private String echo(String call, String field) {
        return JsonPath
                .parse(GraphQlProbe.query(port, "{ " + call + " }").body())
                .read("$.data." + field, String.class);
    }

    /**
     * Sends one field with its argument carried beside the query.
     *
     * @param field the field to ask for
     * @param argument the argument's name
     * @param type the argument's declared type
     * @param value the value to send
     * @return the value the server answered with
     */
    private String withVariable(String field, String argument, String type, String value) {
        String query = "query Probe($v: " + type + "!) { " + field + "(" + argument + ": $v) }";

        return JsonPath
                .parse(GraphQlProbe.asking(port, query, Map.of("v", value)).body())
                .read("$.data." + field, String.class);
    }
}
