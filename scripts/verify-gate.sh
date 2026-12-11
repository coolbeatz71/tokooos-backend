#!/usr/bin/env bash
# Refuses to let work be called finished while nothing has checked it.
#
# The other gates fire on a commit or a push. Between editing a file and
# reaching either of those there was nothing, so a change could be written,
# reported as done, and sit unexamined until somebody happened to commit it.
#
# It records a fingerprint of the working tree at the moment the suites and
# the precheck last passed. Any later edit changes the fingerprint, and this
# then says so.
#
# Usage: verify-gate.sh [record]
#   record   mark the working tree as verified, after running the checks
#
# Set SKIP_VERIFY=1 to move on without them. That is a deliberate choice and
# it says so out loud, which is the difference between skipping and
# forgetting.
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.." || exit 1

MARKER="$(git rev-parse --git-path last-verify 2>/dev/null)" || exit 0
RED=$'\033[0;31m'; YELLOW=$'\033[1;33m'; GREEN=$'\033[0;32m'; NC=$'\033[0m'

# What the build actually reads. A change anywhere else cannot break a suite.
WATCHED=(src pom.xml scripts .github .githooks)

fingerprint() {
    {
        git status --porcelain -- "${WATCHED[@]}"
        git diff HEAD -- "${WATCHED[@]}"
        git ls-files --others --exclude-standard -- "${WATCHED[@]}" | while read -r file; do
            printf '%s\n' "$file"
            cat "$file"
        done
    } 2>/dev/null | shasum | cut -d' ' -f1
}

CURRENT="$(fingerprint)"

if [ "${1:-}" = "record" ]; then
    printf '%s\n' "$CURRENT" > "$MARKER"
    printf '%s\n' "${GREEN}verify${NC} recorded for the current working tree"
    exit 0
fi

if [ "${SKIP_VERIFY:-}" = "1" ]; then
    printf '%s\n' "${YELLOW}verify${NC} skipped deliberately"
    exit 0
fi

if [ -f "$MARKER" ] && [ "$(cat "$MARKER")" = "$CURRENT" ]; then
    printf '%s\n' "${GREEN}verify${NC} the working tree is the one that passed"
    exit 0
fi

printf '%s\n' "${RED}Nothing has checked the current working tree.${NC}"
printf '%s\n' "${YELLOW}Run both, then record what passed:${NC}"
printf '%s\n' "    ./mvnw verify"
printf '%s\n' "    ./scripts/precheck.sh --all"
printf '%s\n' "    ./scripts/verify-gate.sh record"
printf '%s\n' "    to move on without them: SKIP_VERIFY=1"
exit 1
