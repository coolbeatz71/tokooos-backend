package com.tokooos.shared.kernel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tokooos.shared.kernel.rule.DomainRuleException;
import org.junit.jupiter.api.Test;

/**
 * Covers what a rule failure carries to the edge.
 *
 * <p>
 * The code is the contract a client branches on, so it must survive intact and
 * the arguments must stay in the order the code documents.
 */
class DomainRuleExceptionTest {

    /**
     * Confirms the code and its context are carried unchanged.
     */
    @Test
    void carriesTheCodeAndItsContext() {
        DomainRuleException failure = new DomainRuleException("identity.user.email-already-used", "a@b.test");

        assertThat(failure.code()).isEqualTo("identity.user.email-already-used");
        assertThat(failure.arguments()).containsExactly("a@b.test");
    }

    /**
     * Confirms a rule with no context still carries its code.
     */
    @Test
    void acceptsARuleThatNeedsNoContext() {
        assertThat(new DomainRuleException("identity.session.revoked").arguments()).isEmpty();
    }

    /**
     * Confirms the context cannot be changed after the failure is raised.
     */
    @Test
    void refusesToLetTheContextBeChanged() {
        DomainRuleException failure = new DomainRuleException("identity.otp.expired", "60");

        assertThatThrownBy(() -> failure.arguments().add("90")).isInstanceOf(UnsupportedOperationException.class);
    }
}
