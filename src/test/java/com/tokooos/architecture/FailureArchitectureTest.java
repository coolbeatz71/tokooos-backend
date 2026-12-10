package com.tokooos.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tokooos.shared.presentation.error.FailureStrategy;
import org.springframework.stereotype.Component;

/**
 * Holds the failure taxonomy and the strategies that speak for it in shape.
 *
 * <p>
 * Both rules are about what a new type inherits. A failure added later is
 * caught here if it is declared the wrong way, and a strategy added later is
 * caught here if the container will never see it.
 */
@AnalyzeClasses(packages = "com.tokooos", importOptions = ImportOption.DoNotIncludeTests.class)
class FailureArchitectureTest {

    /**
     * No failure is checked, so no slice between the throw and the edge declares it.
     *
     * <p>
     * A checked failure forces a throws clause onto every handler it passes
     * through, and the first person to find that tedious catches it and
     * carries on.
     */
    @ArchTest
    static final ArchRule noFailureHasToBeDeclared = classes()
            .that()
            .haveSimpleNameEndingWith("Exception")
            .and()
            .resideInAnyPackage("..shared.application.failure..", "..shared.kernel.rule..")
            .should()
            .beAssignableTo(RuntimeException.class);

    /**
     * Every strategy is a component, so the catalogue is given all of them.
     *
     * <p>
     * One the container never sees is a failure nobody speaks for, which
     * reaches a client as an internal error and the log as a stack trace.
     */
    @ArchTest
    static final ArchRule everyStrategyIsRegistered = classes()
            .that()
            .implement(FailureStrategy.class)
            .should()
            .beAnnotatedWith(Component.class);
}
