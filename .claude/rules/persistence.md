---
paths:
  - "src/**/internal/domain/**/*.java"
  - "src/**/internal/infrastructure/**/*.java"
  - "src/**/*Repository*.java"
  - "src/**/*Entity*.java"
---

# Persistence

JPA hides work. Three features of the mapping run invisibly, and code that
forgets them compiles, passes most tests, and serves wrong data.

## The four traps

| Trap | What happens | The defence |
| --- | --- | --- |
| **N+1 queries** | A relation loads lazily once per row in a loop | `@EntityGraph`, a `JOIN FETCH`, or a projection. Then a test asserting the query count |
| **Lazy initialisation outside the transaction** | Touching an unloaded relation after the transaction closed | Fetch what is needed inside the transaction and return a DTO |
| **Open session in view** | Hides N+1 until production | Already disabled in the properties. Never re-enable it |
| **The first-level cache** | A mutated managed entity is flushed with no `save` call | Know it. A change inside a transaction is a write whether or not it was asked for |

Every list endpoint gets a query-count assertion. It is the only test that
catches N+1 before a user does.

## Soft deletion

Deletion is a flag, not a `DELETE`. Hibernate applies the restriction per
entity, so the failure mode is a forgotten annotation on a new entity.

- Every soft-deletable entity carries both its restriction and its delete
  override.
- An ArchUnit test asserts that every entity with the column carries the
  annotation. Without it, the next entity someone adds is the one that
  leaks.
- The restriction cannot be turned off per query. Admin screens that must
  see withdrawn rows use a native query, deliberately, in one place.

## Audit fields

Created and updated timestamps and actors are populated by the auditing
listener. Application code never sets them. A handler assigning
`createdAt` is a defect, not a style choice.

## Time

| Rule | |
| --- | --- |
| Store UTC in `timestamptz` | The only design that survives a server move |
| Inject a `Clock`, never read the wall clock | Otherwise nothing about time is testable |
| Never `java.util.Date` | `Instant`, `LocalDate`, `OffsetDateTime` |

## Where an entity lives

In `internal.domain`, package-private, carrying its mapping annotations.
The domain owns the shape; the mapping declares how that shape is stored.

What stays out of the entity: a Spring type, a provider client, a
repository reference, and any annotation from `infrastructure`.

The repository the application sees is a **port**, naming only the methods
the use cases need. What it offers by identity is declared in `domain`
beside the aggregate; the specification reads and the page are added in
`application`. The Spring Data interface in `infrastructure` extends that
port and has no body. The handler injects the port and never sees a
framework type.

## Schema ownership

One schema per module, and only the owning module writes to it. Another
module needing that data asks through a contract or listens for an event.
It never reads the tables.

No foreign key crosses a schema boundary. A row referencing an account
stores the identifier with no database-level constraint, which is what
keeps a module extractable.

## When JPA is the wrong tool

A ranking query with a weighted ordering, a report, anything where the
generated SQL matters more than the mapping: write the SQL. A hand-written
query that is readable beats a mapping trick that is not.

Entities are never returned from a resolver or a controller. Ever. The DTO
is not ceremony; it is what keeps the lazy relation from being touched
after the transaction closed.
