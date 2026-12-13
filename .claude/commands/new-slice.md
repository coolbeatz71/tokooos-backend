---
description: Scaffold a vertical slice in a module, with its handler, port usage, resolver and tests
argument-hint: <module> <aggregate> <admin|client> <usecase>
---

Create a vertical slice: `$1` module, `$2` aggregate, `$3` scope, `$4` use
case.

Target package:

```
com.tokooos.$1.internal.application.$2.$3.$4
```

Create, in that package and nowhere else:

| File | Shape |
| --- | --- |
| The command or query | A record. A command for a write, a query for a read |
| The handler | One public method. Constructor injection. `@Transactional` on the write path, read-only on the query path |
| The validator | Only if the input has rules the type system does not express |
| The resolver method | Thin: validate, delegate, map. Returns a DTO declared here |
| The response DTO | Owned by this slice, never shared with another |

Then:

1. If the handler needs something outside the module, add a **port** to the
   module's `application` layer named for the capability, and the adapter
   under `infrastructure`. Do not import a client, driver, or another
   module's internal class.
2. If the slice reads or writes another module's data, use that module's
   `contract` or publish an event. Never a cross-module repository call.
3. Write the unit test for the handler with mocked ports, covering every
   branch including the early returns.
4. Write the integration test driving the real entry point against a real
   database. If the use case is a list, include a query-count assertion.
5. Run `./mvnw test -Dtest='*$4*'` and report the actual result.

Prefix every class name with the scope: `Admin...` or `Client...`. The
package itself is not prefixed.

Stop and say so if the module does not exist yet; creating a module is
`/new-module`, which has decisions this command does not make.
