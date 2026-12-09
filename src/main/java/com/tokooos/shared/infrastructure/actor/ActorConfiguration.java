package com.tokooos.shared.infrastructure.actor;

import com.tokooos.shared.application.actor.CurrentActor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Supplies an actor for the processes that have no caller.
 *
 * <p>
 * Conditional, so the request bound implementation at the edge takes over
 * wherever one exists. Without this the application could not start before
 * that edge is built, and a scheduled job would have nobody to attribute its
 * writes to afterwards.
 */
@Configuration(proxyBeanMethods = false)
public class ActorConfiguration {

    /**
     * Supplies the actor used when nothing more specific is registered.
     *
     * @return the actor behind work no request asked for
     */
    @Bean
    @ConditionalOnMissingBean(CurrentActor.class)
    CurrentActor systemActor() {
        return new SystemActor();
    }
}
