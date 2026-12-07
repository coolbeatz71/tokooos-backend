package com.tokooos.testsupport;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * The database every integration test runs against.
 * One container is shared by the whole suite, because start up dominates the run.
 */
@TestConfiguration(proxyBeanMethods = false)
public class DatabaseContainer {

    /**
     * Supplies the datasource settings, so no connection string is repeated in a test.
     */
    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgres() {
        return new PostgreSQLContainer<>("postgres:18-alpine");
    }
}
