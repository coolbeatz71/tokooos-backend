package com.tokooos.shared.application.time;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Supplies the one clock the application is allowed to read.
 *
 * <p>
 * Everything that expires depends on this: one-time codes, sessions, token
 * lifetimes and lockout windows. A test replaces the bean with a fixed clock
 * and moves time deliberately, which is impossible when code reads the wall
 * clock for itself.
 */
@Configuration(proxyBeanMethods = false)
public class TimeConfiguration {

    /**
     * Provides the system clock, in UTC.
     *
     * <p>
     * UTC rather than the platform default, so behaviour does not change when
     * the server moves or the season does.
     *
     * @return the clock every component injects
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
