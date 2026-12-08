package com.tokooos.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Enforces the direction dependencies are allowed to point.
 *
 * <p>
 * These rules are the whole of the enforcement. The tiers are packages in one
 * jar rather than separate compilation units, so nothing but this test stops a
 * class importing something it should not see.
 */
@AnalyzeClasses(packages = "com.tokooos", importOptions = ImportOption.DoNotIncludeTests.class)
class LayerDependencyArchitectureTest {

    /**
     * The kernel is the innermost tier and answers to nothing.
     */
    @ArchTest
    static final ArchRule kernelDependsOnNothingOfOurs = noClasses()
            .that()
            .resideInAPackage("..shared.kernel..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..shared.domain..", "..shared.application..", "..shared.infrastructure..",
                    "..shared.presentation..");

    /**
     * Finding things is an application concern, so the kernel never learns about it.
     */
    @ArchTest
    static final ArchRule domainKnowsOnlyTheKernel = noClasses()
            .that()
            .resideInAPackage("..shared.domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..shared.application..", "..shared.infrastructure..", "..shared.presentation..");

    /**
     * The application layer may name a port, never the library behind one.
     */
    @ArchTest
    static final ArchRule applicationKnowsNoProvider = noClasses()
            .that()
            .resideInAPackage("..shared.application..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "..shared.infrastructure..",
                    "..shared.presentation..",
                    "org.springframework.data..",
                    "org.hibernate..",
                    "org.postgresql..",
                    "org.testcontainers..");

    /**
     * Mapping annotations are allowed inward; the framework itself is not.
     */
    @ArchTest
    static final ArchRule theInnerTiersAreFreeOfSpring = noClasses()
            .that()
            .resideInAnyPackage("..shared.kernel..", "..shared.domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework..");

    /**
     * A provider is a choice the inner tiers are not allowed to depend on.
     */
    @ArchTest
    static final ArchRule theInnerTiersNameNoProvider = noClasses()
            .that()
            .resideInAnyPackage("..shared.kernel..", "..shared.domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "org.hibernate..",
                    "org.postgresql..",
                    "org.testcontainers..",
                    "com.zaxxer..",
                    "redis..",
                    "io.lettuce..");

    /**
     * No layer reaches into a module's infrastructure.
     *
     * <p>
     * Allowed to match nothing until the first module exists, which is why it is
     * written now rather than remembered later.
     */
    @ArchTest
    static final ArchRule nothingReachesIntoModuleInfrastructure = noClasses()
            .that()
            .resideInAnyPackage("..shared..", "..internal.domain..", "..internal.application..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..internal.infrastructure..")
            .allowEmptyShould(true);

    /**
     * A module's own domain must not acquire the notion of a repository.
     *
     * <p>
     * Allowed to match nothing, because the rule is written before the first
     * module exists. It starts enforcing the day one appears, which is the point
     * of writing it now rather than remembering to write it later.
     */
    @ArchTest
    static final ArchRule moduleDomainsDoNotSeeRepositories = noClasses()
            .that()
            .resideInAPackage("..internal.domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..shared.domain..", "..internal.infrastructure..", "org.springframework..")
            .allowEmptyShould(true);
}
