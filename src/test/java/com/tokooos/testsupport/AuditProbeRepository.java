package com.tokooos.testsupport;

import com.tokooos.shared.application.port.SharedRepository;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reaches the probe table the way a module's repository would.
 *
 * <p>
 * Extends both sides on purpose: the port the application would inject, and
 * the provider interface that satisfies it. That pairing is the pattern every
 * module repeats, so proving it here proves it for all of them.
 */
public interface AuditProbeRepository extends SharedRepository<AuditProbe, UUID>, JpaRepository<AuditProbe, UUID> {
}
