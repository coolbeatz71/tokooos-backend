---
description: Audit list and field resolvers for N+1 queries and missing batch loading
allowed-tools: Read, Grep, Glob, Bash(./mvnw*)
---

Find the N+1s before they reach production.

1. Find every resolver that returns a collection, and every field resolver
   on a type that appears inside one.
2. For each, determine how the relation is loaded: an entity graph, a join
   fetch, a projection, a batch loader, or nothing. Nothing is the defect.
3. For each list endpoint, check whether a test asserts a query count. A
   list endpoint without one is incomplete.
4. Report a table: resolver, what it loads, how it loads it, whether a
   count test exists.
5. Propose the fix for the worst one, and write the query-count test for it
   if asked.

The rule being enforced: a field resolver called once per element in a list
goes through a batch loader. Twenty feed items must not become twenty
queries.
