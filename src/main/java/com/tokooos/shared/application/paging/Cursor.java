package com.tokooos.shared.application.paging;

import com.tokooos.shared.application.failure.BadRequestException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

/**
 * Where a page of a growing list continues from.
 *
 * <p>
 * A cursor always carries the identifier alongside the sort key. Rows sharing
 * a sort key would otherwise repeat or vanish between pages, which is the
 * failure offset paging has and this is meant to avoid.
 *
 * @param sortedAt the sort key the page was ordered by
 * @param id the row that key belonged to, breaking the tie
 */
public record Cursor(Instant sortedAt, UUID id) {

    /**
     * Separates the two halves inside the encoded form.
     */
    private static final String SEPARATOR = "|";

    /**
     * Encodes the cursor into the opaque value a client echoes back.
     *
     * <p>
     * Opaque on purpose: a client that decodes it depends on a shape that will
     * change the first time a list is sorted differently. The moment is
     * written whole rather than as milliseconds, because the column it is
     * compared against keeps microseconds and a truncated marker hides every
     * row inside the moment it was truncated to.
     *
     * @return the encoded cursor
     */
    public String encoded() {
        String raw = sortedAt + SEPARATOR + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Reads a cursor the client sent back.
     *
     * <p>
     * The marker is opaque, not authenticated. A forged one can only move a
     * reader to another position in a list they already see, so it is refused
     * for being unreadable rather than for being unauthentic.
     *
     * @param encoded the value handed out by a previous page
     * @return the decoded cursor
     */
    public static Cursor of(String encoded) {
        try {
            String raw = new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8);
            int split = raw.indexOf(SEPARATOR);
            return new Cursor(Instant.parse(raw.substring(0, split)), UUID.fromString(raw.substring(split + 1)));
        } catch (RuntimeException malformed) {
            throw new BadRequestException("cursor", "That page marker is not one this server issued.");
        }
    }
}
