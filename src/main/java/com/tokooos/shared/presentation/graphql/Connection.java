package com.tokooos.shared.presentation.graphql;

import com.tokooos.shared.application.paging.Cursor;
import com.tokooos.shared.application.paging.CursorPage;
import com.tokooos.shared.kernel.Entity;
import java.util.List;
import java.util.function.Function;

/**
 * One page of a list, in the shape every list on this surface takes.
 *
 * <p>
 * A cursor per item rather than one for the page, because a reader may
 * continue from any item they have, and a client that has to remember which
 * item the page cursor belonged to will eventually remember wrong.
 *
 * <p>
 * No total. A member facing list grows at the head while it is being read, so
 * a total is out of date before it is rendered and costs a second query to be
 * wrong with.
 *
 * @param edges the items, each with the marker that continues from it
 * @param pageInfo whether more follows, and where from
 * @param <T> what the client receives per item
 */
public record Connection<T>(List<Edge<T>> edges, PageInfo pageInfo) {

    /**
     * Holds the items against change after the page is built.
     *
     * @param edges the items
     * @param pageInfo whether more follows
     */
    public Connection {
        edges = List.copyOf(edges);
    }

    /**
     * Builds a page from what the repository returned.
     *
     * <p>
     * The aggregate is mapped to what the client sees before it goes in,
     * because an entity handed to a client is read after its transaction has
     * closed and publishes the shape of a table nobody meant to publish.
     *
     * @param page what the repository returned
     * @param node how an aggregate becomes what the client receives
     * @param cursor how an aggregate becomes the marker that continues from it
     * @param <S> the aggregate the repository returned
     * @param <T> what the client receives
     * @return the page, in the shape the surface uses
     */
    public static <S, T> Connection<T> from(CursorPage<S> page, Function<S, T> node, Function<S, String> cursor) {
        List<Edge<T>> edges = page
                .items()
                .stream()
                .map(item -> new Edge<>(node.apply(item), cursor.apply(item)))
                .toList();

        return new Connection<>(edges, new PageInfo(page.hasNext(), page.endCursor()));
    }

    /**
     * Builds the marker that continues from one persisted item.
     *
     * <p>
     * The same sort key and tie break the repository ordered by, so a marker
     * handed out here means the same thing when it comes back.
     *
     * @param item the item the marker points at
     * @return the encoded marker
     */
    public static String markerFor(Entity item) {
        return new Cursor(item.createdAt(), item.id()).encoded();
    }

    /**
     * One item, and the marker that continues from it.
     *
     * @param node what the client receives
     * @param cursor the marker that continues from this item
     * @param <T> what the client receives
     */
    public record Edge<T>(T node, String cursor) {
    }

    /**
     * Whether another page follows, and where it starts.
     *
     * @param hasNextPage whether anything follows this page
     * @param endCursor the marker the next page continues from, null at the end
     */
    public record PageInfo(boolean hasNextPage, String endCursor) {
    }
}
