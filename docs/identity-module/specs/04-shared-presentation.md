# Spec 04 — Shared Presentation

## Goal

One entry surface. Everything a client can reach passes through here, and
nothing here knows a module's name.

Tier five, replacing the reference design's presentation unit. The web
framework lives here and nowhere else.

## Why it is `presentation`, not `graphql`

GraphQL is the transport, and all but one route uses it. The package is
named for the role because four things here are **not** GraphQL: file
upload, health probes, provider webhooks and share pages (listed at the
end of this spec). A package named for the transport would have nowhere to
put them.

It also keeps one vocabulary: every module uses `domain`, `application`
and `infrastructure`, which are roles. A fifth name taken from a
technology would be the odd one out, and the transport is the most
replaceable thing in the stack.

```
com.tokooos.shared.presentation
├── graphql         schema wiring, scalars, connections, the error mapper
├── error           the failure to error-code mapping
├── auth            actor resolution and the authorisation levels
├── ratelimit       the buckets and their partitioning
└── http            the four routes that are not GraphQL
```

## Error mapping

One place turns a thrown failure into a GraphQL error. No resolver
constructs one.

**The code is the failure's own name.** Not a second vocabulary invented
beside the failures, which would be one more thing to keep in step and one
more mapping somebody has to remember. A rename of a failure class is then a
visible change to the contract rather than a silent one.

| Thrown | Error code | Carries |
| --- | --- | --- |
| `NotFoundException` | `NotFoundException` | What kind of thing, never the query that found nothing |
| `ConflictException` | `ConflictException` | The constraint, by a name the client knows |
| A duplicate the database refused | `ConflictException` | The constraint. Reported as the conflict it is, never as the type the driver raised |
| `BadRequestException` | `BadRequestException` | The field and why |
| Validation failure | `BadRequestException` | Field-level entries, so a form can mark its own inputs |
| `AuthenticationException` | `AuthenticationException` | Nothing else |
| `AuthorizationException` | `AuthorizationException` | Nothing else |
| `RateLimitExceededException` | `RateLimitExceededException` | When to retry |
| `DomainRuleException` | `DomainRuleException` | The stable rule code **and** the localised message |
| Anything else | `InternalServerException` | Nothing beyond what every error carries |

The last row is the one that matters most: the name of whatever actually
broke is a piece of the inside of the server, so everything a client can do
nothing about arrives under one name and is told apart only by its
reference.

### What every error carries

Four members on every error, whatever its code, not only on the ones
nobody classified:

| Member | Is | Why |
| --- | --- | --- |
| `code` | The failure's own name, such as `NotFoundException` | What a client branches on. A message is prose and will be reworded |
| `message` | The failure's own message | What a person reads |
| `traceId` | The correlation identifier, matching the log | Support cannot ask for it only on the errors nobody classified |
| `timestamp` | When the failure happened | A client report without one is unmatchable against a log |

The split matters: the code is the contract and the message is not. A
client that matches on message text breaks the first time somebody improves
the wording, which is why the code exists.

Three rules that are security requirements, not style:

- **An internal message, stack trace or driver constraint name never
  reaches a client.** It describes the schema to an attacker.
- **The correlation identifier in the response matches the one in the
  log**, so support can find the incident without the client seeing it.
- **An authentication failure says the same thing whatever went wrong.**
  Different messages for "no such account" and "wrong password" make
  sign-in an enumeration oracle.

Every response is HTTP 200. The transport status says nothing about the
operation.

## Message resolution

A rule code resolves to a message here, at the edge, by request locale. The
domain never holds a message. The client receives both: it branches on the
code and shows the text.

## Scalars

| Scalar | Wire form |
| --- | --- |
| `UUID` | Canonical string form |
| `DateTime` | ISO 8601 with offset, always UTC. **Never epoch milliseconds** |
| `Date` | ISO 8601 calendar date |

The date format is a wire contract. Changing it later breaks every
installed app, so spec 11 asserts it in a contract test.

## Connections

Cursor pagination, one generic shape: `edges` with a `cursor` per item,
plus `pageInfo` with `hasNextPage` and `endCursor`.

