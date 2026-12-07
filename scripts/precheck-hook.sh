#!/usr/bin/env bash
# Adapter between Claude Code hooks and precheck.sh. Reads the hook payload on stdin
# and emits the hook's JSON response on stdout.
#
#   commit  blocks `git commit` when the staged change fails the gate
#   edit    reports CRAP on a single edited file, without blocking
#
# Both modes fail open: a missing script, a missing tool, or an unreadable payload
# leaves the tool call untouched rather than wedging the session. Set SKIP_PRECHECK=1
# to turn the commit gate off deliberately.
set -uo pipefail

MODE="${1:-commit}"
PAYLOAD="$(cat)"
ROOT="${CLAUDE_PROJECT_DIR:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
PRECHECK="${ROOT}/scripts/precheck.sh"
[ -r "$PRECHECK" ] || exit 0

strip_colour() { sed $'s/\033\\[[0-9;]*m//g'; }

case "$MODE" in
    commit)
        [ "${SKIP_PRECHECK:-}" = "1" ] && exit 0
        command=$(printf '%s' "$PAYLOAD" | jq -r '.tool_input.command // empty')
        case "$command" in
            *"git commit"*) ;;
            *) exit 0 ;;
        esac

        # Nothing staged in Java means nothing for the format or CRAP gate to
        # judge, so a documentation or configuration commit passes straight
        # through rather than paying for a Maven start-up.
        if ! git diff --cached --name-only --diff-filter=ACMR 2>/dev/null | grep -q '\.java$'; then
            exit 0
        fi

        REPORT="$(bash "$PRECHECK" --staged --skip-deps 2>&1)"
        [ $? -eq 0 ] && exit 0

        REASON="$(printf '%s' "$REPORT" | strip_colour)"
        jq -nc --arg reason "$REASON" '{
            hookSpecificOutput: {
                hookEventName: "PreToolUse",
                permissionDecision: "deny",
                permissionDecisionReason: ("Pre-commit gate failed. Fix these, then commit again, or set SKIP_PRECHECK=1 to bypass deliberately.\n\n" + $reason)
            }
        }'
        ;;
    edit)
        file=$(printf '%s' "$PAYLOAD" | jq -r '.tool_response.filePath // .tool_input.file_path // empty')
        case "$file" in
            *.java) ;;
            *) exit 0 ;;
        esac

        REPORT="$(bash "$PRECHECK" --file "$file" 2>&1)"
        [ $? -eq 0 ] && exit 0
        [ -z "$REPORT" ] && exit 0

        jq -nc --arg report "$(printf '%s' "$REPORT" | strip_colour)" '{
            hookSpecificOutput: {
                hookEventName: "PostToolUse",
                additionalContext: ("CRAP on the file just written:\n" + $report + "\nSimplify it or cover it before moving on.")
            }
        }'
        ;;
esac
exit 0
