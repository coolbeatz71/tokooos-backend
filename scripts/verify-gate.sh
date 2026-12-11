#!/usr/bin/env bash
# Refuses to let work be called finished while nothing has checked it.
#
# The other gates fire on a commit or a push. Between editing a file and
# reaching either of those there was nothing, so a change could be written,
# reported as done, and sit unexamined until somebody happened to commit it.
#
# It records a fingerprint of the code at the moment the suites and the
# precheck last passed. Any later edit changes the fingerprint, and this then
# says so.
#
# Usage: verify-gate.sh [record]
#   record   mark the code as verified, which it allows only once the suites
#            and the precheck have left evidence newer than the code itself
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

# The commit is half the fingerprint. Without it every clean tree hashes the
# same, and committing an edit would clear the gate having run nothing.
fingerprint() {
    {
        git rev-parse HEAD
        git status --porcelain -- "${WATCHED[@]}"
        git diff HEAD -- "${WATCHED[@]}"
        git ls-files --others --exclude-standard -- "${WATCHED[@]}" | while read -r file; do
            printf '%s\n' "$file"
            cat "$file"
        done
    } 2>/dev/null | shasum | cut -d' ' -f1
}

# The newest moment any watched file was touched.
newest_change() {
    {
        git ls-files -- "${WATCHED[@]}"
        git ls-files --others --exclude-standard -- "${WATCHED[@]}"
    } > /tmp/verify-watched.txt

    local newest=0 stamp
    while IFS= read -r file; do
        [ -f "$file" ] || continue
        stamp=$(date -r "$file" +%s 2>/dev/null) || continue
        [ "$stamp" -gt "$newest" ] && newest=$stamp
    done < /tmp/verify-watched.txt

    printf '%s\n' "$newest"
}

# The oldest piece of evidence, so one stale leg fails the whole record.
oldest_evidence() {
    local oldest="" stamp

    for proof in target/surefire-reports target/failsafe-reports target/precheck-passed; do
        [ -e "$proof" ] || { printf '%s\n' "missing:$proof"; return 0; }
        stamp=$(date -r "$proof" +%s 2>/dev/null) || { printf '%s\n' "missing:$proof"; return 0; }
        if [ -z "$oldest" ] || [ "$stamp" -lt "$oldest" ]; then oldest=$stamp; fi
    done

    printf '%s\n' "$oldest"
}

advise() {
    printf '%s\n' "${YELLOW}Run both, then record what passed:${NC}"
    printf '%s\n' "    ./mvnw verify"
    printf '%s\n' "    ./scripts/precheck.sh --all"
    printf '%s\n' "    ./scripts/verify-gate.sh record"
}

CURRENT="$(fingerprint)"

if [ "${1:-}" = "record" ]; then
    EVIDENCE="$(oldest_evidence)"

    case "$EVIDENCE" in
        missing:*)
            printf '%s\n' "${RED}Nothing to record: ${EVIDENCE#missing:} is not there.${NC}"
            advise
            exit 1 ;;
    esac

    if [ "$EVIDENCE" -lt "$(newest_change)" ]; then
        printf '%s\n' "${RED}Code is newer than the run that checked it.${NC}"
        advise
        exit 1
    fi

    printf '%s\n' "$CURRENT" > "$MARKER"
    printf '%s\n' "${GREEN}verify${NC} recorded for ${CURRENT:0:8}"
    exit 0
fi

if [ "${SKIP_VERIFY:-}" = "1" ]; then
    printf '%s\n' "${YELLOW}verify${NC} skipped deliberately"
    exit 0
fi

if [ -f "$MARKER" ] && [ "$(cat "$MARKER")" = "$CURRENT" ]; then
    printf '%s\n' "${GREEN}verify${NC} the code is what passed"
    exit 0
fi

printf '%s\n' "${RED}Nothing has checked the code as it now stands.${NC}"
advise
printf '%s\n' "    to move on without them: SKIP_VERIFY=1"
exit 1
