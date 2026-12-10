package com.tokooos.shared.presentation.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.tokooos.shared.application.paging.Cursor;
import com.tokooos.testsupport.GraphQlProbe;
import com.tokooos.testsupport.WebIntegrationTestBase;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Reads a page the way a client does, down to the markers.
 *
 * <p>
 * The shape is a contract: a client reads the edges, keeps the last cursor
 * and asks again with it. Anything the server changes about that shape is a
 * change every installed copy has to survive, so it is pinned here rather
 * than described in a document.
 */
class ConnectionIT extends WebIntegrationTestBase {

    /**
     * Where the running application is listening.
     */
    @LocalServerPort
    private int port;

    /**
     * Confirms a page carries a marker for every item, not one for the page.
     *
     * <p>
     * A reader may continue from any item it holds. One marker for the whole
     * page makes a client remember which item it belonged to, and a client
     * that has to remember that will eventually remember wrong.
     */
    @Test
    void carriesAMarkerForEveryItem() {
        DocumentContext page = ask(2);

        List<String> markers = page.read("$.data.probePage.edges[*].cursor");
        List<String> items = page.read("$.data.probePage.edges[*].node");

        assertThat(items).hasSize(2);
        assertThat(markers).hasSize(2).doesNotHaveDuplicates();
    }

    /**
     * Confirms a marker is one this server issued and can read back.
     *
     * <p>
     * Opaque to a client, not to the server. A marker that cannot be decoded
     * here is one a reader could never continue from.
     */
    @Test
    void issuesMarkersItCanReadBack() {
        String marker = ask(2).<List<String>>read("$.data.probePage.edges[*].cursor").getFirst();

        assertThat(Cursor.of(marker)).isNotNull();
    }

    /**
     * Confirms a page says whether another follows, and where from.
     */
    @Test
    void saysWhetherAnotherPageFollows() {
        DocumentContext page = ask(2);

        assertThat(page.read("$.data.probePage.pageInfo.hasNextPage", Boolean.class)).isTrue();
        assertThat(page.read("$.data.probePage.pageInfo.endCursor", String.class)).isNotBlank();
    }

    /**
     * Confirms a page carries no total.
     *
     * <p>
     * A list a member reads grows while it is being read, so a total is out
     * of date before it is rendered and costs a second query to be wrong
     * with. Asking for one is a schema error rather than a slow answer.
     */
    @Test
    void offersNoTotalToAskFor() {
        String answer = GraphQlProbe.query(port, "{ probePage(size: 2) { pageInfo { total } } }").body();

        assertThat(answer).contains("errors");
    }

    /**
     * Asks for one page.
     *
     * @param size how many items to ask for
     * @return the answer, ready to read
     */
    private DocumentContext ask(int size) {
        return JsonPath
                .parse(GraphQlProbe
                        .query(port,
                                "{ probePage(size: " + size
                                        + ") { edges { node cursor } pageInfo { hasNextPage endCursor } } }")
                        .body());
    }
}
