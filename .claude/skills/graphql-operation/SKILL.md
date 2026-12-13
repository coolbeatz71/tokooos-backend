---
name: graphql-operation
description: Add or change a GraphQL query, mutation, subscription, or type in this backend. Use when touching the schema, a resolver, a batch loader, or anything a client consumes.
---

# Adding a GraphQL operation

The schema is the contract between the backend and two clients that
release on different schedules. The app's old binaries stay installed for
months, so the schema is additive forever.

## Decide first

| Question | If the answer is |
| --- | --- |
| Is this a read or a write? | A read is a query, a write is a mutation returning a payload |
| Does it change for a staff role only? | It belongs in an admin-scope slice, with its own package |
| Does the client need it live? | A subscription, which means the transport, authentication and reconnection apply |
| Does it return a list? | Cursor pagination, and a batch loader for every field resolver on the element type |

## The sequence

1. **Write the schema first.** The `.graphqls` file is the contract; the
   Java follows it. Every type exposes a stable `id`, enumerations are
   closed, nullability is deliberate.
2. **Check compatibility.** Adding a field or a type is safe. Removing
   one, renaming one, making a nullable field non-null, or narrowing an
   enum is not. If the change is one of those, deprecate instead and say
   so.
3. **Create the slice.** The resolver lives beside its handler, in the use
   case package, scoped `admin/` or `client/`.
4. **Write the resolver thin.** Validate, delegate to the handler, map to
   a DTO the slice owns. No repository call, no transaction, no business
   rule, and never an entity as a return type.
5. **Batch every field resolver.** A field resolver on a list element is
   called once per element. Without a batch loader, twenty items are
   twenty queries. This is part of writing the field, not an optimisation
   for later.
6. **Authorise on the method**, remembering it is the second line of
   defence; the package split is the first.

## Errors

Every response is HTTP 200. A failure is a typed entry in the error
extension, classified so a client can act on it: not found, forbidden,
validation, conflict, internal. An internal message or a stack trace never
reaches a client, and neither does a database constraint name.

## Tests to write, not to skip

| Test | Proves |
| --- | --- |
| Integration, real request | The operation is wired, not merely written |
| Query count, for any list | No N+1, which is the most common bug on this stack |
| Schema compatibility | No field was removed or narrowed |
| Unit, on the handler | Every branch including the early returns |

## What never goes through GraphQL

Uploads (a mutation hands out a destination, the bytes go straight there,
a second mutation confirms), health probes, provider webhooks, and share
pages read by crawlers.
