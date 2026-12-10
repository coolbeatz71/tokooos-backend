#!/usr/bin/env bash
# Refuses a push of work the reviewer has not seen.
#
# The reviewer is the only thing allowed to say a spec is done, and it is the
# one gate whose verdict the author does not control. That is exactly why it
# was the one that kept getting left until after the push, which is after the
# point of it.
#
# It records the commit it reviewed. This compares that against what is about
# to be pushed and refuses anything newer.
#
# Usage: review-gate.sh [record]
#   record   mark the current commit as reviewed
#
# Set SKIP_REVIEW=1 to push without one. That is a deliberate choice and it
# says so out loud, which is the difference between skipping and forgetting.
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.." || exit 1

MARKER="$(git rev-parse --git-path last-review)"
HEAD_SHA="$(git rev-parse HEAD)"

RED=$'\033[0;31m'; YELLOW=$'\033[1;33m'; GREEN=$'\033[0;32m'; NC=$'\033[0m'

if [ "${1:-}" = "record" ]; then
    printf '%s\n' "$HEAD_SHA" > "$MARKER"
    printf '%s\n' "${GREEN}review${NC} recorded for ${HEAD_SHA:0:8}"
    exit 0
fi

if [ "${SKIP_REVIEW:-}" = "1" ]; then
    printf '%s\n' "${YELLOW}review${NC} skipped deliberately"
    exit 0
fi

if [ ! -f "$MARKER" ]; then
    printf '%s\n' "${RED}Nothing on this branch has been reviewed.${NC}"
    printf '%s\n' "${YELLOW}Run the code-reviewer agent, then push again.${NC}"
    printf '%s\n' "    it reads docs/, runs the suites and the analysers, and records the result"
    printf '%s\n' "    to push anyway: SKIP_REVIEW=1 git push"
    exit 1
fi

REVIEWED="$(cat "$MARKER")"

if [ "$REVIEWED" != "$HEAD_SHA" ]; then
    printf '%s\n' "${RED}The reviewer last saw ${REVIEWED:0:8}, and HEAD is ${HEAD_SHA:0:8}.${NC}"
    printf '%s\n' "${YELLOW}Commits have landed since. Run the code-reviewer again, then push.${NC}"
    printf '%s\n' "    to push anyway: SKIP_REVIEW=1 git push"
    exit 1
fi

printf '%s\n' "${GREEN}review${NC} seen at ${HEAD_SHA:0:8}"
