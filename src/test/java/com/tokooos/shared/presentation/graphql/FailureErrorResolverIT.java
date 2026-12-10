package com.tokooos.shared.presentation.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.tokooos.testsupport.GraphQlProbe;
import com.tokooos.testsupport.WebIntegrationTestBase;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Asks for each kind of failure and reads what a client would be told.
 *
 * <p>
 * Driven over a real port against the real endpoint, because the answer is
 * assembled by a filter, a resolver and the framework's own serialisation.
 * Anything short of a request proves only part of that.
 */
class FailureErrorResolverIT extends WebIntegrationTestBase {

    /**
     * Where the running application is listening.
     */
    @LocalServerPort
    private int port;

    /**
     * Confirms every kind of failure arrives under the code documented for it.
     */
    @Test
    void tellsTheClientWhichKindOfFailureItWas() {
        assertThat(codeFor("missing")).isEqualTo("NOT_FOUND");
        assertThat(codeFor("conflicting")).isEqualTo("CONFLICT");
        assertThat(codeFor("badInput")).isEqualTo("BAD_REQUEST");
        assertThat(codeFor("unauthenticated")).isEqualTo("UNAUTHENTICATED");
        assertThat(codeFor("forbidden")).isEqualTo("FORBIDDEN");
        assertThat(codeFor("throttled")).isEqualTo("RATE_LIMITED");
        assertThat(codeFor("ruleRefused")).isEqualTo("RULE_VIOLATION");
        assertThat(codeFor("unclassified")).isEqualTo("INTERNAL");
    }

    /**
     * Confirms a failure carries what a client can act on, and no more.
     */
    @Test
    void carriesWhatTheClientCanActOn() {
        assertThat(text("conflicting", "constraint")).isEqualTo("email_unique");
        assertThat(text("badInput", "field")).isEqualTo("cursor");
        assertThat(number("throttled", "retryAfterSeconds")).isEqualTo(30);
        assertThat(text("ruleRefused", "rule")).isEqualTo("identity.member.email-already-used");
        assertThat(text("missing", "subject")).isEqualTo("Member");
    }

    /**
     * Confirms a refusal to allow and a failed credential say nothing else.
     *
     * <p>
     * Naming the capability that was missing tells a caller what to go
     * looking for, and saying why a credential failed tells an attacker
     * whether the one they hold was ever real.
     *
     * <p>
     * The classification is the framework's own and is asserted to agree
     * with the code rather than be absent, because a classification that
     * contradicts the code beside it is worse than none.
     */
    @Test
    void saysNothingBeyondTheRefusalItself() {
        assertThat(extensions("forbidden")).containsOnlyKeys("code", "traceId", "timestamp", "classification");
        assertThat(extensions("unauthenticated")).containsOnlyKeys("code", "traceId", "timestamp", "classification");
        assertThat(text("forbidden", "classification")).isEqualTo("FORBIDDEN");
        assertThat(text("unauthenticated", "classification")).isEqualTo("UNAUTHORIZED");
    }

    /**
     * Confirms a value the database already held arrives as a conflict.
     *
     * <p>
     * Nothing catches the refusal on the way up. It is raised when the work
     * is written, long after the handler returned, and is recognised here by
     * its state rather than by anything in its message.
     */
    @Test
    void tellsTheClientWhichValueWasAlreadyTaken() {
        assertThat(codeFor("duplicating")).isEqualTo("CONFLICT");
        assertThat(text("duplicating", "constraint")).isEqualTo("uq_audit_probe_label");
    }

    /**
     * Confirms a failure nobody classified describes nothing about the server.
     *
     * <p>
     * The cause names a column that does not exist. Passing that on hands a
     * stranger a piece of the schema, so what reaches the client is a fixed
     * sentence and the reference that finds the real one in the log.
     */
    @Test
    void describesNothingAboutTheServerWhenNobodyClassifiedIt() {
        HttpResponse<String> response = ask("unclassified");
        String message = JsonPath.parse(response.body()).read("$.errors[0].message");

        assertThat(message).doesNotContain("secret_column").doesNotContain("IllegalState");
        assertThat(message).isEqualTo("Something went wrong. The reference below identifies this incident.");
    }

    /**
     * Confirms the reference on the error is the one the request carried.
     *
     * <p>
     * A reference the client cannot quote back, or that does not appear in
     * the log, is decoration. This is the whole point of carrying one.
     */
    @Test
    void carriesTheSameReferenceTheRequestWasGiven() {
        HttpResponse<String> response = ask("missing");
        String onTheError = JsonPath.parse(response.body()).read("$.errors[0].extensions.traceId");

        assertThat(onTheError).isEqualTo(response.headers().firstValue("X-Correlation-Id").orElseThrow());
    }

    /**
     * Confirms a failure says when it happened, in a form a log can be matched to.
     */
    @Test
    void saysWhenItHappened() {
        String moment = JsonPath.parse(ask("missing").body()).read("$.errors[0].extensions.timestamp");

        assertThat(Instant.parse(moment)).isNotNull();
    }

    /**
     * Confirms the transport status says nothing about the operation.
     */
    @Test
    void answersEveryRequestWithTheSameTransportStatus() {
        assertThat(ask("missing").statusCode()).isEqualTo(200);
        assertThat(ask("fine").statusCode()).isEqualTo(200);
    }

    /**
     * Reads the code a field's failure arrived under.
     *
     * @param field the field to ask for
     * @return the error code
     */
    private String codeFor(String field) {
        return text(field, "code");
    }

    /**
     * Reads one member of the error a field produced, as text.
     *
     * @param field the field to ask for
     * @param member the member to read
     * @return the member's value
     */
    private String text(String field, String member) {
        return JsonPath.parse(ask(field).body()).read("$.errors[0].extensions." + member, String.class);
    }

    /**
     * Reads one member of the error a field produced, as a number.
     *
     * @param field the field to ask for
     * @param member the member to read
     * @return the member's value
     */
    private int number(String field, String member) {
        return JsonPath.parse(ask(field).body()).read("$.errors[0].extensions." + member, Integer.class);
    }

    /**
     * Reads every member of the error a field produced.
     *
     * @param field the field to ask for
     * @return the members, keyed by name
     */
    private Map<String, Object> extensions(String field) {
        DocumentContext answer = JsonPath.parse(ask(field).body());

        return answer.read("$.errors[0].extensions");
    }

    /**
     * Asks for one field and returns the whole response.
     *
     * @param field the field to ask for
     * @return the response, headers included
     */
    private HttpResponse<String> ask(String field) {
        return GraphQlProbe.field(port, field);
    }
}
