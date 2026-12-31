package com.tokooos.shared.presentation.graphql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokooos.shared.application.paging.CursorPage;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Covers the mapping a page goes through on its way out.
 *
 * <p>
 * Pure arithmetic over a list, so a running server proves nothing here that
 * this does not. What the server does prove is the shape a client receives,
 * which is a different question and has its own test.
 */
class ConnectionTest {

    /**
     * Confirms every item arrives with its own marker.
     */
    @Test
    void givesEveryItemItsOwnMarker() {
        Connection<String> page = Connection
                .from(new CursorPage<>(List.of("one", "two"), "end", true), item -> item, item -> "cursor-" + item);

        assertThat(page.edges()).extracting(Connection.Edge::node).containsExactly("one", "two");
        assertThat(page.edges()).extracting(Connection.Edge::cursor).containsExactly("cursor-one", "cursor-two");
    }

    /**
     * Confirms the item a client receives is not the one the repository returned.
     *
     * <p>
     * The mapping is required rather than optional so a page cannot be used
     * to hand an aggregate out, which is the thing a page of results is most
     * likely to do by accident.
     */
    @Test
    void handsOutWhatTheMappingProducedAndNotTheSource() {
        Connection<Integer> page = Connection
                .from(new CursorPage<>(List.of("one", "three"), null, false), String::length, item -> item);

        assertThat(page.edges()).extracting(Connection.Edge::node).containsExactly(3, 5);
    }

    /**
     * Confirms a page says whether another follows, and where from.
     */
    @Test
    void carriesWhereTheNextPageStarts() {
        Connection<String> page = Connection
                .from(new CursorPage<>(List.of("one"), "end", true), item -> item, item -> item);

        assertThat(page.pageInfo().hasNextPage()).isTrue();
        assertThat(page.pageInfo().endCursor()).isEqualTo("end");
    }

    /**
     * Confirms the last page points nowhere.
     */
    @Test
    void pointsNowhereAtTheEnd() {
        Connection<String> page = Connection.from(CursorPage.last(List.of("one")), item -> item, item -> item);

        assertThat(page.pageInfo().hasNextPage()).isFalse();
        assertThat(page.pageInfo().endCursor()).isNull();
    }

    /**
     * Confirms an empty page is a page rather than an absence.
     */
    @Test
    void returnsAnEmptyPageRatherThanNothing() {
        Connection<String> page = Connection.from(CursorPage.<String>last(List.of()), item -> item, item -> item);

        assertThat(page.edges()).isEmpty();
        assertThat(page.pageInfo().hasNextPage()).isFalse();
    }

    /**
     * Confirms a page cannot be changed after it is built.
     */
    @Test
    void refusesToBeChangedAfterItIsBuilt() {
        Connection<String> page = Connection.from(CursorPage.last(List.of("one")), item -> item, item -> item);

        assertThatThrownBy(() -> page.edges().add(new Connection.Edge<>("two", "cursor")))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
