---
paths:
  - "src/main/resources/graphql/**"
  - "src/**/*Resolver*.java"
  - "src/**/*Controller*.java"
  - "src/**/*.graphqls"
---

# GraphQL

One endpoint, one schema, two clients: the staff dashboard and the mobile
app. Fields a staff role may use are protected by authorisation, not by
living on a different server.

## Schema

Schema-first. The `.graphqls` files are the contract and the Java follows
them, not the reverse. A schema generated from annotations drifts toward
exposing the persistence model, which is exactly what must not happen.

| Rule | Why |
| --- | --- |
| **Additive forever** | Old app binaries stay installed for months. A field may be added or deprecated, never removed or redefined |
| Every type exposes a stable `id` | The client cache normalises by identity. A type without one silently stops being cached |
| Nullability is deliberate | Non-null means the server guarantees it for the life of the schema |
| Enumerations, never free strings | Content kind, workflow state and role are closed sets |
| Mutations return a payload | So an error and the updated entity travel together |
| Pagination is cursor-based | The feed grows at the head; offsets duplicate and skip |
| A mixed feed is a union | Each kind keeps its own shape rather than a lowest common denominator |

Deprecation is the only removal mechanism, and a deprecated field stays
until telemetry shows no old binary asks for it.

## Resolvers

- A resolver is a thin entry point. It validates, delegates to the handler
  for that slice, and maps the result. No business logic, no repository
  call, no transaction.
- The resolver lives in its slice, beside the handler it calls.
- Return types are DTOs declared by the slice. Never an entity.
- Authorisation is declared on the method, and the admin and client scopes
  are already separate packages, so the annotation is the second line of
  defence rather than the only one.

## The N+1 problem, in its GraphQL form

A field resolver on a list is called once per element. Without batching,
twenty feed items produce twenty queries.

Every field resolver that loads anything goes through a batch loader. This
is not an optimisation to add later; a list field written without one is
incomplete.

## What does not go through GraphQL

| Route | Why |
| --- | --- |
| File upload | No binary type in the specification. A mutation returns an upload destination, the bytes go straight there over plain HTTP, a second mutation confirms |
| Health probes | The orchestrator needs a status code, not a parsed body |
| Provider webhooks | The caller chooses the URL and the shape |
| Share pages | Crawlers read meta tags and never execute a query |

## Errors

Every response is HTTP 200. Failures are typed entries in the error
extension, classified so a client can act: not found, forbidden,
validation, conflict, internal. A stack trace or an internal message never
reaches a client.

## Subscriptions

Load-bearing here, not decorative: countdowns, listening parties, live
question queues and poll results are all subscriptions. They run over a
separate transport with their own authentication, reconnection and backoff.

Server time is authoritative for anything counting down. The client
corrects for its own clock skew rather than trusting itself.
