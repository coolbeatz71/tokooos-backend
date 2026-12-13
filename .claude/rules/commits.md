# Commits and releases

**The authority is the `git-commit` skill.** It holds the full format,
the type table and its SemVer mapping, the subject and bullet rules, and a
validator to run before every commit. Invoke it with `/git-commit`, or
follow it when committing by hand. Do not write a commit message from
memory of this file.

Why it matters more than style: release-please computes the next version
from the type, and the description becomes a line in the changelog and the
release notes. A feature committed as `chore:` never reaches a release, and
a wrong `feat:` puts a false line in the notes and bumps the minor version.

The two rules that are not in the skill, because they are about this
project rather than about messages:

| Rule | |
| --- | --- |
| Scope | The module or area, inferred from the path: `identity`, `content`, `shared`, `presentation`, `build`, `ci` |
| Attribution | Never mention AI, Claude, or an assistant, in a message or anywhere else |

## Branches

```
<type>/<one-to-three-words>
```

| Part | Rule |
| --- | --- |
| Type | One of `feat` `fix` `chore` `docs` `style` `refactor` `perf` `test` `build` `ci` `revert` |
| Separator | A slash after the type, single hyphens between words |
| Words | **At most three.** Lowercase, letters and digits only |

```
feat/member-sign-in
fix/expired-code
chore/engineering-setup
docs/identity-specs
```

Three words is the cap because a longer branch name stops being read, and
the pull request carries the detail anyway.

`./scripts/check-branch-name.sh` is the check.

Two hooks enforce it, installed by `./scripts/setup.sh`, which is run once
after cloning:

| Hook | Refuses |
| --- | --- |
| `pre-push` | A direct push to `main`, `develop` or `master`, and any branch whose name breaks the pattern |
| `pre-commit` | Nothing. It formats the staged Java |

The repository is a submodule, so its hooks live under the parent's
`.git/modules/`, not in `.git/hooks`. The setup script resolves that with
`git rev-parse --git-path hooks` rather than assuming a path.

## Never without being asked

Pushing, opening a pull request, tagging, or anything else that touches the
remote. Permission given in one message does not carry to the next. The
`git push` guard in `.claude/hooks/guard-bash.sh` enforces it.
