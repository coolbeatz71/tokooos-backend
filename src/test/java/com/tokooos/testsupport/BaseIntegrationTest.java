package com.tokooos.testsupport;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

/**
 * The context every integration test runs in.
 *
 * <p>
 * One set of annotations in one place, so every test shares a context and a
 * pair of containers rather than building its own. The extra migration
 * location carries the tables that exist to prove the shared tiers before any
 * module owns one.
 */
@SpringBootTest
@Import({DatabaseContainer.class, CacheContainer.class})
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/testing")
public abstract class BaseIntegrationTest {
}
