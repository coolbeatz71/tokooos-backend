# Spec 03 — Shared Infrastructure

## Goal

Satisfy the application layer's ports without any of it being visible to a
handler. Nothing in this spec is imported by `application`, `domain` or
`kernel`.

Tier four. This is where the driver, the cache client and the scheduler
live, and it is the only shared tier allowed to name one.

## The repository pattern — and why there is no adapter to write

Strict Clean Architecture forbids the application layer from seeing Spring
Data. Satisfying that with a hand-written adapter per aggregate costs a
class of pure delegation each and buys nothing.

Instead, the Spring Data interface **extends the port**:

```java
// application/port/MemberRepository.java  — no framework types
public interface MemberRepository {
    Optional<User> findByEmail(Email email);
    boolean existsByEmail(Email email);
    User findByIdOrThrow(UUID id);
}

// infrastructure/persistence/JpaMemberRepository.java — package-private, no body
interface JpaMemberRepository extends MemberRepository, JpaRepository<User, UUID> {
    // Spring Data derives findByEmail and existsByEmail from the names.
}
```

| Property | How it holds |
| --- | --- |
| Dependency inversion | The handler injects `MemberRepository` and never sees a framework type |
| Interface segregation | The port declares three methods, not the thirty `JpaRepository` inherits |
| No delegation code | The adapter is an interface with no body. Nothing to write, nothing to test |

`SharedRepository` provides what every module repeats: find-or-throw
guards, specification execution, and cursor paging over a specification.

## Auditing

A listener populates `createdAt`, `createdBy`, `updatedAt`, `updatedBy`
from the clock and the `CurrentActor` port. Application code never assigns
them; a handler that does is a defect.

Because the actor comes through the same port the application uses, a
scheduled job records `SYSTEM` rather than a null nobody can interpret. The
listener resolves it in one place, in this order:

| Condition | Written |
| --- | --- |
| A member is signed in | That member's identifier |
| No member, but a request is in flight | `ANONYMOUS` |
| No request at all | `SYSTEM` |

The middle row is what `hasRequestContext` on the actor port exists for.
Without it the first and third rows are indistinguishable, because neither
has a member.

## Soft deletion

Rows the product withdraws rather than destroys carry a flag and a filter.

| Rule | Note |
| --- | --- |
| The restriction is declared per entity | Hibernate has no global filter. The failure mode is a forgotten annotation on a new entity |
| An architecture test asserts every entity with the column carries it | Without the test, the next entity added is the one that leaks |
| The filter cannot be bypassed per query | A staff screen that must see withdrawn rows uses a native query, in one place, deliberately |

**Identity uses this for roles and permissions only.** An account is
*deactivated*, not soft-deleted: deactivation is a state the domain reasons
about, with its own events and its own transitions. Collapsing it into a
deleted flag would lose the difference between a member who left and a
member who never existed, and would hide deactivated accounts from the
admin screens that must see them.

## Event publication, through Spring Modulith

The mechanism that makes an event and its state change atomic. **This is
not written here.** Spring Modulith's event publication registry provides
it, and the reference design's outbox entity, processed-event store and
replay job are all deleted.

| Step | Who does it |
| --- | --- |
| The aggregate raises the event | The domain, during the handler's transaction |
| The event is recorded as an incomplete publication, per listener | Modulith, in the same transaction |
| The listener runs after the commit | Modulith, through `@ApplicationModuleListener` |
| The publication is marked complete when the listener returns | Modulith, inside the listener's own transaction |
| An incomplete publication is resubmitted | Modulith, on restart or on a schedule |

`@ApplicationModuleListener` is `@TransactionalEventListener` plus
`@Async` plus `@Transactional` in one annotation: it runs after the
publishing transaction commits, in its own transaction, asynchronously.

| What we still own | Why |
| --- | --- |
| **Idempotency in every listener** | Completion is recorded after the listener returns, so a crash between the two means the listener runs twice. At-least-once is still the contract |
| The registry's table, as a Flyway migration | Flyway owns the schema (spec 10). Modulith ships the schema; it is copied into a versioned migration, not created at runtime |
| Alerting on incomplete publications | The count and the age of the oldest are the two metrics that say whether events are flowing. Both alert |

