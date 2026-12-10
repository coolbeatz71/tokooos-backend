# Architecture

Three ideas at once, each answering a different question.

| Idea | Question it answers | Unit |
| --- | --- | --- |
| Modular monolith | What may talk to what | The module |
| Clean Architecture | Which way dependencies point | The layer |
| Vertical slice | How a feature is laid out | The use case |

## Module boundaries

A module exposes two surfaces and hides everything else.

| Package | Visibility | Holds |
| --- | --- | --- |
| `contract` | public | Interfaces and DTOs another module may call synchronously |
| `events` | public | Records another module may listen to |
| `internal` | package-private | Everything else |

Rules:

- A class in `internal` is declared without `public` unless the compiler
  forces otherwise. If it has to be public to be used elsewhere, it belongs
  in `contract`.
- Modules never share entities. A contract carries identifiers and plain
  data.
- A module depending on another at compile time depends on its `contract`,
  never on a class under its `internal`.
- Prefer listening to an event over calling a contract. A call couples the
  caller to the callee's availability; an event does not.

## Layer direction

| Layer | May depend on | May never depend on |
| --- | --- | --- |
| `domain` | the shared kernel, and the persistence mapping annotations | Spring, GraphQL, any provider, `infrastructure`, any other module |
| `application` | domain, shared, other modules' contracts | infrastructure, any concrete provider, Spring Data |
| `infrastructure` | domain, application ports | another module's internals |

**The one deliberate deviation from strict Clean Architecture:** entities
live in `domain` and carry their persistence mapping annotations. Strict
Clean would keep the domain free of them and pay for a second model plus a
mapper per aggregate. That trade is not worth it here: the annotations are
a mapping declaration, not a framework runtime, and the second model would
be thirty classes of delegation that exist only to satisfy a rule.

What is *not* deviated from: `domain` imports no Spring type, no provider
client, and nothing from `infrastructure`, and the application layer never
sees a Spring Data type.

### How the application avoids Spring Data

The port is declared with the methods the use cases need. The Spring Data
interface in `infrastructure` extends it:

- the port names only the capability, so interface segregation holds
- the adapter is an interface with no body, so there is nothing to write
- the handler injects the port and never sees the framework

This is what keeps the boundary free rather than expensive.

A port is a narrow interface defined by the code that uses it, named for
the capability (`EmailSender`, `MediaStore`), not for the technology.
Infrastructure provides the adapter. Neither references the other; the
configuration class is the only place both names appear.

### Which tier a port is declared in

Almost all of them sit in `application`, because almost all of them exist
for a use case. The repository is the exception, and it is split:

| Tier | Declares | Because |
| --- | --- | --- |
| `domain` | `RepositoryPort`: find, exist, save, delete, by identity | How an aggregate is stored and loaded belongs beside the aggregate. It names no failure and no provider |
| `application` | `SharedRepository extends RepositoryPort`: the specification reads and the page | A rule and a page are things a use case composes, not properties of the aggregate |

A module's own port extends `SharedRepository` and adds its lookups. The
provider interface mixes in the Spring Data one, which is why neither side
is written by hand.

One consequence worth stating, because it looks like an omission:
`RepositoryPort` puts no bound on its aggregate type. A bound changes what
`save` erases to, and the provider interface a module mixes in then stops
satisfying it. Only an aggregate root is given a repository; that is a rule
here, not a constraint the compiler holds.

## Vertical slices

One package per use case, holding everything that use case needs: the
command or query, the handler, the validator, the resolver or controller
method, the request and response types.

```
article/
├── admin/     publisharticle, submitarticle, rejectarticle
└── client/    getarticle, listarticles
```

Why the scope folders exist: an authorisation annotation must not be the
only thing separating a fan from an editor's capability. The split is
structural so the difference is visible in the file tree.

Package names are lowercase with no separators, which is Java convention.
Where a name runs past two words and stops being readable, split it into a
deeper package rather than writing `listpendingsubmissions`.

## What this architecture refuses

| Refused | Why |
| --- | --- |
| A resolver reading a repository directly | The layer rule would be bypassable |
| A `common` or `util` module that grows | It becomes the coupling it was meant to prevent |
| Entities crossing a module boundary | Contracts carry identifiers and plain data |
| A service that exists only to forward a call | A layer that adds nothing is noise with a name |

## Enforcement

Every rule above is an ArchUnit test or it is a preference. When adding a
rule, add its test in the same change:

- Modules respect boundaries: `ApplicationModules.of(...).verify()`
- `domain` imports no framework package
- `shared` names no module
- Every entity with a soft-delete column carries its restriction annotation
- Every resolver method returns a DTO type, never an entity
