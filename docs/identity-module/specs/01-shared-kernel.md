# Spec 01 — Shared Kernel and Domain Abstractions

## Goal

Build the two innermost tiers of the shared layer: what a domain object
*is*, and how one is *found*. Both are pure: Java plus the persistence
mapping annotations. No Spring, no provider, no module name.

## The two tiers, and why they are two

The reference design splits these into separate compilation units with a
one-way dependency arrow. That split is kept, because the arrow is the
point.

| Package | Holds | May see |
| --- | --- | --- |
| `shared.kernel` | What an entity, an aggregate, a domain event and a rule violation **are** | Nothing |
| `shared.domain` | How a domain object is **found**: the repository port and the specification | `shared.kernel` |

A module's **domain layer depends on `shared.kernel` only**. It must not
acquire the notion of a repository: finding things is the application
layer's concern, and an aggregate that knows how it is fetched has the
dependency pointing the wrong way. Merging the two would put the repository
port in reach of every entity.

```
com.tokooos.shared
├── kernel          this spec, tier one
├── domain          this spec, tier two
├── application     spec 02
├── infrastructure  spec 03
└── presentation    spec 04
```

**The enforcement caveat:** in the reference design these are separate
compilation units, so a violation is a compile error. Here they are
packages in one jar, and any package can see any other. The architecture
tests in spec 11 are the whole of the enforcement, which is why they run in
the build rather than in a suite someone can skip. The folder-by-folder
mapping is in [../01-shared-layer-audit.md](../01-shared-layer-audit.md).

## Entity

The base every persisted type extends.

```java
public abstract class Entity {
    protected UUID id;
    protected Instant createdAt;
    protected String createdBy;
    protected Instant updatedAt;
    protected String updatedBy;
}
```

| Field | Rule |
| --- | --- |
| `id` | A UUID assigned by the application, never by a database sequence. A guessable identifier in a public API is an enumeration path |
| `createdAt`, `updatedAt` | Written by the auditing listener in spec 03. Application code never assigns them |
| `createdBy`, `updatedBy` | Text, not an identifier: a member id, or an `AuditActor` name |

Rules:

- **`equals` and `hashCode` are written by hand, on `id` alone.** Generated
  equality over all fields loads lazy relations and changes across a flush,
  which breaks set membership in the middle of a transaction.
- No Lombok `@Data`, `@EqualsAndHashCode` or `@AllArgsConstructor` on an
  entity. The hook in `.claude/hooks/lint-java.sh` flags all three.
- Identity is the identifier. Two members with the same email are a
  constraint violation, not an equality question.

## AggregateRoot

An entity that owns a consistency boundary and records what happened to it.

```java
public abstract class AggregateRoot extends Entity {
    public List<DomainEvent> domainEvents();   // read-only view
    protected void raise(DomainEvent event);   // only the aggregate itself
    public List<DomainEvent> clearDomainEvents();  // drains and returns, in one call
}
```

Rules:

- **Only an aggregate root has a repository.** Entities inside the boundary
  are reached through their root. In identity that means `UserRole` is
  reached through `User`, never loaded on its own.
- `raise` is protected. Nothing outside the aggregate decides what the
  aggregate did.
- Clearing **returns** what it cleared, in one call, so the publisher
  cannot read and clear in two steps and lose an event raised between them.

## DomainEvent

```java
public interface DomainEvent {
    UUID eventId();
    Instant occurredAt();
}
```

| Member | Purpose |
| --- | --- |
| `eventId` | Assigned at construction. The idempotency key a consumer records |
| `occurredAt` | From the injected clock, never the wall clock |

Rules:

- Named in the past tense for what happened: `MemberRegistered`, not
  `RegisterMemberEvent`.
- Carries identifiers and plain data. **Never an entity**, and never a
  nullable field meaning "not applicable".
- Once another module listens to it, its shape is a published contract:
  fields may be added, never removed or repurposed.

## DomainRuleException and rule codes

A domain rule failure carries a **stable code**, never a message.

```java
public class DomainRuleException extends RuntimeException {
    private final String code;        // "identity.user.email-already-used"
    private final List<Object> args;  // positional values the message needs
}
```

Why the indirection:

- The domain cannot know the caller's language.
- A client needs a value it can branch on, and a message is not one.
- A message that changes must not break a client.

The code resolves to a localised message in `shared.presentation` (spec 04), at
the edge, by request locale.

Rules:

- **Each module declares its own codes.** There is no global catalogue,
  which would be the one file every module edits.
- Codes are dotted and stable: `<module>.<aggregate>.<rule>`. Renaming one
  is a breaking change to clients that branch on it.
