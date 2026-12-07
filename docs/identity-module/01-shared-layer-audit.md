# Shared Layer Audit

What identity actually consumes, what the reference design has that does
not carry over, and what is deferred with its trigger. Specs 01 to 04 build
only the first column.

## The reference layering, folder by folder

The reference design splits the shared code into five compilation units
with a strict one-way dependency chain. The chain is the point: each unit
can only see the ones below it, and the compiler enforced it.

```
    kernel                zero dependencies, zero packages
      ↑
    domain abstractions   sees the kernel only
      ↑
    application           sees both. Abstraction packages only, no provider
      ↑
    infrastructure        sees application. Persistence, cache, scheduler, driver
      ↑
    presentation          sees infrastructure. The web framework
```

What each unit was really doing, and where it lands here:

| Reference unit | What it really held | Java home |
| --- | --- | --- |
| **Kernel** (`Shared.Domain`) | What an entity, an aggregate, a domain event and a rule violation *are*. Audit fields. The audit actor enum. Nothing about storing or finding them | `shared.kernel` |
| **Domain abstractions** (`BuildingBlocks.Domain`) | The repository contract and the specification pattern: how a domain object is *found*, expressed without naming a database | `shared.domain` |
| **Application** (`BuildingBlocks.Application`) | Handler contracts, decorators, the failure taxonomy, paging, typed configuration, the current actor, domain event publishing, route metadata | `shared.application` |
| **Infrastructure** (`BuildingBlocks.Infrastructure`) | Repository base, unit of work, save interceptors, the outbox, cache, scheduled jobs, per-module registration and mapping | `shared.infrastructure`, minus the outbox, which Modulith owns |
| **Presentation** (`BuildingBlocks.Presentation`) | Exception-to-response strategies, rate-limit builders and policy constants, authorisation policies, framework wiring extensions, middleware, log redaction | `shared.presentation` |

### Why the kernel and the domain abstractions are two units, not one

This looks like a distinction without a difference until you read the
dependency arrow. A module's **domain layer** depends on the kernel, and
must not acquire the notion of a repository: finding things is the
application layer's concern, and an aggregate that knows how it is fetched
has the dependency pointing the wrong way.

Keeping them separate is what makes that enforceable. Merging them would
put the repository contract in reach of every entity.

### The one honest regression

In the reference design those five units are separate compilation units, so
the chain above is a **compile error** when violated. Here they are packages
in one jar, and a package can see any other package in the same jar.

| | Reference | Here |
| --- | --- | --- |
| Layer boundary | Enforced by the compiler | Enforced by an architecture test |
| Violation found | At build time, always | At build time, only while the test runs |

The mitigation is to make the architecture gate part of the build rather
than a suite someone can skip (spec 11). Splitting into Maven modules would
restore compile-time enforcement and is the escape hatch if the test
proves insufficient, but it is not worth four extra build units on day one.

### Folder-by-folder

| Reference folder | Did | Becomes |
| --- | --- | --- |
| `Shared.Domain/*` | Entity, aggregate, domain event, aggregate root marker | `shared.kernel` |
| `Shared.Domain/Exceptions` | The rule violation carrying a stable code and positional arguments | `shared.kernel.rule` |
| `Shared.Domain/Constants` | Locale constants | `shared.kernel`, only the ones identity needs |
| `BuildingBlocks.Domain/IRepository` | Identity reads, existence probes, tracked load, staging. **Never commit** | `shared.domain.RepositoryPort`, minus staging. See below |
| `BuildingBlocks.Domain/Specifications` | Composable criteria, with both a query form and an in-memory evaluation | `shared.domain.Specification` |
| `Application/CQRS` | Command, query, handler and request markers; cacheable and rate-limited markers | `shared.application.handler` |
| `Application/Decorators` | Validation, logging, caching and rate limiting wrapped around every request | `shared.application.aspect`, as aspects |
| `Application/Services` | Dispatcher, domain event publisher and registry, processed-event store, current actor | `shared.application`, minus the dispatcher |
| `Application/Exceptions` | The failure taxonomy and the rule-problem catalogue | `shared.application.failure` |
| `Application/Pagination` | Paginated request and result | `shared.application.paging`, plus a cursor shape |
| `Application/Configurations` | Typed environment schema and per-concern records, validated at boot | `shared.application.config` |
| `Application/Persistence` | Unit of work, unique-constraint detector | Unit of work is deleted. Detector moves to `shared.infrastructure` |
| `Application/Metadata` | Route metadata, one per endpoint | Deleted. There are no routes |
| `Application/DTOs` | An auditable DTO base carrying the audit fields outward | `shared.application`, as a record component |
| `Infrastructure/Repositories` | The repository base over the context | `shared.infrastructure.persistence` |
| `Infrastructure/interceptors` | Save interceptors filling audit fields and dispatching domain events | `shared.infrastructure.persistence`, as entity listeners |
| `Infrastructure/Outbox` | Outbox entity and configuration, processed-event store, replay job | **Deleted.** Spring Modulith's event publication registry does all four, maintained upstream |
| `Infrastructure/Cache` | Two-level cache with a cross-instance backplane | `shared.infrastructure.cache` |
| `Infrastructure/Jobs` | The scheduled job contract | `shared.infrastructure.job` |
| `Infrastructure/Seed` | Seeding host service and the seeder contract | Flyway reference data. A startup runner only where logic is needed |
| `Infrastructure/BaseModule`, `ModuleOptions`, `ModuleMappings` | Per-module registration: its context, schema, interceptors and mappers | Component scanning. One configuration class per module only where construction logic exists |
| `Presentation/Exceptions/Handlers` | A strategy per exception type producing a problem response | `shared.presentation.error`, one mapper to GraphQL error codes |
| `Presentation/Builders/RateLimit` | Fixed-window, sliding-window and token-bucket builders, and partitioning | `shared.presentation.ratelimit` |
| `Presentation/Constants/RateLimit` | A constants file per bucket | `shared.presentation.ratelimit`, as configuration rather than constants |
| `Presentation/Constants/Authorization` | Role and account-status policies | `shared.presentation.auth` |
| `Presentation/Extensions` | Versioning, routing, documentation, localisation, validation, scheduler wiring | Mostly deleted. What remains is Spring configuration |
| `Presentation/Logging` | Search-query redaction | `shared.presentation`, kept and widened: identity has more to redact |
| `Presentation/Middleware` | Not-found and documentation middleware | Deleted. One endpoint |
| `Presentation/Services` | The current actor read from the request | `shared.presentation`, implementing the application port |

