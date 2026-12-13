# Spec 06 — Identity Ports and Contract

## Goal

The seams that keep identity independent: what it needs from outside, and
the smallest surface it offers other modules.

## Ports

Declared in `application/port`, named for the capability, implemented in
`infrastructure`. The handler injects the port and never sees the provider.

| Port | Does | Why it is a port |
| --- | --- | --- |
| `PasswordHasher` | Hash, verify, and decide whether a hash needs upgrading | Cost parameters change over time, and the algorithm will be revisited |
| `TokenIssuer` | Issue and verify access and refresh tokens | The signing strategy is a security decision that will change |
| `RefreshTokenStore` | Persist a refresh lineage and detect replay | |
| `OneTimeCodeSender` | Deliver a code through a channel | Delivery is notification's job; identity states the need |
| `ClientInfoParser` | Turn a request into platform, device and browser | A third-party detection library sits behind it |
| `AvatarSource` | Produce a default avatar for a new member | |

Two of these carry design weight:

**`PasswordHasher` exposes a `needsUpgrade` check.** Cost parameters rise
over the life of a product, and the only safe moment to re-hash is during a
successful sign-in, when the plain password is in hand. Without this method
on the port, the upgrade path has nowhere to live.

**`OneTimeCodeSender` is the boundary that keeps identity from importing
notification.** Identity raises the need; notification delivers it. The
alternative, identity calling an email provider, makes identity own
deliverability, templates and localisation, none of which are its job.

## Contract

The smallest surface other modules may call. Everything else is internal.

```java
public interface MemberLookup {
    Optional<MemberSummary> find(UUID memberId);
    Map<UUID, MemberSummary> findAll(Set<UUID> memberIds);   // batch, for GraphQL loaders
}

public interface PermissionQuery {
    boolean hasPermission(UUID memberId, String permission);
}

public record MemberSummary(UUID id, String displayName, String avatarUrl, boolean isActive) {}
```

| Exposed | For |
| --- | --- |
| `MemberLookup` | Resolve an identifier to a display name and avatar: what every feed, comment and room needs |
| `PermissionQuery` | Does this actor hold this permission |
| `MemberSummary` | A record, never the entity |

Rules:

- **`findAll` exists because of GraphQL.** A comment list resolving its
  author one call at a time is the N+1 that a batch loader prevents, and
  the batch has to be available on the contract or the loader cannot avoid
  it. A contract designed without this forces the N+1 into every consumer.
- The contract carries identifiers and plain data. **Never `User`.**
- A module needing more than this does not need more from identity: it
  needs to listen to an event, or to own the data itself.

## What identity must not do

| Not identity's | Whose | Why it is tempting |
| --- | --- | --- |
| The join date, milestones, streaks, the Fan Card | Loyalty | The column is sitting right there on the user row |
| Sending the email carrying a code | Notification | Identity knows the address |
| Storing an avatar file | Media | Identity stores the reference |
| Anything a member has done | The module that owns the doing | Identity has the member |

## Acceptance

- [ ] Unit tests for each port's contract against a fake, including
      `needsUpgrade` returning true for an outdated hash.
- [ ] Integration test: `findAll` resolves a set in one query, asserted by
      query count.
- [ ] Architecture test: no class outside `identity` imports anything under
      `identity.internal`.
- [ ] Architecture test: `identity.contract` exposes no entity type.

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
