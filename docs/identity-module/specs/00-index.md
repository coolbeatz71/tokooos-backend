# Identity Module and Shared Layer — Backend Implementation Specs

Read [../00-overview.md](../00-overview.md) first for the *why* and the
scoping rule, and [../01-shared-layer-audit.md](../01-shared-layer-audit.md)
for what is deliberately absent. This index is the *how*. Work in the order
below: each spec assumes the ones before it.

| # | File | Covers |
| --- | --- | --- |
| 01 | [01-shared-kernel.md](01-shared-kernel.md) | `shared.kernel` and `shared.domain`: the two innermost tiers. Entity, aggregate, domain event, rule violation, specification, repository port |
| 02 | [02-shared-application.md](02-shared-application.md) | `shared.application`, tier three: handler contracts, aspects, failure taxonomy, paging, current actor, clock, typed configuration |
| 03 | [03-shared-infrastructure.md](03-shared-infrastructure.md) | `shared.infrastructure`, tier four: port-to-Spring-Data pattern, auditing, soft deletion, the Modulith event publication registry, constraint translation, cache, jobs |
| 04 | [04-shared-presentation.md](04-shared-presentation.md) | `shared.presentation`, tier five: error mapping, message resolution, scalars, connections, actor resolution, authorisation, rate limits, query cost |
| 05 | [05-identity-domain.md](05-identity-domain.md) | Aggregates, value objects, state transitions, domain events, rule codes |
| 06 | [06-identity-ports-and-contract.md](06-identity-ports-and-contract.md) | Password hashing, token issuing, refresh lineage, code delivery, client parsing, and the module contract |
| 07 | [07-identity-auth-slices.md](07-identity-auth-slices.md) | Register, verify, sign in, refresh, sign out, one-time codes, password reset and change |
| 08 | [08-identity-account-and-session-slices.md](08-identity-account-and-session-slices.md) | Profile, member administration, session listing, revocation and export |
| 09 | [09-identity-roles-and-permissions.md](09-identity-roles-and-permissions.md) | Role and permission model, assignment slices, permission caching and invalidation |
| 10 | [10-schema-configuration-and-tooling.md](10-schema-configuration-and-tooling.md) | Flyway migrations, the `identity` schema, typed configuration, build dependencies, local containers |
| 11 | [11-testing-strategy.md](11-testing-strategy.md) | Unit and integration split, architecture tests, the tests this stack specifically needs |
| 12 | [12-verification-checklist.md](12-verification-checklist.md) | Full build, suite and manual sweep across specs 01 to 11 |

Spec 10 is listed tenth but **implemented first**: nothing starts without a
migration, the GraphQL starter and a local database. Everything else
follows the numbering.

## How a spec is marked done

Every spec ends with a **Definition of done**: the acceptance items, the
suites, and the three analysers.

| Rule | |
| --- | --- |
| Only the `code-reviewer` agent ticks a box | Run it with `/review <NN>`, after the code is written |
| A box is ticked from a command run in that session | Never from reading, never from a previous run |
| A spec is done when **every** box is ticked | Then, and only then, its line below is ticked |
| "No data" is never "no findings" | An analyser that has not run on the branch leaves its box empty |

The three analysers are not interchangeable with the test suite. Green
tests with a failing quality gate, an open CodeQL alert, or a CRAP breach
in a touched file is **not done**.

## Global progress

- [ ] 10 — Schema, configuration and tooling (do this first)
- [ ] 01 — Shared kernel and domain abstractions
- [ ] 02 — Shared application
- [ ] 03 — Shared infrastructure
- [ ] 04 — Shared presentation surface
- [ ] 05 — Identity domain
- [ ] 06 — Identity ports and contract
- [ ] 07 — Authentication slices
- [ ] 08 — Account and session slices
- [ ] 09 — Roles and permissions
- [ ] 11 — Testing strategy
- [ ] 12 — Verification

## Ground rules (apply to every spec)

- **Nothing enters `shared` that identity does not use.** The consuming
  table in the audit is the whitelist. A type that is not in it belongs in
  the module.
- **Shared code may not name a module**, in an import, a string or a
  comment. An architecture test enforces it and fails the build.
- **Module boundaries are verified by Spring Modulith**, not by hand.
  `ApplicationModules.verify()` reads the real package graph; a
  hand-written boundary test duplicates it and drifts from it.
- **`internal` is package-private.** A class another module needs belongs
  in `contract` or `events`. If it has to be public to be used elsewhere,
  it is in the wrong package.
- **The domain imports no Spring type.** Persistence mapping annotations
  are allowed, framework types are not, and `infrastructure` is never
  imported inward.
- **A handler never throws inline.** A repository guard or a message
  factory owns the throw, so the rule code and its message live together.
- **A rule failure is a domain concern.** Code above the domain that
  throws a rule exception is a rule written in the wrong layer.
- **Time comes from the injected `Clock`.** Nothing reads the wall clock.
- **Every list field gets a query-count assertion when it is written**, not
  later. N+1 is the most common production failure on this stack.
- **Tests follow [11-testing-strategy.md](11-testing-strategy.md).** A unit
  test proves a method works; an integration test proves it is used.
- **A new shared rule ships with the architecture test that enforces it**,
  in the same change. Otherwise it is a preference.
