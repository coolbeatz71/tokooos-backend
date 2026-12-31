package com.tokooos.testsupport;

import com.tokooos.shared.kernel.AggregateRoot;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import java.util.UUID;

/**
 * A persisted type that exists only to prove the shared persistence tier.
 *
 * <p>
 * It carries nothing of its own beyond a label, so a test that fails here has
 * failed on the inherited behaviour rather than on anything this type does.
 */
@jakarta.persistence.Entity
@Table(name = "audit_probe", schema = "public")
public class AuditProbe extends AggregateRoot {

    /**
     * A value with a unique index, so a duplicate can be provoked on purpose.
     */
    @Column(nullable = false, length = 64)
    private String label;

    /**
     * Required by the persistence provider.
     */
    protected AuditProbe() {
    }

    /**
     * Creates a probe with an identity and a label.
     *
     * @param id the identity to carry
     * @param label the value under the unique index
     */
    public AuditProbe(UUID id, String label) {
        this.id = id;
        this.label = label;
    }

    /**
     * Returns the label.
     *
     * @return the value under the unique index
     */
    public String label() {
        return label;
    }

    /**
     * Changes the label, so an update can be provoked.
     *
     * @param replacement the new value
     */
    public void relabel(String replacement) {
        this.label = replacement;
    }
}