- Identity's codes are listed in spec 05.

## Specification

A composable predicate over one aggregate type, so a query rule is written
once and tested on its own.

```java
public interface Specification<T> {
    Predicate toPredicate(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder cb);
    boolean isSatisfiedBy(T candidate);                       // in memory, no database
    default Specification<T> and(Specification<T> other);
    default Specification<T> or(Specification<T> other);
    default Specification<T> not();
}
```

**Both halves are kept**, matching the reference contract, because both are
used: the query form by the repository, and the in-memory evaluation to
assert a rule against an object already in hand without a round trip.

Rules:

- Used by repositories only. A resolver never references a specification.
- Tested **through the repository method that uses it**, never by
  constructing it in an integration test.
- Identity uses them for active sessions by member, expired codes by
  purpose, and member search by status.

## RepositoryPort

Tier two. What every aggregate's repository offers before a module adds its
own methods.

```java
public interface RepositoryPort<T extends AggregateRoot> {
    Optional<T> findById(UUID id);
    T findByIdOrThrow(UUID id);
    boolean existsById(UUID id);
    void existsByIdOrThrow(UUID id);
    T save(T aggregate);
    void delete(T aggregate);
}
```

**What changed from the reference contract, and why.** The reference
carried `Add`, `Update` and `Remove` as *staging* operations and
deliberately excluded commit, because the module's unit of work owned the
commit so one handler could mutate several aggregates and commit once.

Here `@Transactional` on the handler is that boundary, and a managed entity
is flushed whether or not anything asked for it. An `update` method would
be a call that does nothing, which is worse than not having one: it reads
as though it were required.

| Reference | Here | Why |
| --- | --- | --- |
| `AddAsync` | `save` | |
| `Update` | **Gone** | A managed entity is flushed without being told |
| `Remove` | `delete` | |
| Commit, deliberately absent | Still absent | `@Transactional` on the handler owns it |

The `...OrThrow` guards are kept exactly as they are, because they are what
stops a handler throwing inline (ground rules in the index).

## AuditActor

The non-user actors written to `createdBy` and `updatedBy` when there is no
authenticated member.

| Value | Means |
| --- | --- |
| `SYSTEM` | A background job, a seeder or a migration. No request was in flight |
| `ANONYMOUS` | An unauthenticated request. Registration and sign-in both write rows this way |

Two values, not one, because they answer different questions during an
incident: `SYSTEM` says no human was involved, `ANONYMOUS` says a human was
but had not identified themselves yet. Collapsing them loses the
distinction exactly where it matters.

**This is why the two audit columns hold text rather than an identifier.** A
row written by a background job still has an author worth naming, and a null
would collapse both cases into one at the moment somebody is working out
what happened. The reference design reached the same conclusion for the same
reason.

## What is deliberately not here

| Not here | Where it lives |
| --- | --- |
| A module's repository interface | The module's `application` layer, extending `RepositoryPort` and adding only the methods that module needs |
| Value objects such as `Email` | The owning module. `Email` is identity's until a second module needs it |
| Enumerations of roles, statuses, purposes | The owning module |
| A base class carrying business behaviour | Nowhere. Shared code holds no business rule |

## Acceptance

- [ ] Unit tests: specification composition (`and`, `or`, `not`), entity
      equality by identifier across a simulated flush, event identity.
- [ ] Architecture test: nothing under `shared.kernel` or `shared.domain`
      imports `org.springframework`, a provider package, or
      `..infrastructure..`.
- [x] Architecture test: `shared.kernel` imports nothing from
      `shared.domain`. The arrow points one way only.
- [x] Architecture test: no module's `domain` package imports
      `shared.domain`. Finding things is an application concern.
- [x] Architecture test: nothing under `com.tokooos.shared` names a module.

## Definition of done

Ticked **only** by the `code-reviewer` agent, which runs after the code is
written. One box at a time, each from a command it actually ran. A box
ticked from reading rather than running is the failure this section exists
to prevent.

- [ ] Every acceptance item above passes
- [x] `./mvnw verify` green: both suites, nothing skipped
- [x] Architecture gate green, and a deliberate violation still fails it
- [ ] `./scripts/precheck.sh --all` green: format, CRAP, dependencies
- [x] CRAP: no method over threshold in the files this spec touched
- [ ] SonarQube: quality gate passed on new code
- [ ] CodeQL: no new alert on the branch
- [ ] `code-reviewer` findings resolved, or recorded here with the reason
- [ ] The matching line in [00-index.md](00-index.md) ticked

**Verdict:** partial — suites and the architecture gate proven, no event-identity test and no analyser data
