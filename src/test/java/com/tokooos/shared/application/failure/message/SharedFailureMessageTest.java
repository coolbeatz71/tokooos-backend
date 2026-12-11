package com.tokooos.shared.application.failure.message;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.shared.kernel.Locales;
import com.tokooos.testsupport.Wording;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.i18n.LocaleContextHolder;

/**
 * Holds every sentence the shared tier sends out to the languages it serves.
 *
 * <p>
 * A key missing from one bundle fails only in that language, only when that
 * failure happens, and only for the people reading it. One test over the
 * whole set finds it at build time instead.
 */
class SharedFailureMessageTest {

    /**
     * Every sentence this tier can send, named for the test report.
     *
     * @return the sentences to hold to the rules below
     */
    static Stream<Object[]> everySentence() {
        return Stream
                .of(said("not found", message -> message.notFound("Sprocket")),
                        said("unexpected", SharedFailureMessage::unexpected),
                        said("already taken", SharedFailureMessage::alreadyTaken),
                        said("refused input", SharedFailureMessage::refusedInput),
                        said("too many attempts", message -> message.tooManyAttempts(30)),
                        said("not signed in", SharedFailureMessage::notSignedIn),
                        said("not allowed", SharedFailureMessage::notAllowed),
                        said("rule refused", message -> message.rule("example.rule.refused", List.of())));
    }

    /**
     * Leaves the language as it was found.
     */
    @AfterEach
    void forgetTheLanguage() {
        LocaleContextHolder.resetLocaleContext();
    }

    /**
     * Confirms every sentence exists in every language this product serves.
     *
     * <p>
     * A key nobody wrote raises rather than returning nothing. A whole
     * bundle nobody wrote does not: the reader falls back to the base one
     * and answers in the wrong language, so each language is also held to
     * saying something no other language says.
     *
     * @param name what the sentence is for, so a failure names it
     * @param sentence how to ask for it
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("everySentence")
    void saysSomethingOfItsOwnInEveryLanguageThisProductServes(
            String name,
            Function<SharedFailureMessage, String> sentence) {
        SharedFailureMessage wording = Wording.fromTheBundles();
        Set<String> said = new HashSet<>();

        for (Locale language : Locales.SUPPORTED) {
            LocaleContextHolder.setLocale(language);
            String words = sentence.apply(wording);

            assertThat(words).describedAs("%s in %s", name, language).isNotBlank();
            assertThat(said.add(words)).describedAs("%s worded for %s, not borrowed", name, language).isTrue();
        }
    }

    /**
     * Confirms no sentence hands back the shape of the code behind it.
     *
     * <p>
     * A key echoed instead of resolved reads as a dotted identifier, which
     * is how a missing entry usually reaches a person.
     *
     * @param name what the sentence is for, so a failure names it
     * @param sentence how to ask for it
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("everySentence")
    void readsAsWordsRatherThanAsAKey(String name, Function<SharedFailureMessage, String> sentence) {
        LocaleContextHolder.setLocale(Locales.DEFAULT);

        assertThat(sentence.apply(Wording.fromTheBundles()))
                .describedAs("%s", name)
                .doesNotContain("shared.failure.")
                .doesNotContain("subject.")
                .doesNotContain("rule.");
    }

    /**
     * Names one sentence for the source method.
     *
     * @param name what the sentence is for
     * @param sentence how to ask for it
     * @return the pair, as the parameterised test takes them
     */
    private static Object[] said(String name, Function<SharedFailureMessage, String> sentence) {
        return new Object[]{name, sentence};
    }
}
