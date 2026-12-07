-- The event publication registry, which makes a domain event and the state
-- change that caused it commit together.
--
-- The table belongs to no module, so it lives in its own schema rather than
-- in any module's. The shape is the one the framework maps; it is written
-- here because Flyway owns the schema and nothing is created at runtime.

CREATE SCHEMA IF NOT EXISTS events;

CREATE TABLE events.event_publication (
    id                     UUID        NOT NULL,
    listener_id            VARCHAR(512) NOT NULL,
    event_type             VARCHAR(512) NOT NULL,
    serialized_event       TEXT        NOT NULL,
    publication_date       TIMESTAMPTZ NOT NULL,
    completion_date        TIMESTAMPTZ,
    last_resubmission_date TIMESTAMPTZ,
    completion_attempts    INTEGER     NOT NULL DEFAULT 0,
    status                 VARCHAR(32) NOT NULL DEFAULT 'PUBLISHED',

    CONSTRAINT pk_event_publication PRIMARY KEY (id),
    CONSTRAINT ck_event_publication_status CHECK (
        status IN ('PUBLISHED', 'PROCESSING', 'COMPLETED', 'FAILED', 'RESUBMITTED', 'ABANDONED')
    )
);

-- The dispatcher asks for incomplete publications, oldest first, on every
-- run. Without this index that question is a sequential scan over every
-- event the system has ever published.
CREATE INDEX ix_event_publication_incomplete
    ON events.event_publication (publication_date)
    WHERE completion_date IS NULL;

CREATE INDEX ix_event_publication_listener
    ON events.event_publication (listener_id, serialized_event);
