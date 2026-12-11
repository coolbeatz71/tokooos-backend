package com.tokooos.testsupport;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Asks the running application a question, with nothing in between.
 *
 * <p>
 * The plain client rather than a framework one, so a test sees exactly the
 * bytes a client would and can read the headers a filter added.
 */
public final class GraphQlProbe {

    /**
     * Sends the requests.
     */
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    /**
     * Holds no state of its own.
     */
    private GraphQlProbe() {
    }

    /**
     * Asks for one field by name.
     *
     * @param port where the application is listening
     * @param field the field to ask for
     * @return the response, headers included
     */
    public static HttpResponse<String> field(int port, String field) {
        return query(port, "{ " + field + " }");
    }

    /**
     * Asks an arbitrary question.
     *
     * @param port where the application is listening
     * @param query the question, as a client would write it
     * @return the response, headers included
     */
    public static HttpResponse<String> query(int port, String query) {
        return carrying(port, query, Map.of());
    }

    /**
     * Asks a question carrying its values beside it rather than inside it.
     *
     * <p>
     * A client library sends variables, and the server reads those through a
     * different half of the same coercion than it reads a literal written
     * into the query.
     *
     * @param port where the application is listening
     * @param query the question, naming the variables it expects
     * @param variables the values the question refers to
     * @return the response, headers included
     */
    public static HttpResponse<String> asking(int port, String query, Map<String, String> variables) {
        String declared = variables
                .entrySet()
                .stream()
                .map(entry -> "\"" + entry.getKey() + "\": \"" + entry.getValue() + "\"")
                .collect(Collectors.joining(", "));

        String body = "{\"query\": \"" + escaped(query) + "\", \"variables\": {" + declared + "}}";

        return send(port, body, Map.of(), query);
    }

    /**
     * Asks a question with headers of the caller's own.
     *
     * @param port where the application is listening
     * @param query the question, as a client would write it
     * @param headers what the caller sends alongside it
     * @return the response, headers included
     */
    public static HttpResponse<String> carrying(int port, String query, Map<String, String> headers) {
        return send(port, "{\"query\": \"" + escaped(query) + "\"}", headers, query);
    }

    /**
     * Sends one prepared body and hands back what the application answered.
     *
     * @param port where the application is listening
     * @param body the request body, already built
     * @param headers what the caller sends alongside it
     * @param asked the question, for naming it when the send fails
     * @return the response, headers included
     */
    private static HttpResponse<String> send(int port, String body, Map<String, String> headers, String asked) {
        HttpRequest.Builder building = HttpRequest
                .newBuilder(URI.create("http://localhost:" + port + "/graphql"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));

        headers.forEach(building::header);

        try {
            return CLIENT.send(building.build(), HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while asking: " + asked, interrupted);
        } catch (IOException unreachable) {
            throw new AssertionError("The application did not answer: " + asked, unreachable);
        }
    }

    /**
     * Escapes a question so it survives being written into a JSON string.
     *
     * @param query the question, as a client would write it
     * @return the question, escaped
     */
    private static String escaped(String query) {
        return query.replace("\"", "\\\"");
    }
}
