package com.tokooos.shared.application.paging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Covers the two page shapes and the limit that bounds them.
 *
 * <p>
 * The clamp is tested at its edges because it is the server's last word: a
 * caller reaching a repository another way still cannot ask for everything.
 */
class PageTest {

    /**
     * Confirms a page cannot be changed after it is built.
     */
    @Test
    void refusesToChangeOnceBuilt() {
        List<String> source = new ArrayList<>(List.of("one"));
        CursorPage<String> page = new CursorPage<>(source, "next", true);

        source.add("two");

        assertThat(page.items()).containsExactly("one");
        assertThatThrownBy(() -> page.items().add("three")).isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * Confirms the end of a list reports no next page.
     */
    @Test
    void reportsNoNextPageAtTheEnd() {
        CursorPage<String> page = CursorPage.last(List.of("one"));

        assertThat(page.hasNext()).isFalse();
        assertThat(page.endCursor()).isNull();
    }

    /**
     * Confirms a partly filled page still counts as one page.
     */
    @Test
    void countsAPartlyFilledPageAsOne() {
        assertThat(new OffsetPage<>(List.of("one"), 0, 20, 1).pageCount()).isEqualTo(1);
    }

    /**
     * Confirms an empty result is one page rather than none.
     */
    @Test
    void countsAnEmptyResultAsOnePage() {
        assertThat(new OffsetPage<>(List.of(), 0, 20, 0).pageCount()).isEqualTo(1);
    }

    /**
     * Confirms a remainder rounds up to another page.
     */
    @Test
    void roundsARemainderUpToAnotherPage() {
        assertThat(new OffsetPage<>(List.of(), 0, 20, 21).pageCount()).isEqualTo(2);
    }

    /**
     * Confirms an unstated size falls back to the default.
     */
    @Test
    void fallsBackToTheDefaultSize() {
        assertThat(PageSize.clamp(null)).isEqualTo(PageSize.DEFAULT);
    }

    /**
     * Confirms an oversized request is cut to the maximum.
     */
    @Test
    void cutsAnOversizedRequestToTheMaximum() {
        assertThat(PageSize.clamp(10_000)).isEqualTo(PageSize.MAXIMUM);
    }

    /**
     * Confirms a request for nothing still returns one row.
     */
    @Test
    void refusesAPageOfNothing() {
        assertThat(PageSize.clamp(0)).isEqualTo(1);
        assertThat(PageSize.clamp(-5)).isEqualTo(1);
    }
}
