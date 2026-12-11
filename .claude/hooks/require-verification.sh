#!/usr/bin/env bash
# Stop check. Refuses to end a turn that leaves edited code unchecked.
#
# Every other gate fires on a commit or a push. This one fires on finishing,
# which is where work was being reported as done while no suite had seen it.
set -uo pipefail

payload=$(cat)

# A second block would never clear, since the answer to it is to run the
# checks and those happen inside the turn this would be ending.
if [ "$(printf '%s' "$payload" | jq -r '.stop_hook_active // false')" = "true" ]; then
    exit 0
fi

root="${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel 2>/dev/null)}"
[ -x "$root/scripts/verify-gate.sh" ] || exit 0

if output=$("$root/scripts/verify-gate.sh" 2>&1); then
    exit 0
fi

jq -nc --arg o "$output" '{
    decision: "block",
    reason: ("Code changed in this turn and nothing has checked it.\n\($o)\nRun both, record, then finish. If the user asked for something that does not need them, say so and set SKIP_VERIFY=1.")
}'
