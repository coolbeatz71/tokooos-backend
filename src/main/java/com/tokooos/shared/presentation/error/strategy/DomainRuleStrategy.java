package com.tokooos.shared.presentation.error.strategy;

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
