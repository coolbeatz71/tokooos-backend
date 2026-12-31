package com.tokooos.shared.presentation.error.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.shared.application.failure.AuthenticationException;
import com.tokooos.shared.application.failure.AuthorizationException;
import com.tokooos.shared.application.failure.BadRequestException;
import com.tokooos.shared.application.failure.ConflictException;
import com.tokooos.shared.application.failure.InternalServerException;
import com.tokooos.shared.application.failure.NotFoundException;
import com.tokooos.shared.application.failure.RateLimitExceededException;
import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import com.tokooos.shared.kernel.rule.DomainRuleException;
import com.tokooos.testsupport.Wording;
import jakarta.validation.ConstraintViolationException;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;

/**
 * Holds each strategy to what it claims and to what it hands a client.
 *
 * <p>
 * Which strategies exist, and whether two of them claim the same failure, is
 * asked of the running application instead: a set written out here is a copy
 * of the registry and drifts from it the first time somebody adds one.
 */
class FailureStrategyContractTest {

    /**
     * A rule code of no module's, standing in for any other.
     */
    private static final String A_RULE = "example.rule.refused";

    /**
     * What a person reads, read from the bundles the application ships.
     */
    private final SharedFailureMessage wording = Wording.fromTheBundles();

    /**
     * Reads every message below in one language, so the words are the test's to assert.
     */
    @BeforeEach
    void speakEnglish() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
    }

    /**
     * Leaves the language as it was found.
     */
    @AfterEach
    void forgetTheLanguage() {
        LocaleContextHolder.resetLocaleContext();
    }

    /**
     * Confirms a strategy claiming by type declines its neighbours.
     */
    @Test
    void claimsItsOwnFailureAndDeclinesTheOthers() {
        assertThat(new NotFoundStrategy(wording).handles(new NotFoundException("Member", "id", 1))).isTrue();
        assertThat(new NotFoundStrategy(wording).handles(new ConflictException("c", "m"))).isFalse();
        assertThat(new AuthorizationStrategy().handles(new AuthorizationException("no"))).isTrue();
        assertThat(new AuthorizationStrategy().handles(new AuthenticationException("no"))).isFalse();
    }

    /**
     * Confirms the strategy that claims by content claims only that content.
     *
     * <p>
     * It is the one whose claim is not the compiler's, so it is the one that
     * can quietly widen. A claim on everything would answer for failures
     * nobody wrote it for, under a name that says a value was taken.
     */
    @Test
    void claimsRefusedInputAndNothingElse() {
        ValidationStrategy refusals = new ValidationStrategy(wording);

        assertThat(refusals.handles(new ConstraintViolationException(Set.of()))).isTrue();
        assertThat(refusals.handles(new BadRequestException("cursor", "unreadable"))).isFalse();
        assertThat(refusals.handles(new ConflictException("email_unique", "taken"))).isFalse();
        assertThat(refusals.handles(new IllegalStateException("something else"))).isFalse();
    }

    /**
     * Confirms a duplicate says a value is taken and says nothing else.
     *
     * <p>
     * What the constraint is called names a table and a column, so provoking
     * a duplicate twice would otherwise map the schema out.
     */
    @Test
    void saysAValueIsTakenWithoutSayingWhichConstraintRefused() {
        UniqueConstraintStrategy duplicates = new UniqueConstraintStrategy(failure -> true, wording);
        Throwable refused = new IllegalStateException("duplicate key value violates unique constraint uq_probe");

        assertThat(duplicates.message(refused))
                .isNotBlank()
                .doesNotContain("uq_probe")
                .doesNotContain("unique constraint");
        assertThat(duplicates.details(refused)).isEmpty();
    }

    /**
     * Confirms a failure that carries nothing actionable carries nothing.
     */
    @Test
    void carriesNothingWhenThereIsNothingToActOn() {
        assertThat(new AuthorizationStrategy().details(new AuthorizationException("no"))).isEmpty();
        assertThat(new AuthenticationStrategy().details(new AuthenticationException("no"))).isEmpty();
    }

    /**
     * Confirms a failure that carries something actionable carries it.
     */
    @Test
    void carriesWhatTheClientCanActOn() {
        assertThat(new BadRequestStrategy().details(new BadRequestException("cursor", "no")))
                .containsEntry("field", "cursor");
        assertThat(new ConflictStrategy().details(new ConflictException("email_unique", "no")))
                .containsEntry("constraint", "email_unique");
        assertThat(new RateLimitStrategy(wording)
                .details(new RateLimitExceededException("sign-in", Duration.ofSeconds(30))))
                .containsEntry("retryAfterSeconds", 30L);
    }

    /**
     * Confirms nothing the client is told repeats what was looked up.
     *
     * <p>
     * Neither the value that matched nothing nor the name of the type that
     * was searched: the first answers whether an address is registered, and
     * the second is a class name from inside the server.
     */
    @Test
    void saysSomethingWasMissingWithoutSayingWhatWasSearchedFor() {
        UUID missing = UUID.randomUUID();
        NotFoundStrategy misses = new NotFoundStrategy(wording);

        assertThat(misses.message(new NotFoundException("Member", missing)))
                .isNotBlank()
                .doesNotContain("Member")
                .doesNotContain(missing.toString());
        assertThat(misses.message(new NotFoundException("Member", "email", "ada@example.test")))
                .doesNotContain("ada@example.test")
                .doesNotContain("email");
        assertThat(misses.details(new NotFoundException("Member", missing))).isEmpty();
    }

    /**
     * Confirms a miss written at the call site keeps the words it was given.
     *
     * <p>
     * Nothing structured it, so there is no kind of thing to word. The
     * sentence a slice wrote is the only one there is.
     */
    @Test
    void keepsAMissThatNothingStructured() {
        assertThat(new NotFoundStrategy(wording).message(new NotFoundException("That page no longer exists.")))
                .isEqualTo("That page no longer exists.");
    }

    /**
     * Confirms a kind of thing nobody has worded still reads as something.
     *
     * <p>
     * Each module words its own, so the shared tier knows none of them. A
     * subject it cannot word falls back rather than handing back the name of
     * a class.
     */
    @Test
    void wordsAKindOfThingNoModuleHasNamedYet() {
        String said = new NotFoundStrategy(wording).message(new NotFoundException("Sprocket", 1));

        assertThat(said).isNotBlank().doesNotContain("Sprocket");
    }

    /**
     * Confirms a break the application named itself says no more than any other.
     *
     * <p>
     * Its own message was written for whoever reads the log. A client gets
     * the same sentence it gets for a failure nobody classified, so the two
     * cannot be told apart from outside.
     */
    @Test
    void saysNothingAboutABreakTheApplicationNamedItself() {
        InternalServerStrategy breaks = new InternalServerStrategy(wording);
        Throwable thrown = new InternalServerException(
                "the provider answered 502 for acct_1",
                new IllegalStateException());

        assertThat(breaks.handles(thrown)).isTrue();
        assertThat(breaks.message(thrown)).isNotBlank().doesNotContain("502").doesNotContain("acct_1");
        assertThat(breaks.code()).isEqualTo("InternalServerException");
    }

    /**
     * Confirms a rule nobody has worded still reads as a sentence.
     *
     * <p>
     * The failure carries a code and the line it was built with, and that
     * line names the code and was written for the log. A module words its
     * own codes, so one this tier cannot word falls back rather than
     * handing the log's line to a person.
     */
    @Test
    void wordsARuleRefusalWithoutHandingBackTheLogsLine() {
        String said = new DomainRuleStrategy(wording).message(new DomainRuleException(A_RULE));

        assertThat(said).isNotBlank().doesNotContain(A_RULE).doesNotContain("Domain rule violated");
    }

    /**
     * Confirms the code a client branches on survives whatever the wording does.
     */
    @Test
    void carriesTheRuleCodeWhateverItsWordingTurnsOutToBe() {
        assertThat(new DomainRuleStrategy(wording).details(new DomainRuleException(A_RULE)))
                .containsEntry("rule", A_RULE);
    }

    /**
     * Confirms a module's own wording is what a client reads.
     *
     * <p>
     * This is the half that matters once modules exist: the shared tier
     * words no rule of its own, so the fallback passing proves only that
     * nothing blew up. A module adds a bundle and its sentence is used.
     */
    @Test
    void readsTheSentenceTheRulesOwnModuleWrote() {
        SharedFailureMessage moduleToo = Wording.fromTheBundlesAndAModules();

        assertThat(new DomainRuleStrategy(moduleToo).message(new DomainRuleException(A_RULE)))
                .isEqualTo("That probe rule refused, and said so in its own words.");
    }

    /**
     * Confirms a module's own label for a kind of thing is what a client reads.
     */
    @Test
    void readsTheLabelTheSubjectsOwnModuleWrote() {
        SharedFailureMessage moduleToo = Wording.fromTheBundlesAndAModules();

        assertThat(new NotFoundStrategy(moduleToo).message(new NotFoundException("Sprocket", 1)))
                .contains("the probe's own kind of thing");
    }

    /**
     * Confirms a caller is answered in the language they asked for.
     *
     * <p>
     * The wording is resolved where the failure is rendered, not where it is
     * raised, so a sentence written once is translated once. A key missing
     * from a bundle fails here rather than reaching a client blank.
     */
    @Test
    void answersInTheLanguageTheCallerAskedFor() {
        UniqueConstraintStrategy duplicates = new UniqueConstraintStrategy(failure -> true, wording);
        Throwable refused = new IllegalStateException("refused");

        LocaleContextHolder.setLocale(Locale.FRENCH);
        String french = duplicates.message(refused);

        LocaleContextHolder.setLocale(Locale.ENGLISH);
        String english = duplicates.message(refused);

        assertThat(french).isNotBlank().isNotEqualTo(english);
    }
}
