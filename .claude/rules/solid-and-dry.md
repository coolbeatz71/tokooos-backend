# SOLID and DRY, concretely

Principles stated as what they look like in this codebase, not as
definitions.

| Principle | What it means here | The smell when it is broken |
| --- | --- | --- |
| **S**ingle responsibility | One package per use case, one handler in it | A handler with branches on a mode or type parameter |
| **O**pen/closed | A `List<NotificationChannel>` is injected; adding a channel adds a class and changes nothing | A `switch` over an enum that grows every release |
| **L**iskov | Ports are behavioural (`EmailSender.send`), small and honest | An implementation that throws `UnsupportedOperationException` |
| **I**nterface segregation | `ArticleRepository` declares the four methods the module needs | A port extending `JpaRepository`, inheriting thirty methods nobody wanted |
| **D**ependency inversion | Ports in `application`, adapters in `infrastructure`. The repository is the one exception: what it offers by identity is declared in `domain`, beside the aggregate | An application class importing a driver, client, or `jakarta.persistence` |

The interface segregation point carries real weight here. Declare the port
in `application` with the methods the use cases need, and let the Spring
Data interface in `infrastructure` implement it. The application never sees
the thirty inherited methods, and the port stays a description of what this
module does.

## DRY, and the line where it becomes coupling

| Share | Never share |
| --- | --- |
| `shared/domain`: aggregate root, domain event, specification | Entities between modules. Pass identifiers and DTOs |
| `shared/application`: command, query, paged result, clock | A "common service" that grows a method per caller |
| `shared/web`: error shape, authentication plumbing, pagination envelope | DTOs between modules. Each module owns its own shape |
| Message keys and error codes per module | One global constants class |

The rule that keeps `shared` honest: **shared code may not know any
module's name.** It is enforceable, and an ArchUnit test does enforce it.

Two warnings about DRY, because both failures are common and opposite:

| Failure | What it looks like | What to do |
| --- | --- | --- |
| Premature sharing | Two slices look similar on day one, get a shared base class, then diverge and the base grows flags | Duplicate until the third occurrence, then extract what is genuinely identical |
| Copy by habit | The same validation rule written in four slices, each slightly different | Move it to the domain, where a rule belongs, not to a utility class |

Duplication inside the domain is a defect. Duplication between two slices
is usually cheaper than the coupling that removes it.
