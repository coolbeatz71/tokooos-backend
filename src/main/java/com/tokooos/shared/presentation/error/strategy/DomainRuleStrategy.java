package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.application.failure.message.SharedFailureMessage;
import com.tokooos.shared.kernel.rule.DomainRuleException;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Speaks for a rule in the domain that refused.
 *
 * <p>
 * The rule's own code is carried, because it is stable where the wording
 * is not, and a client needs to tell one refusal from another.
 */
@Component
public class DomainRuleStrategy implements FailureStrategy {

    /**
     * What a person reads, in the language they asked for.
     */
    private final SharedFailureMessage wording;

    /**
     * Creates the strategy over the wording it hands out.
     *
     * @param wording what a person reads
     */
    public DomainRuleStrategy(SharedFailureMessage wording) {
        this.wording = wording;
    }

    /**
     * Returns the failure this strategy speaks for.
     *
     * @return the rule refusing
     */
    @Override
    public Class<? extends Throwable> failure() {
        return DomainRuleException.class;
    }

    /**
     * Returns how the framework reports this kind of failure.
     *
     * @return BAD_REQUEST
     */
    @Override
    public ErrorType classification() {
        return ErrorType.BAD_REQUEST;
    }

    /**
     * Returns what a person reads, which the rule's own module words.
     *
     * <p>
     * The failure's own message names the code and is written for whoever
     * reads the log. A client reads the sentence and branches on the code
     * carried beside it, so the wording stays free to improve.
     *
     * @param thrown the failure that reached the edge
     * @return the rule's sentence in the caller's language
     */
    @Override
    public String message(Throwable thrown) {
        DomainRuleException refused = (DomainRuleException) thrown;

        return wording.rule(refused.code(), refused.arguments());
    }

    /**
     * Returns what this failure carries beyond the three every error has.
     *
     * @param thrown the failure that reached the edge
     * @return the rule that refused
     */
    @Override
    public Map<String, Object> details(Throwable thrown) {
        return Map.of("rule", ((DomainRuleException) thrown).code());
    }
}
