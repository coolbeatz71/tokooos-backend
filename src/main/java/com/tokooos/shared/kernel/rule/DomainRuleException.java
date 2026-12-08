package com.tokooos.shared.kernel.rule;

import java.util.List;

/**
 * Raised when a domain rule refuses an operation.
 *
 * <p>
 * Carries a stable, language-free code rather than a message. The domain cannot
 * know the caller's language, a client needs a value it can branch on, and a
 * message that changes must not break a client. The edge resolves the code to a
 * localised message.
 */
public class DomainRuleException extends RuntimeException {

    /**
     * The dotted, stable identifier of the rule that refused the operation.
     */
    private final String code;

    /**
     * Positional context for the message, in the order the code documents.
     */
    private final List<String> arguments;

    /**
     * Creates the failure for a rule that refused an operation.
     *
     * @param code the stable identifier of the rule
     * @param arguments positional context, in the order the code documents
     */
    public DomainRuleException(String code, String... arguments) {
        super("Domain rule violated: " + code + ".");
        this.code = code;
        this.arguments = List.of(arguments);
    }

    /**
     * Returns the stable identifier the client branches on.
     *
     * @return the rule code
     */
    public String code() {
        return code;
    }

    /**
     * Returns the values the resolved message needs.
     *
     * @return the positional context, never null
     */
    public List<String> arguments() {
        return arguments;
    }
}
