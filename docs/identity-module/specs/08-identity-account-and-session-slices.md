# Spec 08 — Account and Session Slices

## Goal

Profile, member administration, and everything a member or an
administrator does with sessions.

## Slices

| Scope | Area | Slice |
| --- | --- | --- |
| Client | `account` | `getprofile`, `updateprofile`, `changeemail` |
| Client | `session` | `listsessions`, `revokesession` |
| Admin | `account` | `listmembers`, `getmember`, `activatemember`, `deactivatemember` |
| Admin | `session` | `listmembersessions`, `revokeanysession` |

## Profile

| Rule | Note |
| --- | --- |
| A member updates only their own profile | The actor's identifier comes from `CurrentActor`, never from the input |
| The avatar is a reference, not a file | Media owns the bytes. Identity stores the address |
| An email change is a two-step flow | The new address is verified before it replaces the old one, then `EmailChanged` is raised |

**The identifier never comes from the client.** A mutation accepting a
member identifier and trusting it is the most common privilege escalation
in an API of this shape. Spec 11 asserts this per client-scope mutation.

## Member administration

| Rule | Note |
| --- | --- |
| Listing uses offset paging | A staff table shows totals |
| Filters are explicit enumerations | Status and role, never a free string |
| Deactivation revokes every session | A deactivated member must stop being able to act immediately |
| Activation does not restore sessions | They were revoked; the member signs in again |
| Both raise their event | Every module caching an actor needs to know |

## Sessions

| Rule | Note |
| --- | --- |
| A member sees only their own | Cursor paging, newest first |
| The current session is marked | So the interface can say "this device" |
| Revoking is immediate | The access token's remaining lifetime is the only gap, which is why it is short |
| An administrator revokes any session | Admin scope, its own slice, its own package |
| Revocation records a reason | Member action, admin action, password reset, replay detection |

The reason is not decoration. It is what lets support answer "why was I
signed out", and it is the only way `RefreshTokenReplayDetected` becomes
visible after the fact.

## Session export

A member may export their own session history. One query, one format.

| Rule | Why |
| --- | --- |
| Not a framework | One case does not justify an export abstraction. See the audit |
| Rate limited under session management | It is an expensive read |
| Contains no token material, hashed or otherwise | An export is a file that leaves the system |

## Acceptance

- [ ] Integration test per slice.
- [ ] Integration test: a member cannot read or revoke another member's
      session.
- [ ] Integration test: a client mutation ignores any member identifier in
      its input and acts on the authenticated actor.
- [ ] Integration test: deactivation leaves zero active sessions and raises
      `MemberDeactivated`.
- [ ] Query-count assertion on both list slices.
- [ ] Integration test: the export contains no token material.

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
