package com.tokooos.shared.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * Holds the languages this product claims to serve to bundles that exist.
 *
 * <p>
 * Naming a language and shipping no wording for it is a change nothing else
 * refuses: the request negotiates, the bundle is missing, and the answer
 * silently arrives in another language.
 */
class LocalesTest {

    /**
     * A key the shared bundle carries, so a missing bundle is what fails.
     */
    private static final String A_KEY = "shared.failure.unexpected";

    /**
     * Confirms every language this product serves has wording of its own.
     *
     * <p>
     * A language with no bundle is not an error: the reader falls back to
     * the base one and answers in whatever language that holds. So the only
     * thing that tells a translated language from a missing one is that its
     * wording differs from every other language's.
     */
    @Test
    void shipsWordingOfItsOwnForEveryLanguageItServes() {
        Set<String> sentences = new HashSet<>();

        for (Locale language : Locales.SUPPORTED) {
            assertThat(sentences.add(bundles().getMessage(A_KEY, null, language)))
                    .describedAs("wording of its own for %s", language)
                    .isTrue();
        }
    }

    /**
     * Reads the bundles the application ships.
     *
     * @return the reader, falling back to no language but its own base
     */
    private static ResourceBundleMessageSource bundles() {
        ResourceBundleMessageSource reader = new ResourceBundleMessageSource();

        reader.setBasename("com/tokooos/shared/application/failure/message/failure");
        reader.setDefaultEncoding("UTF-8");
        reader.setFallbackToSystemLocale(false);

        return reader;
    }

    /**
     * Confirms the language a request that negotiates nothing falls back to is served.
     *
     * <p>
     * A default outside the set would leave every request that negotiates
     * nothing reading a bundle nobody maintains.
     */
    @Test
    void fallsBackToALanguageItActuallyServes() {
        assertThat(Locales.SUPPORTED).contains(Locales.DEFAULT);
    }
}
