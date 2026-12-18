package com.tokooos.shared.application.handler;

/**
 * The input of a write, named for the intent rather than the shape.
 *
 * <p>
 * A command is a record: immutable, equal by value, and carrying only what the
 * use case needs. The marker exists so an aspect has a pointcut and a reader
 * can see which side of the read and write split a class sits on.
 */
public interface Command {
}
