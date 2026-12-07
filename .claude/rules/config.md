---
paths:
  - "src/main/resources/*.properties"
  - "src/test/resources/*.properties"
  - "pom.xml"
---

# Configuration and build

## Properties, never YAML

Configuration is `.properties`. This is a project decision, not a default
to drift from.

| Rule | Why |
| --- | --- |
| Every value that differs per environment reads from the environment with a local default | A fresh checkout runs against the local containers with no secret present |
| No credential is ever committed, in any form, including a test fixture | A committed secret is a rotation, not a cleanup |
| Configuration is bound to a typed record and validated at startup | A missing value fails the boot, not the first request that needs it |
| Never inject the raw configuration object into a service | The service then depends on a key name instead of a value |

Four properties are load-bearing and must not be changed casually:

| Property | Why it is set |
| --- | --- |
| `spring.jpa.open-in-view=false` | Re-enabling it hides N+1 until production |
| `spring.jpa.hibernate.ddl-auto=validate` | Flyway owns the schema |
| `spring.threads.virtual.enabled=true` | Blocking code is the intended style here |
| `spring.jackson.serialization.write-dates-as-timestamps=false` | Clients parse ISO 8601, and epoch millis would be a breaking wire change |

## Dependencies

| Rule | |
| --- | --- |
| Versions come from the Spring Boot parent | Adding an explicit version is how a transitive conflict starts |
| A new dependency is a decision | Name what it replaces and why the standard library or the framework does not cover it |
| Long-term support releases only | Upgrade deliberately, never automatically |
| Never comment a `pom.xml` section with a separator | Group related entries with a blank line |

Before pinning any version, check the current release rather than
recalling one.

## Build

`./mvnw clean verify` is the gate. It must include, as part of the build
rather than as a step someone remembers: formatting, static analysis,
architecture tests, unit and integration tests, coverage, and a dependency
vulnerability check.

The architecture gate is the one that makes the module boundaries real.
Without it they are preferences, and they erode in the first busy week.
