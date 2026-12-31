# Tokooos backend

Spring Boot modular monolith. One GraphQL endpoint, one database, modules
inside one deployable jar.

| | |
| --- | --- |
| Java | 25 |
| Spring Boot | 4.2.0 |
| Build | Maven wrapper, `jar` packaging |
| Config | `.properties`, never YAML |
| Database | PostgreSQL, Flyway owns the schema |
| API | GraphQL. Not REST |

The product documentation lives in the parent repository under `docs/`.
Read it before arguing with a design decision here; most of them are
explained there rather than in code.

## Commands

| Task | Command |
| --- | --- |
| Build | `./mvnw clean verify` |
| Test | `./mvnw test` |
| One test | `./mvnw test -Dtest=ClassName#methodName` |
| Run | `./mvnw spring-boot:run` |
| Dependency tree | `./mvnw dependency:tree` |

Never invoke a globally installed `mvn`. The wrapper pins the version.

## Package layout

```
com.tokooos
├── <module>
│   ├── contract        PUBLIC   what other modules may call
│   ├── events          PUBLIC   what other modules may listen to
│   └── internal        PRIVATE  package-private, invisible outside
│       ├── domain          entities, value objects, rules, domain events
│       ├── application     vertical slices, one package per use case
│       └── infrastructure  persistence, provider adapters
└── shared                  the kernel every module may use
```

Modules: `identity`, `content`, `artist`, `engagement`, `community`,
`moment`, `loyalty`, `challenge`, `media`, `notification`, plus `shared`.

Inside `application`, every use case is its own package, scoped
`admin/` or `client/`:

```
content/internal/application/article/admin/publisharticle/
```

## The rules that are never negotiable

1. `internal` is package-private. A class another module needs belongs in
   `contract` or `events`, never exported from `internal`.
2. `shared` may not know any module's name. Not in an import, not in a
   string, not in a comment.
3. `domain` imports nothing from Spring, Jakarta Persistence, or
   `infrastructure`.
4. Beans are stateless. A field on a `@Service` is shared by every
   concurrent request.
5. Constructor injection only. Field injection is never acceptable.
6. Entities never leave a transaction. Controllers and resolvers return
   DTOs.
7. Time comes from an injected `Clock`. `Instant.now()` in application code
   is a bug.
8. Nothing is created by `ddl-auto`. Flyway owns the schema, forward only.
9. Four spaces, never tabs, in every file a person edits, whatever the
   language. `./mvnw spotless:apply` does it for Java.
10. A test states what edit to `src/main` would make it fail. One that
    only fails if its own call is deleted is not written, whatever a
    coverage report says.
11. Every type, method, field and constant carries a Javadoc block saying
    what it is or does, in two or three lines. It describes the code and
    addresses nobody: no "we", no "you", no history, no AI. Inline
    comments are rare, one line, and state a rule the code cannot.

Each of these is enforced by an ArchUnit test or a hook. If one is not yet
enforced, write the test rather than trusting the rule.

## Where the detail lives

`.claude/rules/` holds the full conventions, split by topic. Rules with a
`paths:` header load automatically when a matching file is touched, so the
Java style rules arrive with the first `.java` file and the migration rules
with the first `.sql` file. Nothing needs to be read manually.

| Rule | Loads |
| --- | --- |
| `architecture.md` | Always |
| `solid-and-dry.md` | Always |
| `commits.md` | Always |
| `formatting.md` | Always |
| `documentation.md`, `java-style.md`, `design-patterns.md`, `concurrency.md` | With any `.java` file |
| `persistence.md` | With entities, repositories, infrastructure |
| `graphql.md` | With schema files and resolvers |
| `testing.md` | With anything under `src/test` |
| `migrations.md` | With anything under `db/migration` |
| `config.md` | With `.properties` or `pom.xml` |

## Known gaps, as of now

The project is a skeleton: one application class, no modules yet.

| Gap | Note |
| --- | --- |
| No GraphQL starter in `pom.xml` | The product is GraphQL. `spring-boot-starter-graphql` has to be added before the first resolver |
| No Flyway migration | The application will not start until `V1__*.sql` exists |
| No ArchUnit, Testcontainers, or JaCoCo | The rules above are unenforced until these are added |
| No `docker-compose.yml` | Postgres, Redis and Typesense need to run locally |

Say so plainly when work is blocked on one of these rather than working
around it.

## Releasing

release-please is configured. It watches `main`, keeps **one** release pull
request open, and rewrites it as work lands. Merging that pull request is
the release: it writes the version into `pom.xml`, writes `CHANGELOG.md`,
tags, and publishes the notes.

