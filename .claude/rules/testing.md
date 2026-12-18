---
paths:
  - "src/test/**"
---

# Testing

**A unit test proves a method works. An integration test proves the method
is used.** Only the second can catch dead code, which is its most valuable
job.

## Four suites

| Suite | Proves | Needs | Class name | Runs under |
| --- | --- | --- | --- | --- |
| **Unit** | A method works | Nothing | `*Test` | Surefire, in `test` |
| **Integration** | It is wired in | A container | `*IT` | Failsafe, in `verify` |
| **Architecture** | The structure holds | Nothing | `*ArchitectureTest` | Surefire |
| **End to end** | A whole journey works | A container | `*E2EIT`, tagged `e2e` | Failsafe |

**The suffix is the suite.** A test named `*Tests` runs in neither, which
is a silent skip and the worst outcome available. Surefire includes
`**/*Test.java` only; Failsafe includes `**/*IT.java` only.

Run them with:

```
./mvnw test                        unit and architecture
./mvnw verify                      everything
./mvnw verify -DskipUnitTests=true integration and end to end only
./mvnw test -Dtest=SomeTest        one class
```

## Layout

Test packages mirror `src/main/java` exactly, so a test sits in the same
package as the thing it tests. Two packages are not mirrors:

```
src/test/java/com/tokooos
├── identity/...            mirrors src/main, both suites
├── shared/...              mirrors src/main, both suites
├── architecture/           the rule classes
├── e2e/                    journeys that cross modules
├── testsupport/            base classes, container fixtures, stubs
└── testdata/               constants and object factories, one package per module
```

| Package | Holds |
| --- | --- |
| `testsupport` | The abstract bases every integration test extends, the container definition, the stubs that stand in for external providers, and the seeding helpers |
| `testdata` | Named constants and factories that build valid aggregates. One subpackage per module, so identity's factories are not content's |

A fixture or a factory is never declared inside a test class. Two tests
needing the same valid member is the trigger to move it to `testdata`.

## The rule the build cannot enforce

In a project built from separate compilation units, a unit test physically
cannot reference the web layer. Here every test shares one classpath, so
nothing stops a unit test from booting Spring except a rule.

**An architecture test asserts that no `*Test` class imports
`org.springframework.boot.test`, Testcontainers, or a repository.** Without
it, the unit suite silently grows a container dependency and stops being
fast, and the distinction at the top of this file quietly stops being true.

## Unit tests

No Spring context, no database, no HTTP. Construct the object and call it.

Own these exhaustively, because integration deliberately skips them:

- Domain guards and every state transition, including the no-op branches
- Validator rules and their boundaries
- Handler orchestration with mocked ports
- Message and error factories
- Specification predicates

A value object's constructor guard is unit tested. Never delete a
defensive guard to chase a coverage number.

## Integration tests

An integration test reaches its target through a real entry point. There
are exactly two:

1. **A real request** against a running application with a real database.
2. **A real bean resolved from the context**, exercising the real adapter.

Inside the integration suite it is forbidden to:

- Construct a handler, validator, entity, or specification directly. That
  is a unit test in the wrong folder
- Mock a repository or the entity manager. External providers are the only
  thing stubbed
- Use reflection to reach a private member
- Build a context by hand to assert a bean is registered

The database is a container, wired by service connection rather than by a
connection string in a properties file. One container is shared by the
whole suite rather than started per class, because start-up dominates the
run time.

## A test that cannot fail is worse than no test

**Before writing any test, answer in one sentence: what change to
`src/main` would make this fail?** If the only answer is "deleting the line
it calls", the test proves nothing and must not be written. It costs a
file, a name, a review and a run, and it buys a number.

Worse, it is actively harmful: it reports a class as covered, so the next
reader believes its behaviour is pinned when nothing is pinned at all.

The failures to recognise, all of which have been written in this
repository and removed again:

| Shape | Why it is theatre |
| --- | --- |
| `assertThat(new X("m")).hasMessage("m")` on a type that only calls `super(message)` | Asserts that the language works |
| `assertThat(failure).isInstanceOf(RuntimeException.class)` | Asserts an `extends` clause the compiler already enforces |
| `assertThat(Enum.valueOf("A")).isEqualTo(Enum.A)` | Asserts the JDK |
| `assertThat(values()).containsExactly(A, B)` | Pins an order nothing depends on, and fails when a legitimate third value is added |
| A limit repeated in the test (`isLessThanOrEqualTo(64)`) | Narrowing the real limit leaves the test green. Read the limit from the code instead |
| A getter asserted to return what its constructor was handed, alone in its own test | Only earns its place when a sibling could be returned by mistake |

**The number is never the reason.** Reaching for a test because a report
shows a gap is how every row above got written. A class with no behaviour
has nothing to unit test, and the honest answer is that it is covered when
the code that uses it is tested.

Three ways to turn a weak test into a real one, in order of preference:

1. **Assert the contract, not the plumbing.** Not "the constructor stored
   the message" but "no failure reaches the edge with a blank message, and
   none of them names a package".
2. **Read the constraint from the code.** Pull the column length off the
   mapping annotation rather than repeating the number.
3. **Prove the thing that could silently go wrong.** Not "an `and` of two
   true rules is true" but "the right side is never asked once the left
   side refused", which is what breaks when somebody writes `&` for `&&`.

One parameterised test over a family beats one thin test per member. A new
member joins the source method and inherits the rules.

## Coverage is a signal, not a target

High unit coverage with near-zero integration coverage on the same class
means the code is not wired into the application. That is a defect in
`src/main`, not a missing test.

The correct response, in order:

1. Search `src/main` for callers. Only its own definition and its bean
   registration? It is dead.
2. Either wire it up, which is usually right, or delete it.
3. Only then write the integration test that drives the newly wired path.

Never close that gap by constructing the object inside the integration
suite. It turns green the exact metric that was warning you, and the dead
code ships.

## The tests this stack specifically needs

| Test | Catches |
| --- | --- |
| Architecture rules | A module reaching into another's internals, a domain class importing Spring, an application class importing Spring Data, shared naming a module |
| Query count per list endpoint | N+1, which is the most common production bug on this stack |
| Schema compatibility against the previous version | A field removed or narrowed, which breaks installed apps |
| Every soft-deletable entity carries its restriction | A new entity leaking withdrawn rows |
| Transaction boundary on the entry point | Self-invocation, which fails silently |
| No unit test imports the test framework's Spring support | A unit suite that quietly became an integration suite |

## Naming

A test name is a sentence about behaviour, not a label.
`ordersByPublicationTimeDescending`, not `testList`. Long names are fine;
a comment explaining what the test does is not.

The class name carries the suite and the subject:

| Class | Is |
| --- | --- |
| `EmailTest` | Unit, on the `Email` value object |
| `ClientSignInHandlerTest` | Unit, on the handler with mocked ports |
| `ClientSignInIT` | Integration, driving the real mutation |
| `LayerDependencyArchitectureTest` | An architecture rule |
| `AuthenticationFlowE2EIT` | A journey across modules |
