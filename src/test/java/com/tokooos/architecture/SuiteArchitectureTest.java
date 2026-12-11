package com.tokooos.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Keeps the unit suite a unit suite.
 *
 * <p>
 * In a project built from separate compilation units a unit test physically
 * cannot reach the web layer. Here every test shares one classpath, so
 * nothing stops a unit test from booting the framework, opening a container
 * or talking to a database except this.
 *
 * <p>
 * The cost of losing it is not a failure. It is a suite that still passes and
 * takes minutes instead of seconds, and a distinction the whole testing
 * strategy rests on quietly stopping being true.
 *
 * <p>
 * This is the one analysis that deliberately imports the tests themselves,
 * since they are the subject.
 */
@AnalyzeClasses(packages = "com.tokooos")
class SuiteArchitectureTest {

    /**
     * A unit test boots nothing, starts nothing and reaches no database.
     *
     * <p>
     * Named rather than inferred: the suffix decides the suite, so a class
     * ending in {@code Test} runs in the fast suite whatever it actually
     * does. The bases the integration tests extend are named for what they
     * are instead, so they do not land here.
     */
    @ArchTest
    static final ArchRule noUnitTestBootsTheApplication = noClasses()
            .that()
            .haveSimpleNameEndingWith("Test")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework.boot.test..",
                    "org.springframework.test.context..",
                    "org.testcontainers..",
                    "org.springframework.data.repository..",
                    "org.springframework.data.jpa.repository..")
            .allowEmptyShould(true);
}
