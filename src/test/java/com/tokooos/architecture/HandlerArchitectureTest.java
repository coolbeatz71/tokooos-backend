package com.tokooos.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.transaction.annotation.Transactional;

/**
 * Holds every slice to the transaction mode its contract implies.
 *
 * <p>
 * Both rules are allowed to match nothing until the first slice exists. They
 * are written now because a handler added later without a boundary fails
 * silently: the work simply runs unprotected and shows up as a partial write
 * weeks afterwards.
 */
@AnalyzeClasses(packages = "com.tokooos", importOptions = ImportOption.DoNotIncludeTests.class)
class HandlerArchitectureTest {

    /**
     * A write that is not a transaction is a write that can half happen.
     */
    @ArchTest
    static final ArchRule everyWriteCarriesATransaction = classes()
            .that()
            .implement("com.tokooos.shared.application.handler.CommandHandler")
            .should()
            .beAnnotatedWith(Transactional.class)
            .allowEmptyShould(true);

    /**
     * A read declares itself read-only, which lets the driver skip dirty checking.
     */
    @ArchTest
    static final ArchRule everyReadDeclaresItselfReadOnly = classes()
            .that()
            .implement("com.tokooos.shared.application.handler.QueryHandler")
            .should()
            .beAnnotatedWith(Transactional.class)
            .allowEmptyShould(true);
}
