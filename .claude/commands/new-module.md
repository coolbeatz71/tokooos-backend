---
description: Create a new module with its package structure, schema, and architecture test coverage
argument-hint: <module-name>
---

Create the `$1` module.

Before writing anything, answer these in one short paragraph and wait for
confirmation if any answer is unclear:

1. What does this module own that no existing module owns? If the answer
   overlaps an existing module, the work probably belongs there.
2. What does it expose in `contract`, and what does it publish in `events`?
3. What does it depend on, and could an event replace the dependency?

Then create:

```
com.tokooos.$1
├── contract
├── events
└── internal
    ├── domain
    ├── application
    └── infrastructure
```

| Step | Detail |
| --- | --- |
| Schema | One Flyway migration creating the `$1` schema. No foreign key leaves it |
| Entities | Package-private under `internal.domain`. Audit columns and the soft-delete flag if the product withdraws this data |
| Ports | Declared in `application`, named for the capability |
| Configuration | One `@Configuration` class only if something needs construction logic. Component scanning covers the rest |
| Architecture test | Add the module to the boundary verification so the new package is actually checked |

Do not add the module to any shared enumeration, constant list, or registry.
If something needs to know every module's name, that thing is wrong.
