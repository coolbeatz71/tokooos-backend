package com.tokooos.shared.presentation.error.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.shared.application.failure.AuthenticationException;
import com.tokooos.shared.application.failure.AuthorizationException;
import com.tokooos.shared.application.failure.BadRequestException;
import com.tokooos.shared.application.failure.ConflictException;
import com.tokooos.shared.application.failure.NotFoundException;
import com.tokooos.shared.application.failure.RateLimitExceededException;
import com.tokooos.shared.kernel.rule.DomainRuleException;
import com.tokooos.shared.presentation.error.FailureStrategy;
import com.tokooos.testsupport.AuditProbe;
import com.tokooos.testsupport.AuditProbeRepository;
import com.tokooos.testsupport.IntegrationTestBase;
import jakarta.validation.ConstraintViolationException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Asks the running application which strategies it has and what they claim.
 *
 * <p>
 * The set is taken from the container rather than written out, because a
 * strategy somebody adds and forgets to list would inherit none of these
 * rules and nothing would say so.
 */
class FailureStrategyRegistryIT extends IntegrationTestBase {

    /**
     * Every strategy the application actually registered.
     */
    @Autowired
    private List<FailureStrategy> strategies;

    /**
     * Provokes a refusal from the database rather than describing one.
     */
    @Autowired
    private AuditProbeRepository probes;

    /**
     * Confirms exactly one strategy claims each failure that can reach the edge.
     *
     * <p>
     * They are asked in turn and the first to claim decides, so two claiming
     * the same failure would make which of them answers depend on the order
     * the container happened to register them in.
     *
     * <p>
     * The last two are the ones that matter: both decide by inspecting the
     * failure rather than by its type, so both can widen without the compiler
     * noticing.
     */
    @Test
    void leavesExactlyOneStrategyToClaimEachFailure() {
        List<Throwable> everyFailure = List
                .of(new NotFoundException("Member", "id", 1),
                        new ConflictException("email_unique", "taken"),
                        new BadRequestException("cursor", "unreadable"),
                        new AuthenticationException("no"),
                        new AuthorizationException("no"),
                        new RateLimitExceededException("sign-in", Duration.ofSeconds(30)),
                        new DomainRuleException("example.rule.refused"),
                        new ConstraintViolationException(Set.of()),
                        duplicate());

        for (Throwable thrown : everyFailure) {
            assertThat(strategies.stream().filter(strategy -> strategy.handles(thrown)).count())
                    .describedAs("strategies claiming %s", thrown.getClass().getSimpleName())
                    .isEqualTo(1);
        }
    }

    /**
     * Confirms nothing the application cannot classify is claimed by accident.
     *
     * <p>
     * A failure nobody wrote a strategy for has to fall through to the one
     * name every unclassified failure reports. Claimed by accident, it
     * reaches the client under a name that describes something else.
     */
    @Test
    void claimsNothingItHasNoStrategyFor() {
        assertThat(strategies.stream().filter(strategy -> strategy.handles(new IllegalStateException("inside"))))
                .isEmpty();
    }

    /**
     * Confirms every registered strategy says how it should be reported.
     */
    @Test
    void registersNoStrategyThatCannotBeRendered() {
        assertThat(strategies).isNotEmpty().allSatisfy(strategy -> {
            assertThat(strategy.classification()).isNotNull();
            assertThat(strategy.code()).isNotBlank();
        });
    }

    /**
     * Writes the same label twice and returns what the database refused with.
     *
     * @return the failure raised by the second write
     */
    private Throwable duplicate() {
        String taken = UUID.randomUUID().toString();

        probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), taken));

        try {
            probes.saveAndFlush(new AuditProbe(UUID.randomUUID(), taken));
        } catch (RuntimeException refused) {
            return refused;
        }

        throw new AssertionError("The database accepted a label it holds a unique index on.");
    }
}
