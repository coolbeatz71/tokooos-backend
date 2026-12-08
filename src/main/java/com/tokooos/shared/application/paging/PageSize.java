package com.tokooos.shared.application.paging;

/**
 * The server's last word on how many rows one page may hold.
 *
 * <p>
 * A validator rejects an oversized request with a clear message, but it is not
 * the last line: a caller that reaches a repository another way still cannot
 * ask for ten thousand rows.
 */
public final class PageSize {

    /**
     * Used when a caller asks for a page without saying how big.
     */
    public static final int DEFAULT = 20;

    /**
     * The most any caller may have, however they ask.
     */
    public static final int MAXIMUM = 100;

    /**
     * Refuses to be built, because this type is a pair of limits.
     */
    private PageSize() {
    }

    /**
     * Brings a requested size inside the limits.
     *
     * @param requested what the caller asked for, or null for the default
     * @return a size between one and the maximum
     */
    public static int clamp(Integer requested) {
        if (requested == null) {
            return DEFAULT;
        }
        return Math.clamp(requested, 1, MAXIMUM);
    }
}
