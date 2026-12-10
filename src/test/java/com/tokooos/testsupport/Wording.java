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
        ResourceBundleMessageSource bundles = new ResourceBundleMessageSource();

        bundles.setBasename("com/tokooos/shared/application/failure/message/failure");
        bundles.setDefaultEncoding("UTF-8");
        bundles.setFallbackToSystemLocale(false);

        return new SharedFailureMessage(bundles);
    }
}
