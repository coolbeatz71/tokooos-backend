#!/usr/bin/env bash
# Local coverage, reported per suite rather than merged.
#
# Each suite is run from clean and its report copied aside before the next one
# overwrites it. The clean is not optional: jacoco:merge globs every *.exec in
# target, so a data file left by an earlier run is folded into the next report
# and an integration run quietly reports unit coverage.
#
# Usage: coverage.sh [unit|integration|all] [--open] [--quiet]
#   unit         the unit and architecture suites only
#   integration  the integration suite only, which needs Docker
#   all          both, then the side by side table. The default
#   --open       open the HTML report for the last suite that ran
#   --quiet      write the report but print nothing
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.." || exit 1

SUITE="all"; OPEN=false; QUIET=false
while [ $# -gt 0 ]; do
    case "$1" in
        unit|integration|all) SUITE="$1" ;;
        --open) OPEN=true ;;
        --quiet) QUIET=true ;;
        *) echo "unknown argument: $1" >&2; exit 2 ;;
    esac
    shift
done

RED=$'\033[0;31m'; GREEN=$'\033[0;32m'; BLUE=$'\033[0;34m'
DIM=$'\033[2m'; NC=$'\033[0m'
RULE="========================================"
OUT="coverage"
REPORT="target/site/jacoco"

say() { [ "$QUIET" = true ] || printf '%s\n' "$1"; }

banner() {
    [ "$QUIET" = true ] && return 0
    printf '\n%s\n%s\n%s\n\n' "${BLUE}${RULE}" "$1" "${RULE}${NC}"
}

# Maven prints one line per test class and a wall of build noise around it.
# Only the per class results, the failures and the totals are worth watching.
progress() {
    awk -v green="$GREEN" -v red="$RED" -v dim="$DIM" -v nc="$NC" '
        /Tests run:.*-- in / {
            klass = $0
            sub(/.*-- in /, "", klass)
            sub(/^com\.tokooos\./, "", klass)
            match($0, /Tests run: [0-9]+/)
            count = substr($0, RSTART + 11, RLENGTH - 11)
            if ($0 ~ /Failures: [1-9]|Errors: [1-9]/) {
                printf "  %s✗%s %-58s %s%s\n", red, nc, klass, count, " tests"
            } else {
                printf "  %s✓%s %-58s %s%s tests%s\n", green, nc, klass, dim, count, nc
            }
            next
        }
        /Help 1|stack trace|Re-run Maven|For more information about the errors|surefire-reports|dump files/ { next }
        /^\[ERROR\]/ { sub(/^\[ERROR\][ \t]*/, ""); if (length($0)) printf "  %s%s%s\n", red, $0, nc; next }
        /Tests run:/ { sub(/^\[INFO\][ \t]*/, ""); printf "\n  %s%s%s\n", dim, $0, nc; next }
    '
}

# Keeps a suite's report before the next run overwrites the one path JaCoCo uses.
keep() {
    local suite="$1"
    if [ ! -f "$REPORT/jacoco.xml" ]; then
        printf '%s\n' "${RED}${suite} produced no report${NC}" >&2
        return 1
    fi
    rm -rf "${OUT:?}/$suite"
    mkdir -p "$OUT/$suite"
    cp -R "$REPORT/." "$OUT/$suite/"
    return 0
}

run_unit() {
    banner "Running Unit Tests"
    mkdir -p "$OUT"
    if ! ./mvnw -B clean test 2>&1 | tee "$OUT/unit.log" | progress; then
        printf '%s\n' "${RED}unit suite failed, full output in $OUT/unit.log${NC}" >&2
        return 1
    fi
    keep unit
}

run_integration() {
    if ! docker info >/dev/null 2>&1; then
        printf '%s\n' "${RED}integration needs Docker, which is not running${NC}" >&2
        return 1
    fi
    banner "Running Integration Tests"
    mkdir -p "$OUT"
    if ! ./mvnw -B clean verify -DskipUnitTests=true 2>&1 | tee "$OUT/integration.log" | progress; then
        printf '%s\n' "${RED}integration suite failed, full output in $OUT/integration.log${NC}" >&2
        return 1
    fi
    keep integration
}

LAST=""
case "$SUITE" in
    unit) run_unit || exit 1; LAST=unit ;;
    integration) run_integration || exit 1; LAST=integration ;;
    all) run_unit || exit 1; run_integration || exit 1; LAST=integration ;;
esac

# Whichever suites ran, so a single suite still prints its own numbers.
REPORTS=()
[ "$SUITE" != integration ] && REPORTS+=(--unit "$OUT/unit/jacoco.xml")
[ "$SUITE" != unit ] && REPORTS+=(--integration "$OUT/integration/jacoco.xml")

banner "Generating Coverage Report"

bash scripts/coverage-comment.sh "${REPORTS[@]}" --text --out "$OUT/summary.txt" >/dev/null || exit 1
[ "$QUIET" = true ] || cat "$OUT/summary.txt"

say "${GREEN}reports in $OUT${NC}"
[ "$OPEN" = true ] && [ -n "$LAST" ] && open "$OUT/$LAST/index.html"
exit 0
