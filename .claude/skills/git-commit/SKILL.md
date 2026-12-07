---
name: git-commit
description: Commits changed and untracked files one file per commit using Conventional Commits 1.0.0, written for SemVer and release-please changelogs. If a datetime argument is passed (YYYY-MM-DD HH:MM), commits are backdated starting at that time with random 10–20 min gaps. If no argument is passed, commits normally with no date modification.
argument-hint: "[YYYY-MM-DD HH:MM]"
disable-model-invocation: false
---

Commit all changed and untracked files in the repository, one file per
commit, following the rules below.

These commits feed SemVer and release-please. The type decides the
version bump, and the description becomes a line in the CHANGELOG and
the release notes. Write every subject as a changelog line a teammate
or a product owner can read.

## Message format (Conventional Commits 1.0.0)

```
<type>[(scope)][!]: <description>[:]

[body]

[footer(s)]
```

- The subject is the first line. It never ends with a period.
- **Trailing colon:** the subject ends with `:` only when a bullet body
  follows. A one-line commit never ends with `:`.
- The body, when present, starts after exactly one blank line.
- Footers, when present, start after exactly one blank line after the
  body.
- Bullets are indented two spaces: `  - `. No other line is indented.

## Type: pick by what changes for the user, not by the file

| Type | Use when | SemVer | In the changelog |
| --- | --- | --- | --- |
| `feat` | Adds a new capability users or callers can see | MINOR | Features |
| `fix` | Corrects wrong behaviour | PATCH | Bug Fixes |
| `perf` | Same behaviour, faster or lighter | PATCH | Performance |
| `revert` | Undoes an earlier commit | PATCH | Reverts |
| `refactor` | Restructures code, behaviour unchanged | none | hidden |
| `style` | Formatting only | none | hidden |
| `test` | Tests only | none | hidden |
| `docs` | Documentation only | none | hidden |
| `build` | Build system or dependencies | none | hidden |
| `ci` | CI configuration | none | hidden |
| `chore` | Anything else that ships nothing | none | hidden |

- Use `feat` and `fix` only when that is honestly true. A wrong `feat`
  bumps MINOR and puts a false line in the release notes.
- Typing code, renaming, or moving code is `refactor`, not `fix`.
- When unsure between `feat` and `refactor`, ask: would a user notice?
  No means `refactor`.

## Breaking changes (MAJOR)

A change is breaking when existing users, callers, or configuration
stop working without action on their side: a removed or renamed
setting, a changed API response, a changed route or command.

Mark it in both places:

```
feat(telegram)!: read league shortcuts from their own setting

BREAKING CHANGE: league entries in commandRoutes are no longer read.
Move them to leagueShortcuts.
```

- `!` goes right before the colon.
- The footer token is exactly `BREAKING CHANGE` (uppercase), then
  `: `, then what breaks and what to do about it.
- Never mark a change breaking just because it is large.

## Scope

- One lowercase noun for the area of the product, e.g. `telegram`,
  `place-bet`, `offering`, `deposit`, `auth`.
- Infer it from the file path. Reuse a scope already in
  `git log --oneline -50` before inventing a new one.
- Omit the scope rather than guess a bad one.

## Description (the subject)

- Imperative, lowercase first word, no period.
- No trailing colon on a one-line commit; add one only when bullets
  follow.
- The whole subject line is at most 72 characters; aim for 50.
- One idea. If you need "and", the second idea goes in the body.
- Say what changes for the user, not how the code does it.

| Bad | Good |
| --- | --- |
| `feat: Add unpaidDelay before PayAlo withdraw for unpaid-ticket payouts:` | `feat(payout): delay withdrawals for unpaid tickets` |
| `fix: handle null in ResolveCallbackData when barcode missing` | `fix(tickets): open ticket status when a link has no barcode` |

## Body (optional)

Add a body only when the subject alone would leave a reviewer asking
"why" or "what else". Most commits need none.

- Use `  - ` bullets (two spaces, dash, space), one per distinct
  change, and end the subject with `:`.
- **Every bullet fits on one line, at most 72 characters.** If it does
  not fit, shorten it. Never wrap a bullet onto a second line.
- Plain words about behaviour. Keep code out of it.
- At most 5 bullets. More means the commit does too much.

```
fix(tickets): open ticket status when a link has no barcode:

  - fall back to the ticket status menu instead of an empty screen
  - keep links that carry a barcode unchanged
```

One-line commit, no colon:

```
feat(telegram): add the hidden league route segment
```

## What never goes in a message

- Ticket keys or links (`USD-908`, Jira URLs). The branch and the PR
  carry the ticket.
- Other projects, services, or vendors by internal name, unless the
  commit is about that integration and the name is the scope.
- Function, class, variable, or file names, config keys in camelCase,
  units or defaults (`unpaidDelay (ms, default 0)`), Kafka, Redis, and
  other implementation details. Describe the effect instead.
- Paragraphs of explanation. Bullets only.
- Trailers of any kind (`Co-Authored-By`, `Signed-off-by`, `Refs`,
  `Reviewed-by`). The only footers allowed are `BREAKING CHANGE:` and,
  for a `revert`, `Refs: <sha>`.
- Emojis, capitalised types (`Feat:`), or em dashes.

## Revert

```
revert: show the old league list again

Refs: 676104e
```

---

## Commit rules

