# Formatting

**Four spaces. Every file a person edits, in every language.**

| | |
| --- | --- |
| Indentation | Four spaces, never tabs |
| Line endings | LF |
| Encoding | UTF-8 |
| Final newline | Always |
| Trailing whitespace | Trimmed, except in markdown where two trailing spaces are a line break |

This holds for Java, XML, JSON, YAML, properties, shell, Python, SQL and
markdown alike. `.editorconfig` states it and the build enforces it for
Java through the Spotless profile in `eclipse-formatter.xml`.

Two exceptions, neither of them a preference:

| Exception | Why |
| --- | --- |
| Generated files: `mvnw`, `mvnw.cmd`, anything under `target/` | Rewritten by their tool on the next run. Never hand-format them |
| Dart, in the mobile repository | `dart format` hard-codes two spaces, has no setting for it, and rewrites every file it touches |

When editing an existing file whose indentation is wrong, fix the lines the
change touches rather than reformatting the whole file: a diff that is
entirely whitespace hides the change inside it.

Run `./mvnw spotless:apply` rather than aligning Java by hand.
