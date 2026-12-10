package com.tokooos.testsupport;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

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
     * Asks a question with headers of the caller's own.
     *
     * @param port where the application is listening
     * @param query the question, as a client would write it
     * @param headers what the caller sends alongside it
     * @return the response, headers included
     */
    public static HttpResponse<String> carrying(int port, String query, Map<String, String> headers) {
        HttpRequest.Builder building = HttpRequest
                .newBuilder(URI.create("http://localhost:" + port + "/graphql"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"query\": \"" + query.replace("\"", "\\\"") + "\"}"));

        headers.forEach(building::header);

        HttpRequest request = building.build();

        try {
            return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while asking: " + query, interrupted);
        } catch (IOException unreachable) {
            throw new AssertionError("The application did not answer: " + query, unreachable);
        }
    }
}
