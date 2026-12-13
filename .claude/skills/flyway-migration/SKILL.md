---
name: flyway-migration
description: Write a Flyway migration for this backend. Use when adding or changing a table, column, index, constraint, or reference data, or when a schema change is needed for a new entity or module.
---

# Writing a migration

Flyway owns the schema. Hibernate validates against it and creates
nothing, so an entity without a migration fails at startup, not at first
use.

## Before writing the file

Answer three questions:

1. **Which module owns this schema?** One schema per module, one writer.
   If the change touches two schemas, it is two migrations, or a boundary
   is wrong.
2. **Is it breaking?** A dropped or narrowed column breaks the version
   currently running during a rolling deploy. If so, use expand and
   contract below.
3. **Is it reference data?** Roles, permissions and content kinds belong
   in a migration, versioned. Anything needing application logic belongs
   in a startup runner guarded by profile.

## The file

Place it in `src/main/resources/db/migration`.

Name it `V<n>__<verb>_<subject>.sql`, lowercase with underscores. Pick `n`
by looking at the highest existing number, not by guessing.

| Rule | |
| --- | --- |
| One concern per file | A failed migration is then readable |
| Never edit an applied file | The checksum fails and every environment stops |
| No foreign key crossing a schema | It is what keeps a module extractable |
| `timestamptz` for every timestamp, stored UTC | Survives a server move |
| UUID identifiers | No guessable sequence in a public API |
| Index the cursor sort column | A keyset page without its index is a sequential scan |

If the table holds content the product withdraws rather than destroys,
include the soft-delete flag and the audit columns, because the entity
mapping assumes both exist.

## Expand and contract

A rename or a narrowing is three releases:

1. Add the new column. Write both. Read the old.
2. Backfill. Switch reads to the new column.
3. Drop the old, once no running version reads it.

Dropping in one step makes rollback impossible, which removes the only
recovery a deployment has.

## After writing

1. Run the application's migration path and confirm it applies cleanly.
2. Confirm the entity mapping validates against it. A validation failure
   at startup means the mapping and the migration disagree, and the
   migration is the record.
3. Say what you actually ran. A migration that was written but not applied
   is not verified.
