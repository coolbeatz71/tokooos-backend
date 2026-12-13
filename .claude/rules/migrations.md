---
paths:
  - "src/main/resources/db/migration/**"
---

# Migrations

Flyway owns the schema. Hibernate validates against it and creates nothing.

| Rule | Why |
| --- | --- |
| Forward only | A rollback is a new migration, never an edit to one that ran |
| Never edit an applied file | The checksum fails and every environment stops |
| One concern per file | A failed migration is easier to read and to follow |
| Reviewed like code | It is the hardest change in the system to undo |
| Reference data lives here | Roles and permissions are versioned, not seeded by a script someone remembers |

Naming: `V<n>__<verb>_<subject>.sql`, lowercase, underscores.
`V7__add_poll_votes_table.sql`.

## Schema per module

Each module owns one schema and is the only writer. A migration touching
two schemas is a sign the change belongs in two migrations, or that a
boundary is wrong.

No foreign key crosses a schema boundary.

## Breaking changes expand and contract

A column rename is three releases, never one:

1. Add the new column, write both, read the old.
2. Backfill, then read the new.
3. Drop the old, once no running version reads it.

A migration that drops a column the currently running version still reads
makes rollback impossible, which removes the only recovery the deployment
has.

## Columns

| Rule | |
| --- | --- |
| Timestamps are `timestamptz`, stored UTC | Survives a server move |
| Identifiers are UUID | No guessable sequence in a public API |
| Soft-delete flag plus audit columns on anything the product withdraws | The entity mapping assumes they exist |
| Index what is actually queried, including the sort column of a cursor | A keyset page without its index is a sequential scan |
