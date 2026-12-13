package com.tokooos.testsupport;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * The database every integration test runs against.
 *
 * <p>
 * One container is shared by the whole suite rather than started per class,
 * because start up dominates the run. Importing this configuration is all a
 * test needs to reach a real database.
 */
@TestConfiguration(proxyBeanMethods = false)
public class DatabaseContainer {

    /**
     * Supplies the container the datasource settings are read from.
     *
     * <p>
     * The service connection annotation hands the running container's host,
     * port and credentials to Spring, so no connection string is repeated in a
     * test or a properties file.
     *
     * @return the container backing every integration test
     */
    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgres() {
        return new PostgreSQLContainer<>("postgres:18-alpine");
    }
}
