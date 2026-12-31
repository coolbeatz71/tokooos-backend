package com.tokooos.testsupport;

import com.tokooos.shared.application.handler.CommandHandler;
import org.springframework.stereotype.Component;

/**
 * Does nothing, so anything that goes wrong went wrong before it ran.
 *
 * <p>
 * A handler is the only thing validation is applied to, so provoking a real
 * refusal needs one. This one exists for that and holds no behaviour of its
 * own to confuse the result.
 */
@Component
public class ProbeCommandHandler implements CommandHandler<ProbeCommand, String> {

    /**
     * Accepts whatever reached it.
     *
     * @param command the validated input
     * @return the label it was given
     */
    @Override
    public String handle(ProbeCommand command) {
        return command.label();
    }
}
