# Spec 05 — Identity Domain

## Goal

The aggregates, value objects, transitions, events and rule codes. Pure
domain: no Spring, no repository reference, no resolver concern.

## Package shape

```
com.tokooos.identity
├── contract            what other modules may call           (spec 06)
├── events              what other modules may listen to
└── internal
    ├── domain          this spec
    ├── application
    │   ├── account     registration, verification, profile   (specs 07, 08)
    │   ├── auth        sign in, refresh, sign out, codes      (spec 07)
    │   ├── password    reset, change                          (spec 07)
    │   ├── role        roles and permissions                  (spec 09)
    │   └── session     listing, revocation, export            (spec 08)
    └── infrastructure
```

Each use-case package splits `admin/` and `client/`, and every class inside
is prefixed with its scope: `AdminRevokeSessionHandler`,
`ClientSignInHandler`. **The package is not prefixed.**

## Aggregates

| Aggregate | Owns | Boundary |
| --- | --- | --- |
| **User** | Credentials, profile, status, role assignments | A user and its role assignments commit together |
| **Role** | Name, description, permission set | A role and its permissions commit together |
| **Session** | A device's authenticated presence and its refresh lineage | One session, independently revocable |
| **OneTimeCode** | A short code, its purpose, expiry and attempts | Its own lifecycle, never part of User |

Entities inside those boundaries: `UserRole`, `RolePermission`, and the
per-user attempt counters for sign-in, codes and tokens.

**Why the attempt counters are separate entities, not fields on User:** they
are written on every failed attempt, by an unauthenticated caller, at a
rate an attacker chooses. Keeping them off the aggregate means a brute
force attempt does not contend on the row holding the profile, and does not
bump the user's `updatedAt` on every guess.

## Value objects

Each validates in its constructor and cannot exist in an invalid state.
Guards are unit tested exhaustively (spec 11) and never removed to chase a
coverage number.

| Value object | Rule |
| --- | --- |
| `Email` | Normalised to lower case. Compared and stored normalised |
| `PasswordHash` | Never holds a plain password. The type makes passing one by mistake impossible |
| `AuthProvider` | Local, or a named external provider |
| `ClientInfo` | Platform, device, browser. Parsed at the edge, carried inward |
| `OtpPurpose` | Verification, password reset, sign-in |
| `SessionStatus` | Active, expired, revoked |

`OtpPurpose` carries a real security property: **a code sent to verify an
email address must not be usable to reset a password.** The purpose is part
of what is verified, not metadata beside it.

`Email` normalisation is the same kind of rule: two accounts differing only
by letter case is an account-takeover path, so the normalised form is what
the unique constraint covers (spec 10).

## State transitions

Declared on the enum itself, so an illegal transition is a method call that
returns false rather than a bug that reaches the database.

| Aggregate | Transitions |
| --- | --- |
| User status | Pending verification → active; active → deactivated; deactivated → active |
| Session | Active → revoked; active → expired. Nothing leaves revoked or expired |
| One-time code | Issued → verified; issued → expired; issued → exhausted |

```java
public enum SessionStatus {
    ACTIVE  { public Set<SessionStatus> allowed() { return EnumSet.of(REVOKED, EXPIRED); } },
    REVOKED { public Set<SessionStatus> allowed() { return EnumSet.noneOf(SessionStatus.class); } },
    EXPIRED { public Set<SessionStatus> allowed() { return EnumSet.noneOf(SessionStatus.class); } };

    public abstract Set<SessionStatus> allowed();
    public boolean canMoveTo(SessionStatus target) { return allowed().contains(target); }
}
```

Every transition, **including the no-op and early-return branches**, is
unit tested.

## Domain events

Published in the transaction that caused them. Fields may be added, never
removed.

| Event | Raised when | Who will care |
| --- | --- | --- |
| `MemberRegistered` | Registration completes | Loyalty, for the join date. Notification, for the welcome |
| `MemberVerified` | Email ownership proven | Notification |
| `MemberActivated` | A deactivated account returns | Notification, and every module caching an actor |
| `MemberDeactivated` | An account is deactivated | The same |
| `EmailChanged` | After the new address is verified | Notification |
| `PasswordChanged` | Reset or deliberate change | Notification. A change the member did not make is the signal that matters |
| `SignedOutEverywhere` | All sessions revoked at once | Notification |
| `SessionCreated` | A device signs in | Notification, for a new-device alert |
| `SessionRevoked` | A session ends | Notification |
| `RefreshTokenReplayDetected` | A used refresh token is presented again | Notification, urgently. This is theft, not a mistake |
| `RoleGranted` | A staff role is assigned | Every module caching permissions |
| `RoleRevoked` | A staff role is removed | The same |
| `RolePermissionsChanged` | A role's permission set changes | The same |

`MemberRegistered` is why identity must not hold the join date: identity
publishes the fact, loyalty records the standing.

## Rule codes

Declared by this module, dotted and stable. Renaming one is a breaking
change to clients that branch on it.

| Code | Raised when |
| --- | --- |
| `identity.user.email-already-used` | Registering or changing to a taken address |
| `identity.user.not-verified` | Acting before verification |
| `identity.user.deactivated` | Signing in to a deactivated account |
| `identity.user.invalid-credentials` | Wrong password. **Also returned for an unknown email** |
| `identity.user.password-reused` | The new password equals the current one |
| `identity.otp.expired` | The code is past its expiry |
| `identity.otp.exhausted` | Too many verification attempts on one code |
| `identity.otp.purpose-mismatch` | A code issued for one purpose used for another |
| `identity.session.revoked` | Using a revoked session |
| `identity.session.replay-detected` | A used refresh token presented again |
| `identity.role.name-taken` | Creating a role with an existing name |
| `identity.role.protected` | Modifying or deleting a system role |

The invalid-credentials row is deliberate: the same code and message for an
unknown email and a wrong password, so the response is not an enumeration
oracle (spec 04).

## Acceptance

- [ ] Unit tests: every value object guard, including the rejecting cases.
- [ ] Unit tests: every state transition, including every illegal one and
      every no-op branch.
- [ ] Unit test: `Email` equality is case-insensitive through normalisation.
- [ ] Unit test: a code issued for one purpose fails verification for
      another.
- [ ] Architecture test: nothing under `identity.internal.domain` imports
      Spring, a repository, or `..infrastructure..`.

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
