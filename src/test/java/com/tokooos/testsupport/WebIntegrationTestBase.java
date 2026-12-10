package com.tokooos.testsupport;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

/**
 * The context for a test that has to go over the wire.
 *
 * <p>
 * A real port rather than a mocked servlet, because the filters are part of
 * what is under test here. A mocked request skips the chain, so a reference
 * added by a filter would be absent and the test would prove the opposite of
 * what it claims.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import({DatabaseContainer.class, CacheContainer.class})
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/testing")
public abstract class WebIntegrationTestBase {
}
