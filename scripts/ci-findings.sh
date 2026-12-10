#!/usr/bin/env bash
# Pulls the findings CodeQL, Trivy and SonarQube raised in CI into the terminal, so
# the analysers' output is available while writing code rather than only after a
# pull request is open.
#
# CodeQL does not run locally: the CLI is a large download and the database build
# takes minutes. Sonar needs its server. Both publish their findings, so they are
# read back rather than recomputed. CRAP and Trivy's dependency scan do run locally,
# in scripts/precheck.sh.
#
# Usage: ci-findings.sh [ref]
#   [ref]  branch or commit to report on (default: the current branch)
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.." || exit 1

REF="${1:-$(git rev-parse --abbrev-ref HEAD 2>/dev/null)}"
REPO="$(gh repo view --json nameWithOwner --jq .nameWithOwner 2>/dev/null)"

if [ -z "$REPO" ]; then
    echo "gh is not authenticated for this repository. Run: gh auth login" >&2
    exit 1
fi

echo "== Code scanning on ${REPO}@${REF}"
ALERTS="$(mktemp)"; trap 'rm -f "$ALERTS"' EXIT

# Ask whether the ref was ever analysed before asking what it found. The alerts
# endpoint answers 200 with an empty list for a ref nothing has ever scanned,
# which reads exactly like a clean one.
ANALYSED="$(gh api "repos/${REPO}/code-scanning/analyses?ref=${REF}&per_page=1" 2>/dev/null || echo "")"

if [ -z "$ANALYSED" ] || [ "$ANALYSED" = "[]" ]; then
    echo "No code-scanning data for this ref. Nothing has analysed it, so this is"
    echo "not a clean result. Either the Security workflow has not run on it, or"
    echo "code scanning is not enabled for this repository."
elif ! gh api "repos/${REPO}/code-scanning/alerts?ref=${REF}&state=open&per_page=100" \
    > "$ALERTS" 2>/dev/null; then
    echo "The ref has been analysed, but its alerts could not be read."
else
    python3 - "$ALERTS" <<'PYEOF'
import json, pathlib, sys
from collections import Counter

alerts = json.loads(pathlib.Path(sys.argv[1]).read_text())
if not isinstance(alerts, list) or not alerts:
    print("No open alerts.")
    raise SystemExit(0)

by_tool = Counter((a.get("tool") or {}).get("name", "?") for a in alerts)
print(f"{len(alerts)} open: " + ", ".join(f"{n} from {t}" for t, n in by_tool.items()))
print()

ORDER = {"critical": 0, "high": 1, "error": 1, "medium": 2, "warning": 3, "low": 4}

def severity(alert):
    rule = alert.get("rule") or {}
    return rule.get("security_severity_level") or rule.get("severity") or "unknown"

for alert in sorted(alerts, key=lambda a: ORDER.get(severity(a), 9)):
    rule = alert.get("rule") or {}
    loc = ((alert.get("most_recent_instance") or {}).get("location")) or {}
    where = f"{loc.get('path', '')}:{loc.get('start_line', '')}" if loc.get("path") else "-"
    print(f"[{severity(alert):<8}] {(alert.get('tool') or {}).get('name', '?')}  {rule.get('id', '?')}")
    print(f"           {rule.get('description', '')}")
    print(f"           {where}")
PYEOF
fi

echo
echo "== SonarQube"
PROJECT_KEY="$(sed -n 's:.*<sonar.projectKey>\(.*\)</sonar.projectKey>.*:\1:p' pom.xml | head -1)"
if [ -z "${SONAR_TOKEN:-}" ]; then
    echo "SONAR_TOKEN is not set, so Sonar issues cannot be read."
    echo "Its findings are on the pull request and at https://sonarcloud.io/project/issues?id=${PROJECT_KEY}"
else
    curl -s -u "${SONAR_TOKEN}:" \
        "https://sonarcloud.io/api/issues/search?componentKeys=${PROJECT_KEY}&resolved=false&ps=50" \
        | python3 -c '
import json, sys
try:
    data = json.load(sys.stdin)
except Exception:
    print("Sonar returned nothing parseable."); raise SystemExit(0)
issues = data.get("issues", [])
if not issues:
    print("No open Sonar issues."); raise SystemExit(0)
print(f"{data.get(\"total\", len(issues))} open issue(s), showing {len(issues)}")
print()
order = {"BLOCKER": 0, "CRITICAL": 1, "MAJOR": 2, "MINOR": 3, "INFO": 4}
for i in sorted(issues, key=lambda x: order.get(x.get("severity"), 9)):
    where = (i.get("component", "").split(":")[-1]) + ":" + str(i.get("line", ""))
    print(f"[{i.get(\"severity\", \"?\"):<8}] {i.get(\"type\", \"?\")}  {i.get(\"rule\", \"?\")}")
    print(f"           {i.get(\"message\", \"\")}")
    print(f"           {where}")
'
fi

echo
echo "== CRAP"
if [ -f target/crap/crap-report.json ]; then
    bash scripts/crap-gate.sh target/crap/crap-report.json --all || true
else
    echo "No local CRAP report. Run ./mvnw verify, then ./scripts/precheck.sh."
fi
