---
description: Verify module boundaries, layer direction, and the structural rules that have tests
allowed-tools: Bash(./mvnw*), Read, Grep, Glob
---

Run the architecture gate and report what it actually found.

1. Run the architecture and module verification tests. If they do not exist
   yet, say so plainly and stop; do not substitute a manual review for a
   missing gate.
2. Separately, check by inspection the rules that have no test yet:
   - a class under `internal` declared `public` without needing to be
   - anything in `shared` naming a module, in an import or a string
   - a class under `domain` importing Spring, a provider, or `infrastructure`
   - a class under `application` importing a Spring Data type
   - a resolver or controller returning an entity type
   - field injection anywhere
   - an entity with a soft-delete column and no restriction annotation
   - `@Transactional` invoked from inside the same class
3. For each finding: the file and line, the rule it breaks, and the
   smallest change that fixes it.
4. For each rule checked by inspection, propose the ArchUnit test that
   would catch it next time, and offer to write it.

Report nothing as passing that was not actually executed.
