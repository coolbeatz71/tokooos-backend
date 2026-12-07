#!/usr/bin/env bash
# Appends the CRAP section to a pull request comment.
#
#   crap-comment.sh REPORT CHANGED_FILES OUTPUT REPO SHA
#
# CHANGED_FILES is the diff against the base branch. The distinction that matters:
# a missing file means the diff could not be computed, so everything is reported;
# an empty file is a real answer, meaning this change touched no Java, so nothing
# is attributed to it. Collapsing those two cases is how a report ends up claiming
# a pull request introduced debt that predates it.
set -uo pipefail

REPORT="${1:?report}"
CHANGED="${2:?changed file list}"
OUTPUT="${3:?output}"
REPO="${4:-}"
SHA="${5:-}"

[ -f "$REPORT" ] || { echo "no CRAP report at $REPORT" >&2; exit 0; }

REPORT="$REPORT" CHANGED="$CHANGED" OUTPUT="$OUTPUT" REPO="$REPO" SHA="$SHA" python3 - <<'PY'
import json, os, pathlib

report = json.loads(pathlib.Path(os.environ["REPORT"]).read_text())
changed_path = pathlib.Path(os.environ["CHANGED"])

changed_known = changed_path.exists()
changed = [line.strip() for line in changed_path.read_text().splitlines() if line.strip()] if changed_known else []

repo, sha = os.environ.get("REPO", ""), os.environ.get("SHA", "")


def touched(method):
    # No list at all means the diff could not be read, so fall back to reporting
    # everything. An empty list is a real answer: this change touched no Java.
    if not changed_known:
        return True
    if not changed:
        return False
    path = method.get("src") or ""
    return any(path.endswith(entry) or entry.endswith(path) for entry in changed)


crappy = [m for m in report.get("methods", []) if m.get("status") == "failed"]
mine = [m for m in crappy if touched(m)]

lines = ["", "## CRAP", ""]
threshold = report.get("threshold")

if not crappy:
    lines.append(f"No method scores above {threshold}.")
elif not mine:
    lines += [
        f"{len(crappy)} method(s) score above {threshold} in the repository, "
        "none of them in a file this change touches.",
        "",
        "Pre-existing debt is reported but does not block.",
    ]
else:
    lines += [
        f"**{len(mine)} method(s) above {threshold} in files this change touches.**",
        "",
        "| CRAP | Complexity | Coverage | Method |",
        "| ---: | ---: | ---: | --- |",
    ]
    for m in sorted(mine, key=lambda x: -x["crap"])[:15]:
        where = f"{m['src']}:{m['lineStart']}"
        link = f"[{where}](https://github.com/{repo}/blob/{sha}/{m['src']}#L{m['lineStart']})" if repo and sha else where
        lines.append(
            f"| {m['crap']:.1f} | {m['cc']} | {m['cov'] * 100:.0f}% | "
            f"`{m['method']}`<br>{link} |"
        )
    lines += [
        "",
        "CRAP is complexity weighed against coverage: "
        "`complexity^2 * (1 - coverage)^3 + complexity`. "
        "Either simplify the method or cover it. Covering a complex method helps "
        "more than simplifying a covered one.",
    ]

if changed_known and not changed:
    lines += ["", "_This change touched no Java source._"]

with pathlib.Path(os.environ["OUTPUT"]).open("a") as handle:
    handle.write("\n".join(lines) + "\n")
PY
