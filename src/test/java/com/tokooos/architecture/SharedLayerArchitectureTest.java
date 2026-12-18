package com.tokooos.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Keeps the shared layer from learning any module's name.
 *
 * <p>
 * Shared code that knows a module is the start of the coupling the structure
 * exists to prevent, and the first convenient exception becomes the precedent
 * for every later one.
 */
@AnalyzeClasses(packages = "com.tokooos", importOptions = ImportOption.DoNotIncludeTests.class)
class SharedLayerArchitectureTest {

    /**
     * Every module this product will hold, named here and nowhere in shared.
     */
    private static final String[] MODULES = {
            "..identity..",
            "..content..",
            "..artist..",
            "..engagement..",
            "..community..",
            "..moment..",
            "..loyalty..",
            "..challenge..",
            "..media..",
            "..notification.."};

    /**
     * Shared code may be used by any module and may therefore know none of them.
     */
    @ArchTest
    static final ArchRule sharedNamesNoModule = noClasses()
            .that()
            .resideInAPackage("..shared..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(MODULES);
}
