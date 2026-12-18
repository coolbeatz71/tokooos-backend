package com.tokooos.shared.application.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

/**
 * Covers the clock every expiry in the product is measured against.
 *
 * <p>
 * The zone is the point. A clock in the platform default moves when the server
 * does and again when the season does, which makes a lockout window a
 * different length twice a year.
 */
class TimeConfigurationTest {

    /**
     * Confirms the supplied clock reads in UTC.
     */
    @Test
    void readsInUtcRatherThanWhereverTheServerIs() {
        assertThat(new TimeConfiguration().clock().getZone()).isEqualTo(ZoneOffset.UTC);
    }
}
