---
paths:
  - "src/**/*.java"
---

# Java style

## Documentation

Javadoc and inline comments have their own rule: see `documentation.md`.
It loads with this one.

## Layout

Four spaces, never tabs, and 120-column lines. The Spotless profile in
`eclipse-formatter.xml` is the authority; run `./mvnw spotless:apply`
instead of aligning anything by hand. See `formatting.md` for the rest.

## Naming

| Thing | Convention |
| --- | --- |
| Package | lowercase, no underscores, no camel case |
| Class, record, interface, enum | PascalCase, filename matches exactly |
| Port interface | Named for the capability: `EmailSender`, `MediaStore`. Never an `I` prefix |
| Method, field, parameter | camelCase |
| Constant | UPPER_SNAKE_CASE |
| Database column | snake_case |
| Use case class | Prefixed with its scope: `AdminPublishArticleHandler`, `ClientListArticlesHandler`. The package is not prefixed |
| Boolean | A short transitive verb: `isPublished`, `hasEntries`, `canTransitionTo`. Name the state, not the decision |

## Language

| Rule | Why |
| --- | --- |
| Records for DTOs, commands, queries, events | Immutable, equal by value, no boilerplate |
| `final` on fields and on classes not designed for extension | States the intent the language otherwise leaves open |
| Sealed interfaces for closed type hierarchies | Makes the switch exhaustive and the compiler the reviewer |
| Pattern matching over instanceof chains | Fewer branches and no cast |
| `Optional` as a return type only | Never a field, never a parameter |
| Text blocks for multi-line strings | Readable, and no escaping |
| No wildcard imports | A rename should not silently resolve to a different type |
| No fully qualified names inline | Add the import. Fall back only on a genuine collision |
| No `var` where the type is not obvious from the right-hand side | Readability wins over brevity |

## Lombok

Available, and used narrowly.

| Allowed | Forbidden |
| --- | --- |
| `@RequiredArgsConstructor` on Spring beans | `@Data` anywhere, and especially on an entity |
| `@Slf4j` | `@AllArgsConstructor` on an entity |
| `@Builder` on a DTO with many fields | `@EqualsAndHashCode` on an entity |

`@Data` on a JPA entity generates `equals`, `hashCode` and `toString` over
every field, which loads lazy relations and breaks identity. Entities define
`equals` and `hashCode` on their identifier, by hand.

## Exceptions and nulls

- A load-then-check reads as a nullable load and an explicit `if` that
  throws. Never a ternary or an inline throw expression hiding the guard.
- A handler never throws inline. Either the repository exposes an
  `...OrThrow` guard or a message factory owns the throw, so the message
  and its key live in one place.
- Catch a specific exception or none. A bare `catch (Exception e)` that logs
  and continues hides the next incident.
- Never `printStackTrace`. Never `System.out`. Log through the logger.
