#!/usr/bin/env bash
# Local quality gate, shared by the agent workflow and by hand.
#
# Three checks, all local and all fast enough to sit in front of a commit:
#   format   spotless, on the whole tree because it is incremental
#   crap     crap-java against the merged JaCoCo report, scoped to the changed files
#   deps     the dependency half of what Trivy scans in CI
#
# CodeQL is deliberately absent: its CLI is a large download and building a database
# takes minutes. Read its findings from the last CI run instead.
#
# Usage: precheck.sh [--all] [--staged] [--file FILE] [--skip-deps]
#   --all        check every method, not only the changed files
#   --staged     diff against the index rather than the working tree
#   --file FILE  check that one file, silent unless it breaches
#   --skip-deps  skip the dependency audit, which is the slow one
#
# A missing scanner fails rather than skips. A check that quietly does not run
# reports the same green as one that ran and found nothing, which is the one
# outcome a gate must never produce.
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.." || exit 1

MODE="changed"; DIFF_BASE="worktree"; SINGLE_FILE=""; SKIP_DEPS=false
CHANGED=()
while [ $# -gt 0 ]; do
    case "$1" in
        --all) MODE="all" ;;
        --staged) DIFF_BASE="staged" ;;
        --file) shift; SINGLE_FILE="${1:-}" ;;
        --skip-deps) SKIP_DEPS=true ;;
        *) echo "unknown argument: $1" >&2; exit 2 ;;
    esac
    shift
done

RED=$'\033[0;31m'; GREEN=$'\033[0;32m'; YELLOW=$'\033[1;33m'; NC=$'\033[0m'
FAILED=0

REPORT="target/crap/crap-report.json"

# The plugin fails on any breach anywhere, so crap-gate.sh decides what blocks.
compute_crap() {
    if [ ! -f target/site/jacoco/jacoco.xml ]; then
        printf '%s\n' "${YELLOW}crap   skipped: no JaCoCo report. Run ./mvnw verify first.${NC}"
        return 1
    fi
    ./mvnw -B -q media.barney:crap-java-maven-plugin:check \
        -Dspotless.check.skip=true >/tmp/precheck-crap.log 2>&1
    if [ ! -f "$REPORT" ]; then
        printf '%s\n' "${YELLOW}crap   skipped: the plugin produced no report${NC}"
        tail -5 /tmp/precheck-crap.log
        return 1
    fi
    return 0
}

# ---------------------------------------------------------------- single file
if [ -n "$SINGLE_FILE" ]; then
    compute_crap || exit 0
    printf '%s\n' "$SINGLE_FILE" > /tmp/precheck-single.txt
    bash scripts/crap-gate.sh "$REPORT" --changed /tmp/precheck-single.txt --quiet || exit 1
    exit 0
fi

# ------------------------------------------------------------- changed files
changed_files() {
    if [ "$DIFF_BASE" = "staged" ]; then
        git diff --cached --name-only --diff-filter=ACMR -- 'src/main/java'
    else
        git diff --name-only --diff-filter=ACMR -- 'src/main/java'
    fi
}
while IFS= read -r line; do
    [ -n "$line" ] && CHANGED+=("$line")
done < <(changed_files)

echo "== format"
if ./mvnw -B -q spotless:check >/tmp/precheck-spotless.log 2>&1; then
    printf '%s\n' "${GREEN}format passed${NC}"
else
    printf '%s\n' "${RED}format failed. Run ./mvnw spotless:apply${NC}"
    tail -20 /tmp/precheck-spotless.log
    FAILED=1
fi

echo "== crap"
if compute_crap; then
    : > /tmp/precheck-changed.txt
    for entry in ${CHANGED[@]+"${CHANGED[@]}"}; do
        printf '%s\n' "$entry" >> /tmp/precheck-changed.txt
    done
    if [ "$MODE" = "all" ]; then
        bash scripts/crap-gate.sh "$REPORT" --all && printf '%s\n' "${GREEN}crap   passed${NC}" || FAILED=1
    else
        bash scripts/crap-gate.sh "$REPORT" --changed /tmp/precheck-changed.txt \
            && printf '%s\n' "${GREEN}crap   passed${NC}" || FAILED=1
    fi
fi

# Trivy, not dependency-check: the latter needs an API key and a long download.
if [ "$SKIP_DEPS" = false ]; then
    echo "== deps"
    if ! command -v trivy >/dev/null 2>&1; then
        printf '%s\n' "${RED}deps   cannot run: trivy is not installed${NC}"
        printf '%s\n' "       install it with: brew install trivy"
        printf '%s\n' "       or skip this leg deliberately with: precheck.sh --skip-deps"
        FAILED=1
    elif trivy fs --scanners vuln --severity HIGH,CRITICAL --ignore-unfixed \
        --exit-code 1 --quiet . >/tmp/precheck-deps.log 2>&1; then
        printf '%s\n' "${GREEN}deps   passed${NC}"
    else
        printf '%s\n' "${RED}deps   vulnerable dependency${NC}"
        head -40 /tmp/precheck-deps.log
        FAILED=1
    fi
fi

# Evidence this ran and passed, which verify-gate.sh reads rather than taking
# anybody's word for it. A failed run leaves the old marker stale on purpose.
if [ "$FAILED" -eq 0 ] && [ "$MODE" = "all" ] && [ "$SKIP_DEPS" = false ]; then
    mkdir -p target
    date +%s > target/precheck-passed
fi

exit $FAILED
