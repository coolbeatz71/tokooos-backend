package com.tokooos;

import com.tokooos.testsupport.BaseIntegrationTest;
import org.junit.jupiter.api.Test;

/**
 * Boots the whole application against a real database.
 *
 * <p>
 * The thinnest integration test there is: it asserts only that start up
 * succeeded, which is enough to prove the wiring, the configuration and the
 * migrations agree with each other.
 */
class ApplicationStartupIT extends BaseIntegrationTest {

    /**
     * Starts the context and fails on anything that stops it.
     *
     * <p>
     * A failure here means a bean cannot be built, a required setting is
     * missing, a migration cannot run, or the mapping disagrees with the
     * schema.
     */
    @Test
    void startsWithEveryBeanWiredAndTheMappingValid() {
    }
}
