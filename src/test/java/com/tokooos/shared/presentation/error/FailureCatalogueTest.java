package com.tokooos.shared.presentation.error;

import static org.assertj.core.api.Assertions.assertThat;

import com.tokooos.shared.application.failure.InternalServerException;
import com.tokooos.shared.application.failure.NotFoundException;
import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import com.tokooos.shared.presentation.error.strategy.NotFoundStrategy;
import com.tokooos.testsupport.Wording;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.execution.ErrorType;

/**
 * Covers what happens to a failure nobody claimed.
 *
 * <p>
 * The claimed ones are proved against a running endpoint, where a client can
 * be seen receiving them. This covers the half that cannot be seen there:
 * what is deliberately thrown away before anything is sent.
 */
class FailureCatalogueTest {

    /**
     * What a person reads, read from the bundles the application ships.
     */
    private final SharedFailureMessage wording = Wording.fromTheBundles();

    /**
     * The catalogue under test, holding the one strategy these tests need.
     */
    private final FailureCatalogue catalogue = new FailureCatalogue(List.of(new NotFoundStrategy(wording)), wording);

    /**
     * Confirms a claimed failure keeps its own name and the strategy's words.
     */
    @Test
    void keepsTheNameOfAFailureThatWasClaimedAndTheWordsItsStrategyChose() {
        UUID missing = UUID.randomUUID();
        ClientFailure described = catalogue.describe(new NotFoundException("Member", missing));

        assertThat(described.code()).isEqualTo("NotFoundException");
        assertThat(described.classification()).isEqualTo(ErrorType.NOT_FOUND);
        assertThat(described.message()).isNotBlank().doesNotContain(missing.toString());
    }

    /**
     * Confirms what was searched on never reaches the client.
     *
     * <p>
     * An error repeating the address somebody searched for answers whether
     * that address is registered. Asking twice then tells a stranger which
     * of two people has an account.
     */
    @Test
    void neverRepeatsTheValueThatMatchedNothing() {
        ClientFailure described = catalogue.describe(new NotFoundException("Member", "email", "ada@example.test"));

        assertThat(described.message()).doesNotContain("ada@example.test").doesNotContain("email");
        assertThat(described.details()).isEmpty();
    }

    /**
     * Confirms a failure nobody claimed reports one fixed name.
     *
     * <p>
     * The name of whatever broke is a piece of the inside of the server. If
     * it reached a client, the set of class names in use would be readable
     * from outside by provoking failures one at a time.
     */
    @Test
    void reportsOneNameForEverythingNobodyClaimed() {
        ClientFailure described = catalogue.describe(new IllegalStateException("column members.secret does not exist"));

        assertThat(described.code()).isEqualTo(InternalServerException.class.getSimpleName());
        assertThat(described.classification()).isEqualTo(ErrorType.INTERNAL_ERROR);
    }

    /**
     * Confirms the cause's own message never reaches the client.
     *
     * <p>
     * It was written for whoever reads the log, and it tends to name a
     * class, a column or a constraint.
     */
    @Test
    void throwsAwayTheMessageOfAFailureNobodyClaimed() {
        ClientFailure described = catalogue.describe(new IllegalStateException("column members.secret does not exist"));

        assertThat(described.message()).doesNotContain("members.secret").doesNotContain("column");
        assertThat(described.details()).isEmpty();
    }

    /**
     * Confirms a failure is described by the first strategy that claims it.
     */
    @Test
    void letsTheFirstStrategyThatClaimsItDecide() {
        FailureCatalogue contested = new FailureCatalogue(List.of(claiming("First"), claiming("Second")), wording);

        assertThat(contested.describe(new IllegalStateException("anything")).code()).isEqualTo("First");
    }

    /**
     * Builds a strategy that claims everything under a given name.
     *
     * @param name what it reports as the code
     * @return the strategy
     */
    private static FailureStrategy claiming(String name) {
        return new FailureStrategy() {

            @Override
            public Class<? extends Throwable> failure() {
                return Throwable.class;
            }

            @Override
            public ErrorType classification() {
                return ErrorType.BAD_REQUEST;
            }

            @Override
            public String code() {
                return name;
            }

            @Override
            public Map<String, Object> details(Throwable thrown) {
                return Map.of();
            }
        };
    }
}