| Thing | Who does it |
| --- | --- |
| The version number | The commit types since the last release. `fix` patch, `feat` minor, `BREAKING CHANGE` major |
| `CHANGELOG.md` | Generated. Never edited by hand |
| The tag and the release notes | The bot, on merge of its pull request |
| The next `-SNAPSHOT` in the pom | A second small pull request after each release. Maven convention, not a misfire |

**A commit subject becomes a public release note**, so write it as one. The
`git-commit` skill is the authority on that.

## Committing

Use the `git-commit` skill. It is the authority on the message format and
on which type maps to which version bump, and it carries a validator to run
before each commit. One file per commit, each message describing that file
alone.

## Working agreements

- Never push, open a pull request, or touch the remote unless the message
  asking for the work says to.
- Never report work as finished before both suites and `precheck --all` have
  passed on exactly the files as they now stand. Every other gate fires on a
  commit or a push, so work that is neither sits unexamined and gets called
  done. `./scripts/verify-gate.sh` is the check, and a stop hook runs it.
- Never push or open a pull request for a spec before `code-reviewer` has run
  on that branch. It runs last, not eventually: a review after the pull
  request is open is a review of something already being read by somebody
  else. `./scripts/review-gate.sh` is the check, and the pre-push hook runs
  it.
- Never mention AI, Claude, or an assistant in a commit message or a pull
  request description.
- Report what was actually run. A test that was not executed is not a
  passing test.

## Quality gates

Three analysers, each answering a different question.

| Tool | Asks | Blocks |
| --- | --- | --- |
| **SonarQube Cloud** | Is this code smelly, duplicated, or buggy by rule | The quality gate on new code |
| **CodeQL** | Can an attacker reach this | A new security alert |
| **CRAP** | Is this method complex *and* untested | A breach in a file this change touches |
| **Trivy** | Is a dependency or the image vulnerable | High and critical with a published fix |

CRAP is `complexity^2 * (1 - coverage)^3 + complexity`, computed by the
`crap-java` Maven plugin and gated by `scripts/crap-gate.sh`. The split is
deliberate: the plugin fails on any breach anywhere, which would block
whoever next touches a file that was already bad, so the gate decides what
actually stops a change.

The threshold is `crap.threshold` in `pom.xml`, currently **8.0**, which is
what the tool calls a hard gate. A method with cyclomatic complexity 3 and
no coverage already breaches it.

```
./mvnw verify                      run both suites, merge coverage, report
./scripts/precheck.sh              format, CRAP on changed files, dependencies
./scripts/precheck.sh --all        every method, not only the changed ones
./scripts/precheck.sh --staged     exactly what a commit is gated on
./mvnw crap-java:check             the raw tool, fails on any breach anywhere
```

Both suites record to their own data file and `verify` merges them into one
report. Never gate on a single suite: a method reached only through a real
request reads as untested and invents a breach.

`./scripts/coverage-comment.sh` builds the coverage comment a pull request
carries, reading both suites' JaCoCo reports and listing what each one alone
leaves uncovered. Codecov's own comment is off, because a merged view cannot
show that difference.

`./scripts/ci-findings.sh` reads back what CodeQL, Sonar and Trivy found in
the last CI run, because neither CodeQL nor Sonar can run locally. The
reviewer agents and `/review` run all of this before reporting, so a review
is grounded in what the analysers said rather than in reading alone.

Each spec under `docs/` ends with a **Definition of done** covering its
acceptance items, both suites, the architecture gate, CRAP, SonarQube and
CodeQL.

`code-reviewer` is the gate. It runs **last**, after the other agents have
written the code, through `/review <NN>`. It runs the suites and the three
analysers, reviews what they cannot see, and is the only agent permitted to
tick a box, and only from a command it ran in that session. Every other
agent reports and ticks nothing.

A commit is blocked when the staged change fails the gate. Set
`SKIP_PRECHECK=1` to bypass deliberately, and say so when you do.

Three gates, each at the moment the one before it cannot reach:

| Gate | Fires on | Refuses |
| --- | --- | --- |
| `precheck.sh` | A commit, and a write | A staged change that breaks format, CRAP or dependencies |
| `verify-gate.sh` | Finishing a turn | Edited code that no suite and no precheck has seen |
| `review-gate.sh` | A push | Work `code-reviewer` has not looked at |

The middle one exists because the other two sit at a commit and a push.
Work that is neither was reported as done while nothing had run on it, more
than once. Each takes an environment variable to bypass deliberately:
`SKIP_PRECHECK`, `SKIP_VERIFY`, `SKIP_REVIEW`. Using one is a decision to
say out loud, which is the difference between skipping and forgetting.

Two rules that are easy to get wrong and expensive to get wrong:

2. **Debt that predates the branch is reported, never blocking.** Only a
   breach in a file this change touches stops it. A missing diff means the
   comparison failed, which is reported as such rather than attributed to
   whoever is standing there.
