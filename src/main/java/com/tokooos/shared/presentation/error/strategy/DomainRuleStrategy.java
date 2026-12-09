package com.tokooos.shared.presentation.error.strategy;

import com.tokooos.shared.kernel.rule.DomainRuleException;
import com.tokooos.shared.presentation.error.ErrorCode;
import com.tokooos.shared.presentation.error.FailureStrategy;
import java.util.Map;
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
     * Reports whether this strategy speaks for a failure.
     *
     * @param failure the failure that reached the edge
     * @return true when it is a rule refusing
     */
    @Override
    public boolean handles(Throwable failure) {
        return failure instanceof DomainRuleException;
    }

    /**
     * Returns the code a client branches on.
     *
     * @return RULE_VIOLATION
     */
    @Override
    public ErrorCode code() {
        return ErrorCode.RULE_VIOLATION;
    }

    /**
     * Returns what this failure carries beyond the four every error has.
     *
     * @param failure the failure that reached the edge
     * @return the rule that refused
     */
    @Override
    public Map<String, Object> details(Throwable failure) {
        return Map.of("rule", ((DomainRuleException) failure).code());
    }
}
