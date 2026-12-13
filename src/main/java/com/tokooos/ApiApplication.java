package com.tokooos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the API application.
 *
 * <p>
 * Bootstraps Spring Boot and initializes the application context, including
 * component scanning and auto-configuration. The {@code com.tokooos} package is
 * the root for scanning, so modules are organized as subpackages beneath it.
 */
@SpringBootApplication
public class ApiApplication {

    /**
     * Starts the Tokooos API application.
     *
     * <p>
     * Delegates initialization to Spring Boot, which creates the application
     * context, configures the infrastructure, and starts the embedded web server.
     *
     * @param args command-line arguments passed at startup
     */
    public static void main(String[] args) {
        SpringApplication.run(ApiApplication.class, args);
    }
}