1. **One file per commit, describing that file only.** Stage and
   commit exactly one file at a time. The message says what this file
   adds or changes, never the whole feature, so five files give five
   different changelog lines instead of one line repeated five times.
   - Write from this file's diff alone. Ignore what the other files
     do, even when they belong to the same feature.
   - No two commits in one run share a subject, or a near copy of one.
     Before each commit, compare against the subjects already made in
     this run and against `git log --format=%s -30`.
   - Each commit gets the type that fits its own file: a file that
     adds something users can see is `feat`, one that only supports it
     may be `refactor` or `chore`.

   One feature over three files:

   | Bad (repeats the feature) | Good (what each file does) |
   | --- | --- |
   | `feat(telegram): open a league from a link` | `feat(telegram): read the league from a start link` |
   | `feat(offering): open a league from a link` | `feat(offering): find a league and its sport by id` |
   | `feat(place-bet): open a league from a link` | `feat(place-bet): show the events of a linked league` |
2. **Backdating (optional).** If a `YYYY-MM-DD HH:MM` argument is
   provided, use it as the timestamp for the first commit (randomize
   seconds). Increment by a random 10–20 minutes (random seconds too)
   for each subsequent commit. Use the provided time as-is regardless
   of working hours; do not clamp or adjust it. If no argument is
   passed, do not set `GIT_COMMITTER_DATE` or `--date`.
3. **Write the message to a file, then commit with `-F`.** Never pass
   a multi-line message through `-m` or an indented heredoc; that is
   what produces indented bodies. Write it with `printf` so no line
   starts with a space:
   ```bash
   MSG="$(mktemp)"
   printf '%s\n' \
     'fix(tickets): open ticket status when a link has no barcode:' \
     '' \
     '  - fall back to the ticket status menu instead of an empty screen' \
     '  - keep links that carry a barcode unchanged' > "$MSG"
   ```
4. **Validate before committing.** Run this and fix the message until
   it prints nothing:
   ```bash
   awk -v f="$MSG" '
     NR==1 && !/^(feat|fix|perf|revert|refactor|style|test|docs|build|ci|chore)(\([a-z0-9-]+\))?!?: [a-z0-9`]/ {print f": bad subject: "$0}
     NR==1 {subj=$0}
     NR==1 && /\.$/ {print f": subject ends with a period"}
     NR==2 && $0!="" {print f": line 2 must be blank"}
     length($0)>72 {print f": line "NR" over 72 chars"}
     /^  - / {bullets++}
     /^[ \t]+/ && !/^  - [^ ]/ {print f": line "NR" is indented but is not a bullet"}
     END {
       if (bullets && subj !~ /:$/) print f": subject needs : before bullets"
       if (!bullets && subj ~ /:$/) print f": one-line subject must not end with :"
     }
     /[A-Z][A-Z]+-[0-9]+/ {print f": line "NR" mentions a ticket"}
     /^(Co-Authored-By|Signed-off-by|Reviewed-by):/ {print f": trailer on line "NR}
   ' "$MSG"
   ```
5. **Commit command:**
   ```bash
   # backdated
   GIT_COMMITTER_DATE="2026-03-20T09:14:37+02:00" \
     git commit --date="2026-03-20T09:14:37+02:00" -F "$MSG"
   # normal
   git commit -F "$MSG"
   ```
6. **Hooks run on the first commit only.** The pre-commit hook judges the
   working tree, not the one file being committed, so running it once per
   file multiplies a Maven start-up by the number of files and proves the
   same thing every time.

   - Before the run, format once with `./mvnw spotless:apply`. After that
     the per-commit formatting has nothing left to do.
   - The **first** commit of the run is plain, so the hook runs and the
     tree is validated.
   - **Every commit after it adds `--no-verify`.**

   ```bash
   # first commit of the run
   git commit -F "$MSG"
   # every one after it
   git commit --no-verify -F "$MSG"
   ```

   If the first commit's hook fails, fix what it reported and run that
   first commit again. Never move on to `--no-verify` to get past it: that
   skips the only check the run has.
7. **Skip scratch files.** Do not commit files like `ANALYSIS.md`,
   `IMPROVEMENT.md`, `*.tmp`, or anything inside `docs/` that is
   clearly exploratory notes.
8. **Stage untracked files first.** Run `git add <file>` before
   committing untracked files.
9. **Deep-read the diff before writing the message.** Run
   `git diff HEAD -- <file>` and read the **full output**. For
   untracked files, read the **entire file**. Base the type, scope and
   description on the actual lines changed, not the filename, then
   translate what the code does into what changes for the user.

---

## Steps

1. Run `git status` to list modified (`M`) and untracked (`??`) files.
2. Filter out files that match the skip list.
3. If an argument was passed, parse it as the first commit timestamp
   (randomize the seconds). Otherwise, no timestamp manipulation.
4. Run `git log --oneline -50` once to reuse existing scopes, then
   `./mvnw spotless:apply` once so the formatting hook has nothing to do
   on any commit in the run.
5. For each file in order:
   a. Stage it: `git add <file>`.
   b. Read the full diff (or the whole new file).
   c. Describe only what this file does. Check the subject is not the
      same as, or a near copy of, one already made in this run or in
      `git log --format=%s -30`.
   d. Choose the type from the table, then decide whether it breaks
      anything.
   e. Write the message to a temp file with `printf`.
   f. Run the validation from rule 4 and fix until it prints nothing.
   g. Commit with `-F`, backdated if an argument was provided. The first
      commit of the run is plain; every one after it adds `--no-verify`
      (rule 6).
   h. If backdating, add a random 10–20 min gap (random seconds) for
      the next commit.
6. Run `git log --format='%h %ad %s' --date=format:'%H:%M:%S' -20`
   and show the result.
