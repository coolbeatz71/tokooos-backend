# Spec 10 — Schema, Configuration and Tooling

## Goal

Everything that must exist before a single line of module code compiles.
**Implemented first**, despite its number.

## Move the application class first

Spring Modulith treats the **direct subpackages of the application class's
package** as the modules. The class is `com.tokooos.api.ApiApplication`
today, which would make the modules `com.tokooos.api.identity`.

Move it to `com.tokooos.ApiApplication`, so the modules are
`com.tokooos.identity`, `com.tokooos.content` and so on, with
`com.tokooos.shared` beside them. Nothing else works until this is done,
and it is two files while the project is a skeleton.

## Build dependencies to add

| Dependency | Version | For |
| --- | --- | --- |
| `spring-boot-starter-graphql` | Boot parent | Every resolver. Absent today |
| `spring-modulith-bom` | 2.2.0 | Manages the versions below |
| `spring-modulith-starter-core` | bom | The module model and `ApplicationModules.verify()` |
| `spring-modulith-starter-jpa` | bom | The event publication registry |
| `spring-modulith-starter-test` | bom, test | `@ApplicationModuleTest`, `PublishedEvents`, `Documenter` |
| Testcontainers, JUnit and PostgreSQL modules | Boot parent | Every integration test |
| A query-count assertion library | pinned | The N+1 tests |

**ArchUnit is not added directly.** It arrives at 1.5.1 as a transitive
dependency of `spring-modulith-core`, so adding it again would pin a second
version against the one Modulith compiled against.

Modulith 2.2.0 is the line that matches this project: it builds against
Spring Boot 4.2.0 and Spring Framework 7.1, which are the versions here.
Verified by resolving it, not by reading a compatibility table.

Versions otherwise come from the Spring Boot parent wherever it manages
them. Check the current release before pinning anything it does not.

## Local containers

A `docker-compose.yml` with PostgreSQL and the cache, each on a port that
cannot collide with another project's. Migrations run at startup; seed data
is a separate, explicit step that never runs against a database that might
not be local.

## Migrations

| Rule | |
| --- | --- |
| Flyway owns the schema; Hibernate validates and creates nothing | Already configured in `application.properties` |
| Forward only. A rollback is a new migration | |
| Never edit an applied file | The checksum fails and every environment stops |
| `V<n>__<verb>_<subject>.sql`, lowercase | `V1__create_identity_schema.sql` |

## The `identity` schema

Written only by this module. **No foreign key leaves it.**

| Table | Holds |
| --- | --- |
| `users` | Credentials, profile, status, provider, avatar reference |
| `roles` | Name, description, protected flag, soft-delete flag |
| `permissions` | Name, description |
| `role_permissions` | The set, unique on the pair |
| `user_roles` | Assignments, unique on the pair |
| `sessions` | Device presence, refresh lineage, status, revocation reason |
| `one_time_codes` | Code hash, purpose, expiry, attempts |
| `login_attempts`, `code_attempts`, `token_attempts` | Per-user counters, written on failure |

The event publication registry needs its own table. Modulith ships the
schema, but `ddl-auto` is `validate` here, so it is copied into a versioned
migration rather than created at runtime. It lives in its own schema, not
in `identity`: it belongs to no module.

Three rules specific to this schema:

| Rule | Why |
| --- | --- |
| A one-time code is stored hashed | A database read must not yield a working code |
| A refresh token is stored hashed, with its lineage | The same, and replay detection needs the lineage |
| Email is unique **on the normalised form** | Two accounts differing only by case is an account-takeover path |

Columns: `timestamptz` for every time, stored UTC. UUID identifiers. Audit
columns on every table, because the mapping in spec 03 assumes them. Index
the cursor sort column, or a keyset page is a sequential scan.

Reference data in the migration: the five roles and their permissions.

## Configuration

Four typed records, bound and validated at boot.

| Record | Holds |
| --- | --- |
| Database | Already in `application.properties`, from the environment |
| Security | Token signing key and lifetimes, password policy, code length and expiry, lockout thresholds |
| Mail | The sending address and provider settings notification will need |
| Web | The base URL used in verification and reset links |

| Rule | Why |
| --- | --- |
| Every environment-specific value reads from the environment with a local default | A fresh checkout runs against the local containers with no secret present |
| No credential is committed, in any form, including a test fixture | A committed secret is a rotation, not a cleanup |
| A missing or malformed value fails the boot | Not the first request that needs it |

**The password policy and the code expiry are configuration, not constants
in a handler.** They are product decisions that change without a code
review.

## Releasing

Already configured: `release-please-config.json`,
`.release-please-manifest.json` and `.github/workflows/release.yml`.

| Setting | Value | Why |
| --- | --- | --- |
| Strategy | `maven` | Updates the pom version and opens the follow-up SNAPSHOT pull request |
| Starting version | `0.0.0` in the manifest | Pre-1.0. The first `feat` makes it `0.1.0` |
| Pre-major bumping | A `feat` bumps the minor, not the patch | Normal pre-1.0 behaviour, set explicitly rather than inherited |
| Changelog sections | `feat`, `fix`, `perf`, `revert` shown; the rest hidden | Matches the type table in the `git-commit` skill, so the changelog is what that table promises |
| Branch | `main` | One branch only. Promoting `develop` to `main` is the trigger |

Two things it needs from the repository that no file can set:

| Needs | Where |
| --- | --- |
| Actions allowed to create pull requests | Repository settings, Actions, Workflow permissions |
| The default branch to be `main` | Repository settings |

**The open gap:** the released tag is what a deployment should refer to,
and there is no `Dockerfile` yet, so nothing consumes the tag. The release
workflow has the hook point marked. Until it is filled, the pom version and
whatever is running are unrelated numbers.

## Acceptance

- [ ] The application class is `com.tokooos.ApiApplication`.
- [ ] `ApplicationModules.of(ApiApplication.class).verify()` runs and
      passes with the module packages in place.
- [ ] `./mvnw verify` green with the new dependencies.
- [ ] The application starts against the local container and Hibernate
      validates the mapping against the migration.
- [ ] Deliberately mismatching an entity and its column fails the boot.
- [ ] A missing required configuration value fails the boot with a message
      naming the key.
- [ ] `docker compose up` gives a working database on a non-colliding port.
- [ ] A `feat` commit on `main` produces a release pull request proposing
      `0.1.0`, with that commit in the changelog.
- [ ] Merging it tags the release and moves the pom off `0.0.1-SNAPSHOT`.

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
