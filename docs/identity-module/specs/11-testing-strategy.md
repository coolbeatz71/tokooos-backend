# Spec 11 — Testing Strategy

## Goal

What is tested where, and what each layer proves. Follows
[../../../.claude/rules/testing.md](../../../.claude/rules/testing.md); this
spec adds what is specific to identity.

## Four suites, and how they are kept apart

| Suite | Proves | Needs | Class name | Runs under |
| --- | --- | --- | --- | --- |
| **Unit** | A method works | Nothing | `*Test` | Surefire, in `test` |
| **Integration** | It is wired in | A container | `*IT` | Failsafe, in `verify` |
| **Architecture** | The structure holds | Nothing | `*ArchitectureTest` | Surefire |
| **End to end** | A whole journey works | A container | `*E2EIT`, tagged `e2e` | Failsafe |

The suffix is the suite, and Surefire and Failsafe include nothing else. A
class named `*Tests` runs in **neither**, which is a silent skip rather
than a failure.

```
src/test/java/com/tokooos
├── identity/...            mirrors src/main, both suites
├── shared/...              mirrors src/main, both suites
├── architecture/           the rule classes
├── e2e/                    journeys that cross modules
├── testsupport/            base classes, container fixture, stubs, seeding
└── testdata/               constants and factories, one package per module
```

`testsupport` and `testdata` exist because the alternative is every test
building its own valid member, which then drifts. Two tests needing the
same fixture is the trigger to move it there, not the third.

### The property this layout cannot keep

In the reference design each suite is its own compilation unit, so a unit
test **cannot** reference the web layer: the project graph forbids it.
Here all test code shares one classpath.

| | Reference | Here |
| --- | --- | --- |
| A unit test booting the framework | Impossible to compile | Possible, and fast to write by accident |
| Enforcement | The project graph | One architecture test |

So the rule is a test: **no `*Test` class imports
`org.springframework.boot.test`, Testcontainers, or a repository.** It is
the same trade as the shared layer, and the same mitigation: the gate runs
in the build.

## The difference in one line

**A unit test proves a method works. An integration test proves the method
is used.** Only the second can catch dead code, and that is its most
valuable job.

## Unit tests

No Spring context, no database, no HTTP. These own, exhaustively:

- Every value object guard, including the rejecting cases (spec 05)
- Every state transition, including illegal ones and no-op branches
- Handler orchestration with mocked ports, every branch including early
  returns
- Validator rules and their boundaries
- Specification predicates
- Each cross-cutting aspect in isolation

**A value object guard is never deleted to raise a coverage number.** If a
line is provably unreachable, exclude it with a stated reason rather than
reaching it by reflection.

## Integration tests

Reach the target through a real entry point. Exactly two exist: a real
GraphQL request against a real database, or a real bean resolved from the
context exercising a real adapter.

Forbidden inside the integration suite:

- Constructing a handler, validator, entity or specification directly.
  That is a unit test in the wrong folder, and it turns green the exact
  metric that was warning someone
- Mocking a repository or the entity manager. External providers are the
  only thing stubbed
- Reflection to reach a private member
- Building a context by hand to assert a bean is registered

The database is a container wired by service connection, not a connection
string in a properties file, and **one container is shared by the whole
suite**: start-up dominates the run otherwise. Packages mirror
`src/main/java`.

## Architecture tests

Every rule in these specs is a test or it is a preference.

### What Spring Modulith verifies for free

`ApplicationModules.of(ApiApplication.class).verify()` reads the real
package graph and fails on:

- a module reaching into another module's internals rather than its
  exposed packages
- a cyclic dependency between modules
- a dependency on a module that does not exist

That one call replaces the hand-written boundary tests, and it cannot drift
from the code because it *is* the code's graph.

`Documenter` generates C4 component diagrams and a module canvas from the
same graph. Run it in the test suite so the diagrams regenerate rather than
rot.

### What Modulith does not check, and ArchUnit must

ArchUnit arrives with Modulith at 1.5.1 and is used directly for the rules
below, because they are about layers and types rather than module
boundaries.

| Rule | Spec |
| --- | --- |
| Nothing under `shared` names a module | 01 |
| `domain` imports no Spring type, provider or `infrastructure` | 01, 05 |
| `application` imports no Spring Data type | 02 |
| No class outside `identity` imports `identity.internal` | 06 |
| No `*Test` class imports Spring's test support, Testcontainers or a repository | 11 |
| `contract` exposes no entity type | 06 |
| Every entity with a soft-delete column carries its restriction | 03 |
| Every command handler is transactional, every query handler read-only | 02 |
| No resolver or controller returns an entity type | 03 |

The architecture gate runs in the build, not as a suite someone can skip.
Prove it by introducing a violation and watching the build fail; an
unproven gate is not a gate. Prove both kinds: a module violation for
Modulith, and a layer violation for ArchUnit.

## The tests this stack specifically needs

| Test | Catches |
| --- | --- |
| Query count on every list field | N+1, the most common production failure on this stack |
| Schema compatibility against the previous version | A removed or narrowed field, which breaks installed apps |
| **Every admin field requires its role** | One unannotated admin mutation is a privilege escalation. Enumerate the schema; do not sample |
| **Every client mutation ignores an identifier in its input** | The most common privilege escalation in an API of this shape |
| Identical responses for unknown email and wrong password | An enumeration oracle |
| Time-dependent behaviour with a moved clock | Expiry, lockout and lifetime arithmetic |
| A publication exists after commit and not after rollback | The atomicity guarantee itself |
| The same event delivered twice is acted on once | Idempotency, which at-least-once delivery requires |
| An incomplete publication is resubmitted after a restart | That the registry actually recovers, rather than that it is configured |

The two bold rows are enumeration tests, not sampled ones. They walk the
schema and assert a property of every field, so a new mutation added next
year is covered the day it appears.

### Module tests

`@ApplicationModuleTest` boots one module with its dependencies stubbed,
which is faster than a full context and proves the module stands on its own
rather than on a neighbour it forgot it was using.

`PublishedEvents` asserts which events an interaction produced, and 2.2.0
adds asserting that an event was **not** published. Both matter for
identity: `PasswordChanged` must be raised on a reset, and
`RefreshTokenReplayDetected` must not be raised on a normal refresh.

## Coverage

A signal, never a target. High unit coverage with near-zero integration
coverage on the same class means the code is not wired in: a defect in
`src/main`, not a missing test.

The response, in order: search `src/main` for callers; if the only
references are its definition and its bean registration, it is dead; wire
it up or delete it; only then write the integration test that drives the
newly wired path.

**Never close that gap by constructing the object inside the integration
suite.**

## CRAP

The gate is `crap-java` against the merged JaCoCo report, scoped to changed
files, at threshold 8.0. Pass both suites' data files: a method reached
only through a real request reads as untested when unit coverage is read
alone, and the gate invents a breach in code that is covered.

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
