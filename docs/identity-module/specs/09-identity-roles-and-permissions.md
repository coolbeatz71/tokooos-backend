# Spec 09 — Roles and Permissions

## Goal

The authorisation model, the slices that manage it, and the caching that
makes it cheap without making it stale.

## Model

| Concept | Is |
| --- | --- |
| Permission | A named capability: `content.publish`, `member.deactivate` |
| Role | A named set of permissions |
| Assignment | A member holds roles; roles hold permissions |

Roles from the product documentation: administrator, editor, reviewer,
moderator, member.

| Rule | Why |
| --- | --- |
| **Authorisation is checked against permissions, never role names** | A role is a bundle that changes; a permission is the capability the code actually needs |
| Permissions are reference data in a migration | Versioned, reviewable, applied once. Not seeded by a script someone remembers to run |
| System roles are protected from edit and deletion | `identity.role.protected`. Deleting "administrator" at three in the morning is unrecoverable |
| A role is soft-deleted; a member is deactivated | Spec 03 |

**Roles are capability. They are not standing.** How long someone has been
here and what they have done lives in loyalty. Conflating the two is how a
product ends up selling a role.

## Slices

| Scope | Slice |
| --- | --- |
| Admin | `listroles`, `getrole`, `createrole`, `updaterolepermissions`, `deleterole` |
| Admin | `assignrole`, `revokerole` |

All admin scope, in `internal/application/role/admin/`.

## Caching and invalidation

Permission resolution happens on nearly every authenticated request, so it
is cached. That makes staleness a security property rather than a
performance footnote.

| Cached | Key | Invalidated by |
| --- | --- | --- |
| A role's permission set | Role identifier | `RolePermissionsChanged` |
| A member's effective permissions | Member identifier | `RoleGranted`, `RoleRevoked`, `MemberDeactivated` |

| Rule | Why |
| --- | --- |
| Invalidation goes through the shared level, which evicts in-process copies on every instance | Otherwise a revocation applies on one instance and not the others, and it looks like it worked |
| The cache entry has a lifetime as well as an invalidation | A missed message must expire rather than persist forever |
| Deactivation invalidates immediately | A deactivated member holding a cached permission set can still act |

The failure this guards against is specific: an administrator revokes a
role, sees the interface confirm it, and the member keeps the capability on
two of three instances until the entry expires.

## Acceptance

- [ ] Integration test per slice.
- [ ] Integration test: revoking a role refuses the next request that
      needed it, with no wait.
- [ ] Integration test: changing a role's permissions takes effect for
      every member holding it.
- [ ] Integration test: a protected system role cannot be edited or
      deleted.
- [ ] Integration test: deactivating a member invalidates their cached
      permissions.
- [ ] Unit test: authorisation resolves through permissions, not role
      names, asserted by renaming a role and keeping the capability.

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
