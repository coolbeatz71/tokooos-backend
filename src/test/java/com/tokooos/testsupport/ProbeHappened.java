package com.tokooos.testsupport;

import java.util.UUID;

/**
 * Something that happened, carrying nothing but a way to tell it apart.
 *
 * @param id what distinguishes this occurrence from another
 */
public record ProbeHappened(UUID id) {
}
