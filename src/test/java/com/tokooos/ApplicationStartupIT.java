package com.tokooos;

import com.tokooos.testsupport.DatabaseContainer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Boots the whole application against a real database.
 * The thinnest integration test there is: it asserts only that startup succeeded.
 */
@SpringBootTest
@Import(DatabaseContainer.class)
class ApplicationStartupIT {

    /**
     * Fails when a bean cannot be built, a required setting is missing,
     * a migration cannot run, or the mapping disagrees with the schema.
     */
    @Test
    void startsWithEveryBeanWiredAndTheMappingValid() {
    }
}
