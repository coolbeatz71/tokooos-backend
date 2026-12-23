-- A table the shared tiers can be proved against before any module owns one.
--
-- It exists only on the test classpath. The columns are the ones every
-- persisted type inherits, plus a label with a unique index so a duplicate
-- can be provoked on purpose.

CREATE TABLE audit_probe (
    id         UUID         NOT NULL,
    label      VARCHAR(64)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    created_by VARCHAR(64),
    updated_at TIMESTAMPTZ  NOT NULL,
    updated_by VARCHAR(64),
    CONSTRAINT pk_audit_probe PRIMARY KEY (id),
    CONSTRAINT uq_audit_probe_label UNIQUE (label)
);
