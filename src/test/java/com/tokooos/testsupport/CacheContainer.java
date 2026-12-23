package com.tokooos.testsupport;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * The shared cache level every integration test runs against.
 *
 * <p>
 * Started once for the whole suite beside the database, because the context
 * needs it to build at all: a cache that is only there in the tests that
 * exercise it would let every other test pass against a wiring that cannot
 * start in production.
 */
@TestConfiguration(proxyBeanMethods = false)
public class CacheContainer {

    /**
     * The port Redis listens on inside the container.
     */
    private static final int REDIS_PORT = 6379;

    /**
     * Supplies the container the cache settings are read from.
     *
     * @return the container backing the shared cache level
     */
    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
        return new GenericContainer<>(DockerImageName.parse("redis:8-alpine")).withExposedPorts(REDIS_PORT);
    }
}
