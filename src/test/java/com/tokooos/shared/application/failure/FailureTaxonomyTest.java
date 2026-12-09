package com.tokooos.shared.application.failure;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Holds every failure to what the edge needs in order to render it.
 *
 * <p>
 * One test over the whole taxonomy rather than one per type, because the rules
 * are the same for all of them and a per type copy drifts. A new failure is
 * added to the source method below, and these rules then apply to it.
 */
class FailureTaxonomyTest {

    /**
     * Every failure the edge maps, one instance of each.
     *
     * @return the failures to hold to the rules below
     */
    static Stream<RuntimeException> everyFailure() {
        return Stream
                .of(new AuthenticationException("Those details do not match."),
                        new AuthorizationException("Editors only."),
                        new BadRequestException("cursor", "That page marker cannot be read."),
                        new ConflictException("email_unique", "That address is already in use."),
                        new NotFoundException("That page no longer exists."),
                        new NotFoundException("Member", UUID.randomUUID()),
                        new NotFoundException("Member", "email", "ada@example.test"),
                        new RateLimitExceededException("sign-in", Duration.ofSeconds(30)));
    }

    /**
     * Confirms a failure always arrives with something a person can read.
     *
     * <p>
     * A constructor that forgets to pass the message up renders as a null
     * detail on the response, which reaches a client as an error with no
     * explanation and no way to act on it.
     *
     * @param failure the failure under test
     */
    @ParameterizedTest
    @MethodSource("everyFailure")
    void carriesSomethingAPersonCanRead(RuntimeException failure) {
        assertThat(failure.getMessage()).isNotBlank();
    }

    /**
     * Confirms no message hands a client the shape of the code behind it.
     *
     * <p>
     * A message built from a fully qualified type or a package name tells a
     * reader how the server is laid out. The nearest real way in is a message
     * composed with a type's full name instead of its short one.
     *
     * @param failure the failure under test
     */
    @ParameterizedTest
    @MethodSource("everyFailure")
    void describesTheProblemWithoutDescribingTheCode(RuntimeException failure) {
        assertThat(failure.getMessage())
                .doesNotContain("com.tokooos")
                .doesNotContain("java.")
                .doesNotContain("Exception");
    }

    /**
     * Confirms a failure travels without any slice having to declare it.
     *
     * <p>
     * A checked failure would force a throws clause onto every handler between
     * the throw and the edge, and the first person to find that tedious catches
     * and swallows it.
     *
     * @param failure the failure under test
     */
    @ParameterizedTest
    @MethodSource("everyFailure")
    void travelsWithoutBeingDeclared(RuntimeException failure) {
        assertThat(failure).isInstanceOf(RuntimeException.class);
    }
}
