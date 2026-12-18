# tokooos-backend

[![Build](https://github.com/coolbeatz71/tokooos-backend/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/coolbeatz71/tokooos-backend/actions/workflows/build.yml)
[![Unit Tests](https://img.shields.io/codecov/c/github/coolbeatz71/tokooos-backend/main?flag=unit&label=Unit%20Tests)](https://app.codecov.io/github/coolbeatz71/tokooos-backend/flags?flags%5B0%5D=unit)
[![Integration Tests](https://img.shields.io/codecov/c/github/coolbeatz71/tokooos-backend/main?flag=integration&label=Integration%20Tests)](https://app.codecov.io/github/coolbeatz71/tokooos-backend/flags?flags%5B0%5D=integration)
[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=coolbeatz71_tokooos-backend&metric=alert_status&branch=main)](https://sonarcloud.io/summary/new_code?id=coolbeatz71_tokooos-backend&branch=main)
[![Maintainability](https://sonarcloud.io/api/project_badges/measure?project=coolbeatz71_tokooos-backend&metric=sqale_rating&branch=main)](https://sonarcloud.io/summary/new_code?id=coolbeatz71_tokooos-backend&branch=main)

Tokooos is a home for one artist's fanbase. Not a feed people subscribe to, a place they belong to. Members read and watch what the artist publishes, and they also take part: polls that decide real things, rooms where they talk to each other, moments they attend together, and a Fan Card that records how long they have been here and what they have done.

This repository is the backend. One Spring Boot application, one GraphQL endpoint, one database, with the modules living inside a single deployable jar.

## 🚀 Getting Started

### Prerequisites

- [Java 25](https://adoptium.net/temurin/releases/?version=25), one installation used by the editor and the build alike
- [Docker](https://www.docker.com/) for the database, the cache and the integration tests
- An editor: [Visual Studio Code](https://code.visualstudio.com/) or [IntelliJ IDEA](https://www.jetbrains.com/idea/)

You do not need Maven. The wrapper in this repository pins the version.

### ⚡ Quick Setup

```bash
# Install the git hooks, once per clone
./scripts/setup.sh

# Copy the template and fill it in. The .env file is never committed
cp .env.template .env

# Start the database and the cache
docker compose up -d

# Build and run both test suites
./mvnw verify
```

### 💡 Development Workflow

1. 🚀 **Run setup**: `./scripts/setup.sh`, first time only
2. 🌿 **Create a branch**: following the naming rules below
3. 💻 **Write the change**: the editor formats on save, through `.editorconfig`
4. 💾 **Commit**: the pre-commit hook formats the staged Java and checks spelling
5. 📤 **Push**: the pre-push hook refuses a protected branch or a bad name
6. 🔄 **Open a pull request**: the template asks for what a reviewer needs

## Git Workflow

### Branch Structure

#### Main branch (`main`)

The `main` branch is always releasable. It is the single source of truth for what the application currently is, and nothing is pushed to it directly.

#### Releases

Releases are not branches here. [release-please](https://github.com/googleapis/release-please) watches `main`, keeps one release pull request open, and rewrites it as work lands. Merging that pull request is the release: it writes the version into `pom.xml`, writes the changelog, tags the commit and publishes the notes.

Versions follow [Semantic Versioning](https://semver.org/), computed from the commit history rather than chosen by hand:

- **MAJOR** when a commit carries a `BREAKING CHANGE` footer
- **MINOR** for a `feat`
- **PATCH** for a `fix`

A feature committed as `chore` never reaches a release, which is why the commit type matters more than it looks.

#### Feature branches

All work happens on a branch named for what it is.

**Pattern**: `^(feat|fix|chore|docs|style|refactor|perf|test|build|ci|revert)/[a-z0-9]+(-[a-z0-9]+){0,2}$`

**Branch types**:

- `feat/`: something that was not there before
- `fix/`: something that was broken
- `chore/`: tooling, configuration, dependencies
- `docs/`: written content
- `style/`: formatting only
- `refactor/`: same behaviour, different shape
- `perf/`: same behaviour, faster or lighter
- `test/`: tests only
- `build/`: the build itself
- `ci/`: pipeline configuration
- `revert/`: undoing an earlier change

**Examples**:

- `feat/member-sign-in`
- `fix/expired-code`
- `chore/engineering-setup`
- `docs/identity-specs`

Three words after the slash is the cap. A longer name stops being read, and the pull request carries the detail anyway.

### Workflow Rules

1. **Branch from `main`** and rebase against it while the work is open
2. **One file per commit**, each message describing that file alone, so five files give five changelog lines instead of one repeated five times
3. **Merge through a pull request**, never directly
4. **Release by merging the bot's pull request**, when you decide it is time

### Best Practices

- Keep a branch to one feature or one fix
- Write the commit subject as the changelog line it will become
- Let the gates run before asking for review
- Say what failed rather than reporting work as done

## Development Environment Setup

### Code Formatting

Four spaces, everywhere, in every language. `.editorconfig` states it and the build enforces it for Java.

The formatter is [Spotless](https://github.com/diffplug/spotless) running the Eclipse engine, configured in `eclipse-formatter.xml`: four spaces, 120 column lines, and doc comments left exactly as they were written.

```bash
# Format every Java file
./mvnw spotless:apply

# Check without changing anything, which is what the build runs
./mvnw spotless:check
```

### 🛡️ Code Quality and Git Hooks

Two hooks are installed by `./scripts/setup.sh`.

| Hook | Does |
| --- | --- |
| `pre-commit` | Checks spelling across the staged files, formats staged Java, and stages what it rewrote |
| `pre-push` | Refuses a direct push to `main`, `develop` or `master`, and refuses a branch name that breaks the pattern |

Both skip what they have nothing to look at, so a documentation commit does not pay for a Maven start up.

Before asking for review, run the same gates the pipeline runs:

```bash
# Formatting, CRAP, and the dependency scan
./scripts/precheck.sh --all

# What CodeQL, Sonar and Trivy found on the last pipeline run
./scripts/ci-findings.sh
```

### 📋 Code Style Standards

| Rule | |
| --- | --- |
| Indentation | Four spaces, never tabs |
| Line length | 120 columns |
| Documentation | Every type, method, field and constant carries a Javadoc block |
| Comments | Inline comments are rare, one line, and say something the code cannot |
| Naming | Packages lowercase, types PascalCase, ports named for the capability rather than the technology |

The full conventions live in `.claude/rules/`, split by topic. They are written for the coding agent and read perfectly well as a style guide.

## Testing

Four suites, told apart by the class name.

| Suite | Proves | Class name | Command |
| --- | --- | --- | --- |
| Unit | A method works | `*Test` | `./mvnw test` |
| Integration | It is wired in | `*IT` | `./mvnw verify` |
| Architecture | The structure holds | `*ArchitectureTest` | `./mvnw test` |
| End to end | A journey works | `*E2EIT` | `./mvnw verify` |

A unit test proves a method works. An integration test proves the method is used, which is the only way to catch code that is written but never reached.

The integration suite carries its own database through Testcontainers, so it needs Docker running and nothing else.

## Quality Gates

| Tool | Asks | Blocks on |
| --- | --- | --- |
| Spotless | Is it formatted | Any drift |
| CRAP | Is this method complex and untested at once | A breach in a file the change touched |
| SonarQube Cloud | Is it smelly, duplicated or buggy by rule | The quality gate on new code |
| CodeQL | Can an attacker reach it | A new alert |
| Trivy | Is a dependency vulnerable | High and critical with a published fix |
| Codecov | Did coverage fall | The patch target, per suite |

CRAP is complexity weighed against coverage. The threshold is `crap.threshold` in `pom.xml`, currently 8. Debt that predates a branch is reported but never blocks it, so only a breach in a file you touched stops the build.

Coverage is reported per suite rather than as one number. High unit coverage with near zero integration coverage means the code is not wired in, which is a defect in the source rather than a missing test.

## Architecture

```
com.tokooos
├── <module>
│   ├── contract        what other modules may call
│   ├── events          what other modules may listen to
│   └── internal        package private, invisible outside
│       ├── domain          entities, value objects, rules
│       ├── application     one package per use case
│       └── infrastructure  persistence and provider adapters
└── shared                  the kernel every module may use
```

Three ideas at once: a modular monolith decides what may talk to what, Clean Architecture decides which way dependencies point, and a vertical slice decides how one feature is laid out. The specifications in `docs/` explain each, and `docs/identity-module/` covers the first module in detail.

Every boundary above is an architecture test. A violation fails the build rather than a review.

## Project Documentation

| Where | What |
| --- | --- |
| `docs/identity-module/` | The shared layer and the first module, specified before being built |
| `.claude/rules/` | The conventions, split by topic |
| `CLAUDE.md` | What a coding agent needs to know on arrival |
| The parent repository | The product itself: what Tokooos is and why |