Two properties of the 2.2.0 registry worth designing against:

- **Completion happens within the listener's transaction**, so a listener
  that fails does not mark itself done.
- **Failed and abandoned publications are distinguishable**, so a
  permanently poisoned event can be separated from one still retrying.

Identity's 13 events (spec 05) all flow this way. `MemberRegistered` is the
one with a cross-module consumer on day one, and it is the test case in
spec 11.

## Unique constraint translation

A database unique violation is recognised here and named here; it is turned
into a `ConflictException` at the edge, in spec 04.

The split is forced by when the failure happens. The provider does not
refuse a duplicate when the repository is called; it refuses at flush, which
is after the handler has returned. Catching it in the repository would mean
flushing on every write to make it surface early, which costs a round trip
per save to catch a case that is rare. The reference design reaches the same
place from the other direction: its detector is a port and the mapping to a
response lives in its exception strategies.

So this tier owns a `UniqueConstraintDetector`: whether a failure was a
duplicate, and which constraint refused. The name matters because it is what
lets a caller be told which value to change rather than that something was
taken.

Identity needs three: the normalised email, the session token hash, and the
role name.

## Cache

Two levels behind one port: in-process first, shared second.

| Level | Holds | Note |
| --- | --- | --- |
| In-process | Hot, small, short-lived | Fast, and wrong across instances unless invalidated |
| Shared | Everything cached | The level that makes instances agree |

An invalidation message on the shared level evicts the in-process copy on
every instance. **Without it, a role revocation takes effect on one
instance and not the others**, which is the worst failure in this spec
because it looks like it worked.

**Identity caches exactly two things**: the permission set for a role, and
the token signing keys. Both are read on nearly every request and change
rarely. Nothing else is cached until a measurement says otherwise.

## Scheduled jobs

A job is a bean with a scheduled method and `@Transactional` on it. There
is no scope to create and nothing to dispose.

| Rule | Why |
| --- | --- |
| Schedules are expressed in UTC | A job scheduled in a local zone moves twice a year and the failure is seasonal |
| Collaborators are held as singletons | They are stateless, so there is nothing per-run to build |
| A multi-instance job takes a database lock | An in-process lock on a multi-instance deployment is not a lock |

Identity needs two: expired session reaping and expired one-time-code
reaping. Event dispatch is not among them: Modulith's registry owns
resubmission.

## The JPA traps this spec must not fall into

| Trap | Defence |
| --- | --- |
| N+1 | An entity graph, a join fetch or a projection, then a query-count assertion on every list |
| Lazy initialisation outside the transaction | Fetch inside the transaction and return a result object. **Never return an entity from a resolver** |
| Open session in view | Already disabled in `application.properties`. Never re-enable it |
| The first-level cache | A mutated managed entity is flushed with no `save` call. Know it, or expect mystery writes |

## Acceptance

- [x] Integration test: a row written through a repository comes back with
      audit columns the test never set.
- [ ] Integration test: a committed event leaves exactly one publication per
      listener and is completed; an abandoned transaction leaves none. Proved
      against a listener that exists only for the test, because what is under
      test is the registry and the migration behind it, not what any
      particular listener decides. Identity's own events are spec 05.
- [ ] Integration test: a duplicate is recognised as a unique violation and
      the constraint that refused is named.

Two items that used to sit here have moved, and the reasons are recorded so
the move is deliberate rather than quiet:

| Was | Now | Why |
| --- | --- | --- |
| The same event delivered twice is acted on once | Spec 11 | Idempotency is a property of each listener, not of the registry. There is nothing in this tier to make idempotent |
| A duplicate email surfaces as `ConflictException` | Spec 04 | This tier recognises and names the violation; turning it into a failure a client reads happens at the edge, for the reason given above |
- [x] Architecture test: every entity with a soft-delete column carries its
      restriction annotation.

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

**Verdict:** partial — tests, the proven architecture gate and CRAP are green, but the event-publication and `ConflictException` acceptance items have no test, and Sonar, CodeQL and the dependency scan produced no data for this branch.
