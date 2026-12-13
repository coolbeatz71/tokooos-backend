---
paths:
  - "src/**/*.java"
---

# Design patterns

A catalogue indexed by the problem, not by the pattern name. Reach for one
when the problem below actually appears. A pattern applied before the
problem exists is cost without a buyer.

## When this happens, use this

| The problem showing up | Pattern | What it looks like here |
| --- | --- | --- |
| A `switch` or `if` chain over a kind that grows each release | **Strategy** | An interface per behaviour, injected as a `List`, each implementation declaring what it handles |
| The same cross-cutting concern wrapping every handler: logging, timing, validation, caching | **Decorator**, as an aspect | An `@Aspect` around the handler, or a `@Primary` wrapper bean. Never copy-paste into each handler |
| Building an aggregate with many optional fields and invariants to check | **Factory method** on the aggregate | `Article.draft(...)` as a static method, the constructor private. An object cannot exist in an invalid state |
| Query criteria recombined in several places | **Specification** | A composable predicate object, tested on its own, used by the repository |
| An entity whose legal transitions are a table everyone must respect | **State**, as an enum | Each constant declares the states it may move to. An illegal transition is a method call that returns false, not a bug that reaches the database |
| Something outside the application that the domain must not know about | **Port and adapter** | An interface in `application` named for the capability, an implementation in `infrastructure` |
| A shape another system owns that does not match the domain | **Adapter** | A class in `infrastructure` whose only job is translation. The domain shape never bends to a provider's |
| Several steps that must all happen or none | **Unit of work**, which here is `@Transactional` | Never a hand-rolled one. The framework owns it |
| A state change that other modules must learn about | **Domain event** plus the **outbox** | Published in the same transaction as the change, delivered afterwards, retried until acknowledged |
| Writes and reads with genuinely different shapes | **CQRS**, lightly | A command handler and a query handler. Separate models only where the read genuinely differs, not everywhere by default |
| A read that no aggregate answers well | **Read model** | A projection maintained by events, rebuildable from the owning tables, never a source of truth |
| A chain of optional handling steps | **Chain of responsibility** | Rare. Usually a `List` of strategies is simpler and easier to test |

## Patterns to be suspicious of

| Pattern | Why it usually appears | What is usually better |
| --- | --- | --- |
| **Singleton**, hand-written | Habit from another language | A Spring bean already is one |
| **Service locator** | Avoiding a constructor parameter | A constructor parameter. If there are too many, the class does too much |
| **Abstract base class with template methods** | Two implementations looked similar once | Composition. An inherited hook is harder to test and impossible to reuse elsewhere |
| **Generic `BaseService<T>`** | A wish to write the CRUD once | Nothing. CRUD that is genuinely identical is a repository call, and the rest was never identical |
| **Mapper interfaces everywhere** | Tidiness | A static `from`/`to` method near the type that owns the shape |
| **Event sourcing** | Confusion with domain events | Domain events. Event sourcing is a different commitment and the product has not asked for it |

## The test that decides

Before introducing an abstraction, name the second implementation. If it
does not exist and is not on the roadmap, the abstraction is speculation
and the concrete class is the better code.

The exception is a port across a boundary the architecture already
declares: media storage, email, push delivery, search. Those are abstracted
on day one because the boundary is the point, not because a second
implementation is planned.
