package com.tokooos.shared.kernel;

import java.util.List;
import java.util.Locale;

/**
 * The languages this product serves, and the one it falls back to.
 *
 * <p>
 * Declared once because the set is read in three places that must agree: the
 * negotiation at the edge, the resource bundles, and anywhere a stored
 * preference is validated.
 */
public final class Locales {

    /**
     * What a request is served when it asks for nothing, or asks for a language this product does not
     * speak.
     */
    public static final Locale DEFAULT = Locale.FRENCH;

    /**
     * Every language a request may negotiate.
     */
    public static final List<Locale> SUPPORTED = List.of(Locale.FRENCH, Locale.ENGLISH);

    /**
     * Holds no state of its own.
     */
    private Locales() {
    }
}
