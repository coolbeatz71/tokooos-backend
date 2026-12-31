package com.tokooos.architecture;

import com.tokooos.ApiApplication;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Holds the modules to the boundaries they declare.
 *
 * <p>
 * Not an ArchUnit rule of ours: the framework derives the modules from the
 * package layout and checks them itself. What it refuses is a module reaching
 * into another's internals, and a cycle between two modules, neither of which
 * any amount of care prevents once the code compiles.
 *
 * <p>
 * It is written before the first module exists so that the first module is
 * checked, rather than the check being remembered once something has already
 * gone wrong.
 */
class ModuleArchitectureTest {

    /**
     * Confirms every module keeps to its own surface.
     */
    @Test
    void modulesKeepToTheirOwnSurface() {
        ApplicationModules.of(ApiApplication.class).verify();
    }
}
