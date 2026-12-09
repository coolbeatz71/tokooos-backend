package com.tokooos;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.testsupport.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;

/**
 * Boots the whole application against a real database.
 *
 * <p>
 * Starting at all is most of what this proves: a bean that cannot be built, a
 * missing setting, a migration that will not run or a mapping that disagrees
 * with the schema all stop it here.
 *
 * <p>
 * The two settings asserted below are the ones start up cannot speak for,
 * because the application starts perfectly well with either of them wrong and
 * the damage only shows later.
 */
class ApplicationStartupIT extends BaseIntegrationTest {

    /**
     * The settings the running application resolved.
     */
    @Autowired
    private Environment settings;

    /**
     * Confirms the schema is owned by the migrations and not by the mapping.
     *
     * <p>
     * Anything other than validation lets the provider reconcile a mapping
     * that disagrees with the schema, which starts the application, serves
     * traffic, and quietly ends Flyway being the one place the schema is
     * decided.
     */
    @Test
    void leavesTheSchemaToTheMigrations() {
        assertThat(settings.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
    }

    /**
     * Confirms a lazy relation cannot be read after its transaction closed.
     *
     * <p>
     * With the session held open for the view, touching an unloaded relation
     * outside its transaction succeeds and emits a query per row. Nothing
     * fails, the page is correct, and the cost only appears under load.
     */
    @Test
    void refusesToHoldTheSessionOpenForTheView() {
        assertThat(settings.getProperty("spring.jpa.open-in-view")).isEqualTo("false");
    }
}
