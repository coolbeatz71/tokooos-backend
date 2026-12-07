# Identity Module and Shared Layer — Overview

## Why this exists

The backend is a skeleton: one application class, one context test, no
modules, no schema. Identity is the first module because every other module
depends on it, and because the shared layer cannot be designed in the
abstract. It has to be designed against a real consumer, or it becomes a
collection of guesses that later modules must live with.

So this work delivers two things at once:

- **The shared layer**, scoped to exactly what identity consumes.
- **The identity module**, built on it, end to end.

## Non-negotiable requirement: the shared layer stays small

The shared layer is the most expensive place in the codebase to be wrong.
Every module inherits the mistake, and no module can route around it.

| Rule | Consequence |
| --- | --- |
| Nothing enters `shared` until identity needs it | A building block for a module that does not exist yet is a guess |
| Shared code may not name a module | Enforced by an architecture test, not by review |
| Shared code holds no business rule | A rule true for identity and content both is a coincidence until a third case proves otherwise |
| Duplication beats premature sharing | Extract on the third occurrence, not the second |

The audit in [01-shared-layer-audit.md](01-shared-layer-audit.md) maps the
reference design's five shared units folder by folder, says what each was
really doing, and lists what was left out with the trigger that would bring
it in.

The five tiers are kept, with their one-way dependency arrow:

```
    shared.kernel           what a domain object is          no dependencies
    shared.domain           how one is found                 sees kernel
    shared.application      what a slice needs                sees both
    shared.infrastructure   how it is stored and delivered    sees application
    shared.presentation     the single entry surface          sees infrastructure
```

In the reference design those are separate compilation units, so the arrow
is enforced by the compiler. Here they are packages in one jar, and the
tests are the whole of the enforcement.

## Spring Modulith

**Adopted.** Version 2.2.0, which builds against Spring Boot 4.2.0 and
Spring Framework 7.1, the exact versions this project runs.

It is the right fit rather than a convenience: the product *is* a modular
monolith with a package per module, which is what Modulith is for. Three
things it replaces outright.

| Replaces | With |
| --- | --- |
| Hand-written module boundary tests | `ApplicationModules.verify()`, which reads the real package graph |
| A hand-rolled outbox | The event publication registry, maintained upstream |
| A separate ArchUnit dependency | ArchUnit 1.5.1 arrives transitively |

It also adds something there was no plan to build: `Documenter` generates
C4 component diagrams and a module canvas **from the actual dependency
graph**, so the architecture documentation cannot drift from the code.

**One structural requirement it imposes.** Modulith treats the direct
subpackages of the application class's package as the modules. The
application class is currently `com.tokooos.api.ApiApplication`, which
would make the modules `com.tokooos.api.identity` and so on. It moves to
`com.tokooos.ApiApplication` so the modules are `com.tokooos.identity`.
Spec 10 carries this as the first action.

## What identity owns, and what it must not

Identity answers three questions: who someone is, what they may do, and
whether this request is really them.

| Owned | Not owned | Whose |
| --- | --- | --- |
| Credentials, profile, status | The join date, milestones, streaks, the Fan Card | Loyalty |
| Roles, permissions, assignment | Sending the email that carries a code | Notification |
| Sessions and their revocation | Storing an avatar file | Media |
| One-time codes and their purpose | Anything a member has done | The module that owns the doing |

The first row is the one most likely to be violated, because the join date
is sitting right there on the user row. It is standing, not identity.
Identity publishes `MemberRegistered`; loyalty records what it means.

## Current state

Four things block the first line of module code.

| Blocker | Blocks |
| --- | --- |
| No GraphQL starter in `pom.xml` | Every resolver |
| No Flyway migration | The application does not start at all |
| No `docker-compose.yml` | A local database and cache |
| No ArchUnit or Testcontainers dependency | Every proof in spec 11 |

Spec 09 closes all four. It is first for that reason.

## The transport changed, so parts of the reference design do not carry

The reference backend is REST with per-route metadata, problem-details
errors, URL versioning and a request dispatcher. This one is GraphQL. The
audit records what that deletes and why, so the question is not reopened
every time someone notices the gap.
