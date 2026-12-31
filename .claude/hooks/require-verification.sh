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

root="${CLAUDE_PROJECT_DIR:-}"
[ -n "$root" ] || root="$(git rev-parse --show-toplevel 2>/dev/null)"

# Nowhere to look is not the same as nothing to find, so say so rather than pass.
if [ ! -x "${root:-/nonexistent}/scripts/verify-gate.sh" ]; then
    jq -nc '{
        systemMessage: "The verification gate could not be found, so nothing checked this turn."
    }'
    exit 0
fi

if output=$("$root/scripts/verify-gate.sh" 2>&1); then
    exit 0
fi

# The gate colours its output for a terminal, and this one goes into JSON.
plain=$(printf '%s' "$output" | sed $'s/\033\\[[0-9;]*m//g')

jq -nc --arg o "$plain" '{
    decision: "block",
    reason: ("Code changed in this turn and nothing has checked it.\n\($o)\nRun both, record, then finish. If the user asked for something that does not need them, say so and set SKIP_VERIFY=1.")
}'
