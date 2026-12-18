package com.tokooos.shared.application.handler;

/**
 * The input of a read, named for the question it asks.
 *
 * <p>
 * Separate from a command so the aspects, the transaction mode and the reader
 * can all tell a read from a write without opening the handler.
 */
public interface Query {
}
