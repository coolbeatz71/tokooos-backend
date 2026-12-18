---
paths:
  - "src/**/*.java"
---

# Documentation

Java's equivalent of XML documentation is **Javadoc**: a `/** ... */` block
above the element, with `@param`, `@return` and `@throws` tags.

| XML doc | Javadoc |
| --- | --- |
| `<summary>` | The first sentence of the block. No tag |
| `<param name="x">` | `@param x` |
| `<returns>` | `@return` |
| `<exception cref="T">` | `@throws T` |
| `<inheritdoc />` | `{@inheritDoc}`, or no block at all on an `@Override` |
| `<see cref="T" />` | `{@link T}` |
| `<c>code</c>` | `{@code code}` |
| `<remarks>` | Another sentence in the same block, only for a caller-facing constraint |

## What carries a doc block

Everything a person opens: every class, record, interface and enum; every
method, public and private alike; every field, constant and enum constant.

One exception: an `@Override` that adds nothing to the contract it
implements carries no block. Repeating the parent's sentence is worse than
silence, because the two then drift.

## Shape

**Always the multiline block form. Never collapse a block onto one line,
however short it is.** A one line `/** ... */` is the single most common
drift away from this file, and it reads as a different style sitting beside
every other block.

```java
/**
 * The dotted, stable identifier of the rule that refused the operation.
 */
private final String code;
```

A block opens with **one summary line**, then a blank comment line, then a
`<p>` paragraph that adds what the summary could not carry. The `<p>` tag
sits on its own line, which is what the formatter produces.

```java
/**
 * Entry point of the API application.
 *
 * <p>
 * Bootstraps Spring Boot and initializes the application context, including
 * component scanning and auto-configuration. The {@code com.tokooos} package is
 * the root for scanning, so modules are organized as subpackages beneath it.
 */
```

| Element | Budget |
| --- | --- |
| Class, record, interface, enum | A summary line, plus one `<p>` paragraph of two or three lines |
| Method | A summary line. A `<p>` paragraph only when the call has a consequence the signature does not show |
| Field, constant | One sentence, no paragraph |
| Enum constant | One short phrase |
| `@param`, `@return`, `@throws` | One short phrase. Not a sentence, no full stop needed |

A second `<p>` paragraph is allowed where the subject genuinely has two
separate things to say. A third is a sign the class does too much.

| Rule | |
| --- | --- |
| The summary line is a single sentence that ends with a full stop | It is what tooling shows in a list |
| A paragraph explains the consequence, not the mechanism | How Spring works is Spring's documentation |
| `{@code ...}` wraps any identifier, package or literal | It reads as code and links where the tooling can |
| Tags come last, after a blank comment line | `@param`, then `@return`, then `@throws` |

When editing a file whose blocks are shorter than this, bring them up to
the shape as part of the change. When they run longer, cut the paragraph,
not the summary.

## Voice

**A doc block explains what the code is or does. It is not addressed to
anyone.**

| Never | Because |
| --- | --- |
| "We", "our", "let us" | There is no author in documentation |
| "You", "your", "note that", "keep in mind" | It is not addressed to a reader |
| "This method...", "This class..." | The reader can see what it sits above. Start with the verb or the noun |
| "Here we...", "In this implementation..." | Narration of the writing, not of the code |
| "As requested", "as discussed", "per the spec" | A conversation leaking into a file |
| "Previously...", "changed from...", "now also..." | History belongs in the commit and the pull request |
| "TODO", "FIXME", "HACK" | Either fix it or open an issue. A comment is not a tracker |
| "Simple", "just", "obviously", "easy" | It is not simple to whoever hits the bug |
| Any mention of AI, a model, an assistant or a prompt | Never, anywhere in the repository |

**Write the third person, present tense, declarative.** Start a class block
with a noun phrase and a method block with a verb.

Good:

```java
/**
 * A login session for one authenticated device.
 * A session expires on its own or is revoked deliberately.
 */
public final class Session extends AggregateRoot {

    /**
     * The hashed refresh token for this session.
     * The raw token is never stored.
     */
    private String refreshTokenHash;

    /**
     * Revokes the session and records why.
     * A session already revoked is left untouched.
     *
     * @param reason why the session ended
     * @return true when this call changed the status
     */
    public boolean revoke(RevokeReason reason) { ... }
}
```

Bad, and why:

```java
/**
 * This class represents a Session entity which we use to track user logins.
 * Note that you should call revoke() when you want to end it.
 * Previously this was handled by the UserEntity but we moved it here.
 */
```

Four faults in three lines: it addresses a reader, it narrates its own
history, it says "this class" above a class, and it instructs rather than
describes.

## What never goes in a doc block

- Design rationale or architecture narration. That is the pull request.
- How another component uses this one. That is the other component's doc.
- A restatement of a specification, or a reference to one by number.
- Benchmark numbers, dates, ticket identifiers, or author names.

## Inline comments

**The first rule is to not need one.** A longer, more precise name beats a
short name with a comment explaining it. An extracted method with a clear
name beats a comment introducing a block.

When one is genuinely necessary, it states a constraint the code cannot:

- **Exactly one line.** Never wrapped onto a second, never a paragraph.
  This is the rule broken most often, because a reason that needs two lines
  feels worth two lines. It is not: shorten it, or the reason belongs in
  the pull request.
- **A few words.** It names the reason, not the mechanism.
- Placed directly above the line it concerns.
- Never narrates what the next line does.
- Never cites a document, ticket or specification identifier.
- Never explains why a change is correct, or what it used to be.
- Never a decorative separator.
- A comment the author deleted stays deleted.

Good:

```java
// Status is checked after the password, or a refusal reveals the account exists.
if (!user.isActive()) {
```

Bad:

```java
// Check if the user is active
if (!user.isActive()) {
```

The first states a rule that is invisible in the code. The second repeats
the line below it in English.

## Files with no doc comment syntax

Shell, YAML, SQL and properties files have no Javadoc. A block at the very
top of the file is their doc comment, and it may run to a few lines: what
the file is, and the one constraint a reader needs.

Everything below that header is an inline comment and follows the one line
rule above.

## The test before writing either

Ask what a reader loses if the comment is deleted. If the answer is
nothing, delete it. If the answer is a rule, keep it and make it one line.
If the answer is "they would not understand the code", the code is what
needs changing.