### Two contracts that change shape, not just package

**The repository drops its staging methods.** The reference contract
carried `Add`, `Update` and `Remove` and deliberately excluded commit,
because the module's unit of work owned the commit so one handler could
mutate several aggregates and commit once. Here `@Transactional` on the
handler is that boundary, and a managed entity is flushed without being
told. `Update` has no meaning and would invite a call that does nothing.
`save` and `delete` remain; `update` does not.

**The specification keeps both halves.** The reference interface had a
query form and an in-memory evaluation, and both are used: the first by the
repository, the second to assert a rule without touching the database. The
Java form keeps both for the same reason.

## What identity consumes

| Shared capability | Used by | Spec |
| --- | --- | --- |
| Entity and aggregate root with audit fields | Every aggregate | 01 |
| Domain event and the rule exception with stable codes | 13 events, every domain guard | 01 |
| Specification composition | Session and member queries | 01 |
| Command, query and handler contracts | All 25 slices | 02 |
| Validation, logging, caching and rate-limit aspects | All 25 slices | 02 |
| The failure taxonomy | Error mapping at the edge | 02, 04 |
| Cursor and offset paging | Session lists, admin member lists | 02 |
| Current actor and clock | Authorisation, auditing, expiry | 02 |
| Typed configuration | Database, security, mail, web | 02, 09 |
| Repository base and the port pattern | 4 aggregates | 03 |
| Auditing listener | Every table | 03 |
| Soft deletion | Roles and permissions only | 03 |
| Event publication registry | 13 events | 03 |
| Unique constraint translation | Email, session token, role name | 03 |
| Two-level cache with invalidation | Role permissions, signing keys | 03 |
| Scheduled jobs | Outbox dispatch, session reaping, code reaping | 03 |
| Error mapping, scalars, connections | The whole surface | 04 |
| Rate-limit buckets | Four buckets, named in spec 04 | 04 |
| Query depth and complexity limits | The whole surface | 04 |

Nothing else. If a spec below introduces a shared type not in this table,
the table is wrong or the type does not belong in `shared`.

## Gone, because the transport changed

| Reference building block | Why it is gone |
| --- | --- |
| Route metadata, one file per endpoint | A GraphQL schema is self-describing. There is no route to annotate, and the field's own description is the documentation |
| HTTP routing registration extensions | One endpoint. There is nothing to register |
| API documentation generation and its middleware | The schema is the document, introspectable by every client tool |
| URL versioning | The schema is additive forever. A version in a path is a second schema to maintain |
| Problem-details responses and their handler strategies | Errors are typed entries in a GraphQL extension. Every response is HTTP 200 |
| Resource-not-found middleware | A mistyped field fails schema validation before any resolver runs |

Route metadata is the largest deletion by volume in the reference design,
and the one most likely to be rebuilt by habit. Do not.

## Gone, because the framework provides it

| Reference building block | Replaced by |
| --- | --- |
| The outbox: entity, configuration, processed-event store, replay job | Spring Modulith's event publication registry |
| Module boundary tests written by hand | `ApplicationModules.verify()` |
| Unit of work, with its interface, registration and constructor ordering rule | `@Transactional` on the handler |
| Request dispatcher | Direct injection of the handler into its resolver. See spec 02 |
| Handler decorators registered by hand | Aspects over the handler interfaces |
| Service registration modules | Component scanning, with configuration classes only where construction logic exists |
| Manual scope creation for background work | A transactional scheduled method |

The dispatcher deserves its reason stated, because removing it is a
departure rather than a translation. It existed so decorators could wrap
every request. Spring intercepts without that indirection, so the
dispatcher would buy nothing and cost a lookup, a registration, and a layer
of stack trace. The handler interfaces stay: an aspect needs a pointcut,
and a reader needs to see which side of CQRS a class is on.

## Deferred, with the trigger that brings it in

| Not built | Trigger |
| --- | --- |
| Search indexing | The content module's first searchable type |
| Media storage port | The first upload, which belongs to media |
| Read-model projection base | The first feed, which belongs to content |
| Subscription transport and presence | The first live moment |
| Localised **content** storage | A second language for member-facing content. Identity needs localised messages, which is message resolution and is in spec 04 |
| An export framework | Identity exports sessions: one query, one format. A framework for one case is a guess |
| A general audit log | A requirement naming who may read it and how long it is kept |

## Never, on purpose

| Not built | Why |
| --- | --- |
| A global constants class | It becomes the file every module edits and the merge conflict every release |
| A shared DTO library | Each module owns its shapes. A shared DTO couples two modules through a third place |
| A `BaseService` or generic CRUD service | What is genuinely identical is already a repository call, and the rest was never identical |
| A shared enumeration of roles, statuses or kinds | They belong to the module whose domain defines them |
| An event bus of our own | The outbox plus the framework's publication is the mechanism, maintained upstream |
| A shared validation rule library | A rule shared between two domains is a coincidence until a third proves otherwise |
