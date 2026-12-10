package com.tokooos.testsupport;

import com.tokooos.shared.application.handler.Command;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A command with something to get wrong, so a refusal can be provoked.
 *
 * @param label a value the validator insists on
 */
public record ProbeCommand(@NotBlank @Size(min = 3) String label) implements Command {
}
