# Spec 12 — Verification Checklist

The final sweep, once specs 01 to 11 are implemented and individually
checked. Verify against the **current** codebase; do not trust earlier
notes. Fix regressions before ticking.

## Build and suites

- [ ] `./mvnw clean verify` green, no new warnings
- [ ] `./mvnw spotless:check` produces no diff
- [ ] Unit suite green
- [ ] Integration suite green, against a real container
- [ ] `./scripts/precheck.sh --all` passes: format, CRAP, dependencies
- [ ] `./scripts/ci-findings.sh` shows no open CodeQL or Sonar finding on
      the branch

## Architecture invariants

- [ ] A deliberately introduced module-boundary violation fails the build
- [ ] Nothing under `com.tokooos.shared` names a module, by grep and by test
- [ ] No class under `identity.internal` is referenced from outside the
      module
- [ ] No resolver returns an entity type
- [ ] Every shared type in use appears in the consuming table of
      [../01-shared-layer-audit.md](../01-shared-layer-audit.md)
- [ ] No route metadata, problem-details, dispatcher or hand-rolled outbox
      class was reintroduced
- [ ] The module C4 diagrams regenerate from the current graph

## Security sweep

- [ ] Unknown email and wrong password return byte-identical errors
- [ ] Registering an existing address returns the same response as a fresh
      one
- [ ] An expired token and a malformed token are indistinguishable to the
      caller
- [ ] No stack trace, driver message or constraint name reaches a client
- [ ] No log line contains a password, a code, a token or an email address
- [ ] Every admin field refuses a member, asserted by enumerating the schema
- [ ] Every client mutation ignores a member identifier supplied in input
- [ ] One-time codes and refresh tokens are hashed at rest, verified by
      reading the table
- [ ] A replayed refresh token revokes the lineage and raises the event
- [ ] A password reset leaves zero active sessions
- [ ] Each rate bucket refuses past its limit

## Data and events

- [ ] Hibernate validates the mapping against the migration at boot
- [ ] Audit columns are populated without application code setting them
- [ ] A committed registration leaves exactly one publication per listener;
      a rolled-back one leaves none
- [ ] An incomplete publication is resubmitted after a restart
- [ ] `ApplicationModules.verify()` passes, and a deliberate cross-module
      reach into `internal` fails it
- [ ] The same event delivered twice is acted on once
- [ ] Outbox pending count and oldest-row age are exported as metrics and
      alert
- [ ] Email uniqueness holds on the normalised form, verified with mixed
      case

## Performance

- [ ] Every list field has a query-count assertion
- [ ] `MemberLookup.findAll` resolves a set in one query
- [ ] Permission revocation takes effect immediately on every instance
- [ ] A query past the depth limit is rejected

## Manual sweep

- [ ] Register, receive a code, verify, sign in, refresh, sign out
- [ ] Request a reset, reset, confirm every session ended
- [ ] Sign in from two devices, list sessions, revoke one, confirm the
      other survives
- [ ] Deactivate a member and confirm their next request is refused
- [ ] Grant a role and confirm the capability appears without a restart
- [ ] Revoke it and confirm the capability disappears without a restart

## Definition of done

Ticked **only** by the `code-reviewer` agent, which runs after the code is
written. One box at a time, each from a command it actually ran. A box
ticked from reading rather than running is the failure this section exists
to prevent.

- [ ] Every acceptance item above passes
- [ ] `./mvnw verify` green: both suites, nothing skipped
- [ ] Architecture gate green, and a deliberate violation still fails it
- [ ] `./scripts/precheck.sh --all` green: format, CRAP, dependencies
- [ ] CRAP: no method over threshold in the files this spec touched
- [ ] SonarQube: quality gate passed on new code
- [ ] CodeQL: no new alert on the branch
- [ ] `code-reviewer` findings resolved, or recorded here with the reason
- [ ] The matching line in [00-index.md](00-index.md) ticked

**Verdict:** _not started_
