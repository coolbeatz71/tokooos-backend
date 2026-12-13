#!/usr/bin/env bash
# Checks a branch name against the project pattern.
#
#   <type>/<one-to-three-words>
#
# Lowercase throughout, words separated by single hyphens, at most three.
# Long branch names stop being read; three words is enough to say what the
# work is, and the pull request carries the rest.
#
# Usage: check-branch-name.sh [branch]   (default: the current branch)
set -uo pipefail

BRANCH="${1:-$(git rev-parse --abbrev-ref HEAD 2>/dev/null)}"
PATTERN='^(feat|fix|chore|docs|style|refactor|perf|test|build|ci|revert)/[a-z0-9]+(-[a-z0-9]+){0,2}$'

# Branches nobody names by hand.
case "$BRANCH" in
    main|develop|HEAD) exit 0 ;;
esac

if printf '%s' "$BRANCH" | grep -Eq "$PATTERN"; then
    exit 0
fi

cat >&2 <<MSG
Branch name rejected: $BRANCH

Use <type>/<one-to-three-words>, lowercase, hyphen separated:

    feat/member-sign-in
    fix/expired-code
    chore/engineering-setup
    docs/identity-specs

Types: feat fix chore docs style refactor perf test build ci revert

Rename it with:  git branch -m <new-name>
MSG
exit 1
