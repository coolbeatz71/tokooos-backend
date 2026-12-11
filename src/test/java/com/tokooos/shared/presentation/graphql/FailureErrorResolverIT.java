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
        assertThat(codeFor("missing")).isEqualTo("NotFoundException");
        assertThat(codeFor("conflicting")).isEqualTo("ConflictException");
        assertThat(codeFor("badInput")).isEqualTo("BadRequestException");
        assertThat(codeFor("unauthenticated")).isEqualTo("AuthenticationException");
        assertThat(codeFor("forbidden")).isEqualTo("AuthorizationException");
        assertThat(codeFor("throttled")).isEqualTo("RateLimitExceededException");
        assertThat(codeFor("ruleRefused")).isEqualTo("DomainRuleException");
        assertThat(codeFor("unclassified")).isEqualTo("InternalServerException");
    }

    /**
     * Confirms a failure carries what a client can act on, and no more.
     */
    @Test
    void carriesWhatTheClientCanActOn() {
        assertThat(text("conflicting", "constraint")).isEqualTo("email_unique");
        assertThat(text("badInput", "field")).isEqualTo("cursor");
        assertThat(number("throttled", "retryAfterSeconds")).isEqualTo(30);
        assertThat(text("ruleRefused", "rule")).isEqualTo("example.rule.refused");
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
     * Confirms a value the database already held arrives as a bare conflict.
     *
     * <p>
     * Nothing catches the refusal on the way up. It is raised when the work
     * is written, long after the handler returned, and is recognised here by
     * its state rather than by anything in its message. What the constraint
     * is called stays behind: it names a table and a column.
     */
    @Test
    void reportsADuplicateAsAConflictAndNamesNothingElse() {
        assertThat(codeFor("duplicating")).isEqualTo("ConflictException");
        assertThat(extensions("duplicating")).containsOnlyKeys("code", "traceId", "timestamp", "classification");
    }

    /**
     * Confirms a duplicate never hands back what the database said.
     *
     * <p>
     * The failure raised when a write is refused carries the whole
     * statement: the table, its columns, the constraint and the value that
     * collided. Passing that on describes the schema to whoever provoked it,
     * and provoking it is as easy as registering twice.
     */
    @Test
    void neverRepeatsWhatTheDatabaseSaidAboutADuplicate() {
        String message = JsonPath.parse(ask("duplicating").body()).read("$.errors[0].message", String.class);

        assertThat(message)
                .doesNotContain("insert into")
                .doesNotContain("audit_probe")
                .doesNotContain("uq_audit_probe_label")
                .doesNotContain("taken-twice");
    }

    /**
     * Confirms refused input arrives as a bad request, naming each input.
     *
     * <p>
     * Driven through the real validator, so what is read back was decided by
     * the same path a slice's own command would take.
     */
    @Test
    void namesEachInputTheValidatorRefused() {
        String answer = GraphQlProbe.query(port, "{ validating(label: \"\") }").body();

        assertThat(JsonPath.parse(answer).read("$.errors[0].extensions.code", String.class))
                .isEqualTo("BadRequestException");
        assertThat(JsonPath.parse(answer).read("$.errors[0].extensions.fields.label", String.class)).isNotBlank();
    }

    /**
     * Confirms a refusal does not repeat what the validator said internally.
     *
     * <p>
     * The library's own summary strings every refusal together and names the
     * method and parameter it was checking, which is a shape the client did
     * not send.
     */
    @Test
    void doesNotRepeatHowTheValidatorDescribesItself() {
        String answer = GraphQlProbe.query(port, "{ validating(label: \"\") }").body();
        String message = JsonPath.parse(answer).read("$.errors[0].message", String.class);

        assertThat(message).doesNotContain("handle.").doesNotContain("ProbeCommand");
    }

    /**
     * Confirms a failure nobody classified is reported as one kind of thing.
     *
     * <p>
     * The name of whatever actually broke is a piece of the inside of the
     * server, so every failure a client can do nothing about arrives under
     * the same name and is told apart only by its reference.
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

        assertThat(message).doesNotContain("secret_column").doesNotContain("IllegalState").isNotBlank();
    }

    /**
     * Confirms a client is answered in the language it asked for.
     *
     * <p>
     * Negotiated from the request alone, so a visitor who has signed in
     * nowhere still reads their own language. Driven over a real request
     * because a field runs on a thread that never saw it, and the language
     * has to be carried there with everything else the request knew.
     */
    @Test
    void answersInTheLanguageTheClientAskedFor() {
        String english = messageOf(askIn("en", "unclassified"));
        String french = messageOf(askIn("fr", "unclassified"));

        assertThat(english).isNotBlank().isNotEqualTo(french);
        assertThat(french).isNotBlank();
    }

    /**
     * Confirms a language this product does not speak falls back to its own.
     *
     * <p>
     * To the language this product serves by default, never to whichever one
     * the host happens to be configured for, which would make the answer
     * depend on where the instance runs.
     */
    @Test
    void fallsBackToItsOwnDefaultForALanguageItDoesNotSpeak() {
        assertThat(messageOf(askIn("de", "unclassified"))).isEqualTo(messageOf(askIn("fr", "unclassified")));
    }

    /**
     * Asks for a field in one language.
     *
     * @param language what the client asks to read
     * @param field the field to ask for
     * @return the response
     */
    private HttpResponse<String> askIn(String language, String field) {
        return GraphQlProbe.carrying(port, "{ " + field + " }", Map.of("Accept-Language", language));
    }

    /**
     * Reads the sentence a person would be shown.
     *
     * @param response what the server answered
     * @return the message on the first error
     */
    private static String messageOf(HttpResponse<String> response) {
        return JsonPath.parse(response.body()).read("$.errors[0].message", String.class);
    }

    /**
     * Confirms a break the application named itself is told as any other.
     *
     * <p>
     * Its own message names a provider and an account. A client that could
     * tell this apart from a failure nobody classified could read the set of
     * things that go wrong inside the server by provoking them one at a time.
     */
    @Test
    void tellsABreakItNamedItselfNoDifferentlyFromOneItDidNot() {
        assertThat(codeFor("breaking")).isEqualTo("InternalServerException");
        assertThat(messageOf(ask("breaking")))
                .doesNotContain("deliberately")
                .doesNotContain("beneath")
                .isEqualTo(messageOf(ask("unclassified")));
    }

    /**
     * Confirms a miss nothing structured keeps the words it was raised with.
     *
     * <p>
     * The structured misses are worded at the edge from the kind of thing
     * they name. One written at a call site has no kind to word, so the
     * sentence a slice chose is the only one there is.
     */
    @Test
    void keepsTheWordsOfAMissNothingStructured() {
        assertThat(codeFor("missingUnstructured")).isEqualTo("NotFoundException");
        assertThat(messageOf(ask("missingUnstructured"))).isEqualTo("That page no longer exists.");
    }

    /**
     * Confirms a page marker the client invented is refused, not acted on.
     *
     * <p>
     * The marker is opaque and unauthenticated. One that cannot be read is
     * refused for being unreadable, and the refusal says nothing about what
     * a real one is made of.
     */
    @Test
    void refusesAPageMarkerThisServerNeverIssued() {
        String answer = GraphQlProbe
                .query(port, "{ probePage(size: 2, after: \"not-a-marker\") { pageInfo { endCursor } } }")
                .body();

        assertThat(JsonPath.parse(answer).read("$.errors[0].extensions.code", String.class))
                .isEqualTo("BadRequestException");
        assertThat(JsonPath.parse(answer).read("$.errors[0].message", String.class))
                .doesNotContain("Base64")
                .doesNotContain("createdAt");
    }

    /**
     * Confirms a rule refusal reaches a client as words, not as its own code.
     *
     * <p>
     * The failure carries the line it was built with, which names the code
     * and was written for the log. A client reads the sentence and branches
     * on the code carried beside it.
     */
    @Test
    void wordsARuleRefusalForThePersonReadingIt() {
        assertThat(messageOf(ask("ruleRefused")))
                .isNotBlank()
                .doesNotContain("example.rule.refused")
                .doesNotContain("Domain rule violated");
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
