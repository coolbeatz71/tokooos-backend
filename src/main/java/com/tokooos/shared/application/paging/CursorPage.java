package com.tokooos.shared.application.paging;

import java.util.List;

/**
 * One page of a list that grows at the head.
 *
 * <p>
 * Carries no total, because counting a live list costs a query on every
 * request and the number is stale by the time it is read. Everything a member
 * sees is paged this way.
 *
 * @param <T> what the page holds
 * @param items the rows in this page, in the order asked for
 * @param endCursor where the next page starts, or null at the end
 * @param hasNext whether asking again would return anything
 */
public record CursorPage<T>(List<T> items, String endCursor, boolean hasNext) {

    /**
     * Copies the rows so the page cannot change under its reader.
     *
     * @param items the rows in this page
     * @param endCursor where the next page starts
     * @param hasNext whether more rows exist
     */
    public CursorPage {
        items = List.copyOf(items);
    }

    /**
     * Builds a page that is the end of the list.
     *
     * @param <T> what the page holds
     * @param items the final rows
     * @return a page that reports no next page
     */
    public static <T> CursorPage<T> last(List<T> items) {
        return new CursorPage<>(items, null, false);
    }
}
