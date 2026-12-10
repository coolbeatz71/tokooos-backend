package com.tokooos.testsupport;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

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
        HttpRequest request = HttpRequest
                .newBuilder(URI.create("http://localhost:" + port + "/graphql"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"query\": \"" + query.replace("\"", "\\\"") + "\"}"))
                .build();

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
