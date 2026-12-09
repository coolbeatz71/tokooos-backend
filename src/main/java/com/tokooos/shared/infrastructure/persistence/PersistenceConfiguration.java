package com.tokooos.shared.infrastructure.persistence;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Makes every declared repository inherit the shared one.
 *
 * <p>
 * Without this each module would have to name the base class itself, and the
 * first module that forgot would quietly lose the guards and the paging while
 * still compiling and running.
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(basePackages = "com.tokooos", repositoryBaseClass = SharedJpaRepository.class)
public class PersistenceConfiguration {
}