The cursor is opaque and encodes the sort key plus the identifier
tie-break. A client that decodes it is relying on something that will
change.

## Current actor resolution

The credential is verified once, here, and the result is the `CurrentActor`
the application consumes. A resolver never parses a token, and neither does
a handler.

| Case | Result |
| --- | --- |
| No credential | An anonymous actor. A normal case, not an error |
| Valid credential | An authenticated actor with its roles |
| Expired or malformed credential | `UNAUTHENTICATED`, with no detail about which |

The last row matters: telling a caller that a token is *expired* rather
than *invalid* tells an attacker their stolen token was real.

## Authorisation

Declared on the resolver method and enforced before the handler runs.

| Level | Meaning |
| --- | --- |
| Anonymous | A visitor may read it |
| Authenticated | Any member |
| Role | A named staff role |

**The annotation is the second line of defence.** The first is structural:
admin and client use cases live in separate packages (spec 07 onward), so a
staff capability is never one missing annotation away from being public.

Spec 11 requires a test asserting **every** admin field is covered, not a
sample. One unannotated admin mutation is a privilege escalation, and a
sampled test will not find it.

## Rate limiting

Applied at the edge, keyed by account where there is one and by address
where there is not.

| Bucket | Applies to | Exists because of |
| --- | --- | --- |
| Authentication | Sign in, refresh | Credential stuffing |
| One-time codes | Issue, resend, verify | Delivery cost, and brute force of a short code |
| Password management | Request reset, reset, change | Account takeover |
| Session management | List, revoke, export | Expensive reads |

Each bucket names a limit and a window, both configuration rather than
numbers in a handler. These four are identity's. **Content's buckets do not
exist yet and must not be invented here.**

## Query cost

A GraphQL endpoint lets a client ask for an arbitrarily deep graph. Two
limits are set on day one, because adding them later breaks clients that
grew to depend on their absence:

| Limit | Behaviour |
| --- | --- |
| Maximum query depth | Rejects with `BAD_REQUEST` naming the limit |
| Maximum complexity score | The same |

## Acceptance

- [x] Integration test per error code: the mapping produces the documented
      code and carries nothing more.
- [x] Integration test: an unhandled exception yields
      `InternalServerException`, a correlation identifier, and no message
      from the cause.
- [ ] Integration test: sign-in with an unknown email and with a wrong
      password return byte-identical errors.
- [x] Contract test: `DateTime` serialises as ISO 8601 with offset.
- [x] Integration test: a query past the depth limit is rejected.
- [ ] Integration test: a duplicate value surfaces as `CONFLICT` naming the
      constraint, not as a driver exception. The recognition is spec 03's;
      the mapping is this tier's, because the violation is raised at flush,
      after the handler has returned.

## Definition of done

Ticked **only** by the `code-reviewer` agent, which runs after the code is
written. One box at a time, each from a command it actually ran. A box
ticked from reading rather than running is the failure this section exists
to prevent.

- [ ] Every acceptance item above passes
- [x] `./mvnw verify` green: both suites, nothing skipped
- [x] Architecture gate green, and a deliberate violation still fails it
- [x] `./scripts/precheck.sh --all` green: format, CRAP, dependencies
- [x] CRAP: no method over threshold in the files this spec touched
- [ ] SonarQube: quality gate passed on new code
- [ ] CodeQL: no new alert on the branch
- [ ] `code-reviewer` findings resolved, or recorded here with the reason
- [ ] The matching line in [00-index.md](00-index.md) ticked

**Verdict:** **partial** — both suites are green and nothing is skipped (179 unit, 80 integration), `precheck --all` and the architecture gate pass, every documented error code now has an integration test, and a domain rule reaches the client in its own module's words rather than the line kept for the log; but `ValidationStrategy.fieldOf` strips a path segment nothing in this application ever produces and the new unit test asserting it mirrors the implementation, the "every language" claim in `LocalesTest` and `SharedFailureMessageTest` survives a deleted locale bundle, the duplicate deliberately names no constraint where acceptance still asks for one, sign-in parity has nothing to test yet, and SonarQube and CodeQL have no data for this ref.
