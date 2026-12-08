# Spec 02 — Shared Application

## Goal

Define what every slice needs in order to be a slice: a handler contract,
a failure taxonomy, paging, the current actor, and the clock.

This is tier three of the five in [../01-shared-layer-audit.md](../01-shared-layer-audit.md).
It sees `shared.kernel` and `shared.domain`, and depends on abstraction
libraries only: no driver, no cache client, no scheduler. The moment a
provider appears here, the tier below it has leaked upward.

## Handler contracts — and why there is no dispatcher

```java
public interface Command {}
public interface Query {}

public interface CommandHandler<C extends Command, R> { R handle(C command); }
public interface QueryHandler<Q extends Query, R> { R handle(Q query); }
```

A resolver injects the handler for its slice and calls it directly.

The reference design routes every request through a dispatcher so that
decorators can wrap it: logging, validation, caching, rate limiting. Spring
intercepts without that indirection, so a dispatcher here would buy nothing
and cost a lookup, a registration and a layer of stack trace.

The interfaces still exist for two reasons: an aspect needs a pointcut, and
a reader needs to see at a glance which side of CQRS a class is on.

Rules:

- A command is named for the intent, not the shape: `RegisterMember`, not
  `UserCreateRequest`.
- A handler has one public method. A second method means two use cases.
- A command handler is `@Transactional`; a query handler is read-only.
- **A handler returns a result the slice owns, never an entity.** See the
  lazy-loading trap in spec 03.

## Cross-cutting concerns

Applied by aspects over the handler interfaces. A handler is unaware of all
four, which is the point: each aspect is tested in isolation and the
handler stays about its one job.

| Concern | Applies to | Behaviour |
| --- | --- | --- |
| Validation | Every handler | The command is validated before the handler runs. A failure never reaches business code |
| Logging | Every handler | Name, duration, outcome. **Never the arguments** — in identity they carry passwords and codes |
| Caching | Handlers marked cacheable | A query declares its key and lifetime. Nothing is cached by default |
| Rate limiting | Handlers marked rate limited | By account where there is one, by address where there is not |

The logging rule is a security requirement, not a preference. A sign-in
command logged with its arguments puts a password in a retained log.

## Failure taxonomy

A thrown failure carries meaning the edge can map, so a handler never
constructs a response.

| Failure | Means | Maps to (spec 04) |
| --- | --- | --- |
| `NotFoundException` | The thing addressed does not exist | `NOT_FOUND` |
| `ConflictException` | The state does not allow this now | `CONFLICT` |
| `BadRequestException` | The input is wrong beyond what validation expresses | `BAD_REQUEST` |
| `AuthenticationException` | Not signed in, or the credential is not valid | `UNAUTHENTICATED` |
| `AuthorizationException` | Signed in, not allowed | `FORBIDDEN` |
| `RateLimitExceededException` | Too many attempts | `RATE_LIMITED` |
| `DomainRuleException` | A rule in the domain said no | `RULE_VIOLATION`, carrying the code |

Rules:

- **A handler never throws inline.** The repository exposes an `...OrThrow`
  guard, or a message factory owns the throw, so the code and its message
  live in one place.
- **Nothing above the domain invents a rule failure.** A handler throwing
  `DomainRuleException` is a rule written in the wrong layer; it belongs on
  the aggregate.
- **A failure's message is written by its constructor, not at the call
  site.** `NotFoundException` takes the subject and the key and words the
  message itself, so the same miss reads the same way everywhere. A message
  composed by each caller drifts, and the drift is invisible until a client
  matches on it.

## Paging

Two shapes, because the two surfaces genuinely differ.

| Shape | For | Carries |
| --- | --- | --- |
| `CursorPage<T>` | Everything a member sees | `items`, `endCursor`, `hasNext`. No total |
| `OffsetPage<T>` | Staff tables only | `items`, `page`, `size`, `total` |

Rules:

- A member-facing list grows at the head, where an offset duplicates and
  skips rows. A staff table shows "page 3 of 40" and needs the count it
  costs.
