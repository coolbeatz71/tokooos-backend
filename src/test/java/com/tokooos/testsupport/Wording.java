package com.tokooos.testsupport;

import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * Reads the real bundles, so a key nobody wrote fails the test that needs it.
 *
 * <p>
 * Deliberately not a stub. A stub would answer every key, and the mistake
 * worth catching is a message asked for under a name the bundles do not
 * carry, which reaches a client as a blank error.
 */
public final class Wording {

    /**
     * Holds no state of its own.
     */
    private Wording() {
    }

    /**
     * Builds the messages over the bundles the application ships.
     *
     * @return the messages, reading the language the test asked for
     */
    public static SharedFailureMessage fromTheBundles() {
        return over("com/tokooos/shared/application/failure/message/failure");
    }

    /**
     * Builds the messages over the shared bundle and one a module would add.
     *
     * <p>
     * The shared tier words no rule and no subject of its own, so the only
     * way to prove it reads a module's is to give it one. The stand in is a
     * real bundle on the test classpath, added the way a module adds its own.
     *
     * @return the messages, reading a module's wording as well as the shared one
     */
    public static SharedFailureMessage fromTheBundlesAndAModules() {
        return over("com/tokooos/shared/application/failure/message/failure", "com/tokooos/testsupport/probe-wording");
    }

    /**
     * Builds the messages over the named bundles, in the order given.
     *
     * @param basenames where the wording is read from
     * @return the messages
     */
    private static SharedFailureMessage over(String... basenames) {
        ResourceBundleMessageSource bundles = new ResourceBundleMessageSource();

        bundles.setBasenames(basenames);
        bundles.setDefaultEncoding("UTF-8");
        bundles.setFallbackToSystemLocale(false);

        return new SharedFailureMessage(bundles);
    }
}
