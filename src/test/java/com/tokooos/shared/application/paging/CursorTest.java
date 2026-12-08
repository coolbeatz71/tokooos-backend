package com.tokooos.shared.application.paging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokooos.shared.application.failure.BadRequestException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Covers the page marker a client receives and hands back.
 *
 * <p>
 * The tie-break is the part that matters: without the identifier, rows sharing
 * a sort key repeat or vanish between pages, which is the failure cursor
 * paging exists to avoid.
 */
class CursorTest {

    /**
     * Confirms a cursor survives the round trip unchanged.
     */
    @Test
    void comesBackAsTheSameCursorItWentInAs() {
        Cursor original = new Cursor(Instant.ofEpochMilli(1_700_000_000_000L), UUID.randomUUID());

        assertThat(Cursor.of(original.encoded())).isEqualTo(original);
    }

    /**
     * Confirms two rows sharing a sort key produce different cursors.
     */
    @Test
    void separatesTwoRowsThatShareASortKey() {
        Instant sameMoment = Instant.ofEpochMilli(1_700_000_000_000L);

        assertThat(new Cursor(sameMoment, UUID.randomUUID()).encoded())
                .isNotEqualTo(new Cursor(sameMoment, UUID.randomUUID()).encoded());
    }

    /**
     * Confirms the encoded form carries nothing a client can read.
     */
    @Test
    void hidesWhatItCarriesFromTheClient() {
        UUID id = UUID.randomUUID();

        assertThat(new Cursor(Instant.EPOCH, id).encoded()).doesNotContain(id.toString());
    }

    /**
     * Confirms a marker that cannot be read is refused rather than guessed at.
     */
    @Test
    void refusesAMarkerItCannotRead() {
        assertThatThrownBy(() -> Cursor.of("not-a-cursor"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("page marker");
    }
}
