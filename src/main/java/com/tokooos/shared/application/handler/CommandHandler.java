package com.tokooos.shared.application.handler;

/**
 * Performs one write, and nothing else.
 *
 * <p>
 * One public method on purpose: a second means two use cases, which belong in
 * two slices. The implementation carries the transaction boundary, because the
 * handler is the entry point a resolver calls directly.
 *
 * @param <C> the command this handler accepts
 * @param <R> what the caller receives, owned by the slice and never an entity
 */
public interface CommandHandler<C extends Command, R> {

    /**
     * Performs the write the command asks for.
     *
     * @param command the validated input
     * @return the result the slice declares
     */
    R handle(C command);
}
