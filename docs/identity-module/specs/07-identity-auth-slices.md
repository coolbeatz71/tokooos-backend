# Spec 07 — Authentication Slices

## Goal

Registration, verification, sign in, token refresh, sign out, one-time
codes, and the password flows. All client-scope, all rate limited.

## Slices

Each is one package under `internal/application/<area>/client/<usecase>`,
holding its command, handler, validator, resolver method and result record.

| Area | Slice | Rate bucket |
| --- | --- | --- |
| `account` | `register` | Authentication |
| `account` | `verifyemail` | One-time codes |
| `account` | `resendcode` | One-time codes |
| `auth` | `signin` | Authentication |
| `auth` | `refreshtoken` | Authentication |
| `auth` | `signout` | Session management |
| `auth` | `signouteverywhere` | Session management |
| `password` | `requestreset` | Password management |
| `password` | `resetpassword` | Password management |
| `password` | `changepassword` | Password management |

## Registration

| Step | Rule |
| --- | --- |
| Validate | Email format, password policy from configuration, not hard-coded |
| Check uniqueness | On the **normalised** email |
| Create | Status pending verification. Never active on creation |
| Issue a code | Purpose verification, hashed at rest |
| Raise | `MemberRegistered`, then `OneTimeCodeSender` delivers |

**A duplicate email must not leak.** Returning "that email is taken" on
registration is an account-existence oracle. The accepted design: respond
identically whether or not the address was taken, and send a different
email to an existing address telling them someone tried. The rule code
`identity.user.email-already-used` exists for the **admin** path, where the
actor is already trusted.

## Sign in

| Step | Rule |
| --- | --- |
| Look up by normalised email | A miss and a wrong password produce **identical** failures |
| Verify the password | Through the port |
| Check status | Pending verification and deactivated are distinct refusals, after credentials pass |
| Upgrade the hash if needed | The only moment the plain password is in hand |
| Record the attempt | On the counter entity, not on the user |
| Create a session | With parsed client info |
| Raise | `SessionCreated` |

The ordering matters: credentials are checked **before** status, or
"deactivated" tells an attacker the account exists.

## Refresh and replay detection

| Step | Rule |
| --- | --- |
| Verify the token and find its lineage | Hashed lookup, never plain |
| If already used | **Revoke the whole lineage**, raise `RefreshTokenReplayDetected`, refuse |
| Otherwise | Mark used, issue the next pair, extend the session |

This is the slice with the highest security value in the module. A refresh
token presented twice means one of the two holders is not the member.
Revoking the lineage turns a stolen token from permanently useful into
useful once, and the event lets notification tell the member.

## One-time codes

| Rule | Why |
| --- | --- |
| Stored hashed, never plain | A database read must not yield a working code |
| Bound to a purpose | A verification code must not reset a password |
| Expiry from configuration | Short, and tunable without a deploy |
| Attempts counted, then exhausted | A six-digit code is brute-forceable without this |
| Issuing a new code invalidates the previous one for that purpose | Otherwise every resend widens the window |

## Password flows

| Flow | Rule |
| --- | --- |
| Request reset | Responds identically for a known and unknown address. Always |
| Reset | Consumes the code, sets the hash, **revokes every session**, raises `PasswordChanged` |
| Change | Requires the current password, rejects reuse, revokes other sessions, keeps the current one |

Revoking sessions on reset is the point of the flow: a member resetting a
password usually believes someone else has access.

## Acceptance

- [ ] Unit tests: every handler branch, including each early return.
- [ ] Integration test per slice, driving the real mutation against a real
      database.
- [ ] Integration test: unknown email and wrong password return
      byte-identical errors.
- [ ] Integration test: registering an existing address returns the same
      response as a fresh one.
- [ ] Integration test: a replayed refresh token revokes the lineage and
      raises the event.
- [ ] Integration test: a verification code fails for a reset.
- [ ] Integration test: a password reset leaves zero active sessions.
- [ ] Integration test: each rate bucket refuses past its limit with
      `RATE_LIMITED`.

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
