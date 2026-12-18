package com.tokooos.shared.application.paging;

import java.util.List;

/**
 * One page of a list a staff screen walks by number.
 *
 * <p>
 * Carries the total because a staff table shows how far through it is, and
 * that is worth the count it costs. Never used for a list a member sees.
 *
 * @param <T> what the page holds
 * @param items the rows in this page
 * @param page the zero-based index of this page
 * @param size how many rows a full page holds
 * @param total how many rows match in all
 */
public record OffsetPage<T>(List<T> items, int page, int size, long total) {

    /**
     * Copies the rows so the page cannot change under its reader.
     *
     * @param items the rows in this page
     * @param page the zero-based index of this page
     * @param size brought inside the server's limits, so no page divides by nothing
     * @param total how many rows match in all
     */
    public OffsetPage {
        items = List.copyOf(items);
        size = PageSize.clamp(size);
    }

    /**
     * Reports how many pages the total divides into.
     *
     * @return the page count, at least one even when nothing matches
     */
    public int pageCount() {
        return total == 0 ? 1 : (int) Math.ceil((double) total / size);
    }
}