- **The cursor always tie-breaks on the identifier.** Rows with equal sort
  keys otherwise repeat or vanish between pages.
- The cursor is **opaque, not authenticated**. A forged one moves a reader
  to another position in a list they already see, so it is refused for being
  unreadable rather than for being unauthentic. Signing it would buy nothing
  while adding a secret to rotate.
- The page size is capped server-side. The validator is not the last line.
- Identity uses cursor paging for a member's own sessions and offset paging
  for the admin member list.

## CurrentActor

A port, implemented at the edge in spec 04, answering who is making this
request.

```java
public interface CurrentActor {
    Optional<UUID> memberId();
    Set<String> roles();
    Set<String> permissions();
    boolean hasPermission(String permission);
    boolean isAuthenticated();
    boolean hasRequestContext();
}
```

An empty `memberId` is a normal case, not an error: anonymous visitors can
read. A handler never touches the request, and no handler parses a token.

Two of these are easy to get wrong:

| Member | Why it exists |
| --- | --- |
| `hasPermission` | Authorisation asks about a capability, never a role name. A role is a bundle that gets renamed and split; a permission is what the code needs |
| `hasRequestContext` | False inside a scheduled job, a startup runner or a migration. Without it an unauthenticated visitor and a background job are indistinguishable, because neither has a member, and the auditing listener cannot tell `ANONYMOUS` from `SYSTEM` |

The edge implements `hasRequestContext` from the framework's request holder,
which carries nothing outside a request.

## Clock

A `Clock` bean, injected everywhere a time is read. Anything calling
`Instant.now()` is a defect: nothing about it is testable and the behaviour
changes with the server's zone. The write hook flags it.

Identity depends on this heavily — code expiry, session expiry, token
lifetimes and lockout windows are all clock arithmetic, and all of them
need a test that moves time.

## Domain event publishing

| Port | Behaviour |
| --- | --- |
| `DomainEventPublisher` | Drains an aggregate's events and publishes them **inside the handler's transaction** |

One port, not two. The reference design also carried a processed-event
store for idempotency; Spring Modulith's registry records a publication per
listener and completes it when the listener returns, so that store has no
job here (spec 03).

The guarantee this exists to provide: **an event cannot exist without the
state change that caused it, and the state change cannot commit without the
event.** Delivery is spec 03.

The publisher is called by the repository on save, not by each handler. A
handler that has to remember to publish is a handler that will forget.

## Configuration

Typed, validated at boot, never read as a raw key.

| Rule | Why |
| --- | --- |
| One record per concern, bound at startup | A missing value fails the boot, not the first request that needs it |
| Validated with explicit constraints | A malformed secret fails before traffic arrives |
| Never inject the raw configuration object | A service would depend on a key name instead of a value |

Identity needs four, detailed in spec 10: database, security, mail, web.

## Acceptance

- [ ] Unit tests: each aspect in isolation, including that the logging
      aspect records no argument values.
- [ ] Unit test: the cursor encodes and decodes with the identifier
      tie-break, and rejects a cursor it did not produce.
- [x] Architecture test: nothing under `shared.application` imports a
      Spring Data type or anything from `..infrastructure..`.
- [ ] Architecture test: every `CommandHandler` implementation is
      `@Transactional` and every `QueryHandler` is read-only.

## Definition of done

Ticked **only** by the `code-reviewer` agent, which runs after the code is
written. One box at a time, each from a command it actually ran. A box
ticked from reading rather than running is the failure this section exists
to prevent.

- [ ] Every acceptance item above passes
- [x] `./mvnw verify` green: both suites, nothing skipped
- [x] Architecture gate green, and a deliberate violation still fails it
- [ ] `./scripts/precheck.sh --all` green: format, CRAP, dependencies
- [ ] CRAP: no method over threshold in the files this spec touched
- [ ] SonarQube: quality gate passed on new code
- [ ] CodeQL: no new alert on the branch
- [ ] `code-reviewer` findings resolved, or recorded here with the reason
- [ ] The matching line in [00-index.md](00-index.md) ticked

**Verdict:** partial — the aspects are untested and uncovered, and the cursor accepts one it did not issue
