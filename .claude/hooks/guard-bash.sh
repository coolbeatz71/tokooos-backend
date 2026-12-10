#!/usr/bin/env bash
# PreToolUse guard. Blocks commands that are unsafe or that the project
# requires a human decision for. Reads the tool payload on stdin.
set -uo pipefail

payload=$(cat)
cmd=$(printf '%s' "$payload" | jq -r '.tool_input.command // empty')
[ -z "$cmd" ] && exit 0

deny() {
    jq -nc --arg reason "$1" '{
        hookSpecificOutput: {
            hookEventName: "PreToolUse",
            permissionDecision: "deny",
            permissionDecisionReason: $reason
        }
    }'
    exit 0
}

if [[ "$cmd" =~ rm[[:space:]]+-[a-zA-Z]*r[a-zA-Z]*[[:space:]]+(/|~|\$HOME|\.\.)([[:space:]]|$|\*|/) ]]; then
    deny "Refusing a recursive delete of a root, home, or parent directory."
fi

# Refused at creation, because a bad branch collects commits before any push.
if [[ "$cmd" =~ git[[:space:]]+(checkout[[:space:]]+-b|switch[[:space:]]+-c|branch[[:space:]]+-m)[[:space:]]+([^[:space:]]+) ]]; then
    candidate="${BASH_REMATCH[2]}"
    root="$(git rev-parse --show-toplevel 2>/dev/null)"
    if [ -n "$root" ] && [ -x "$root/scripts/check-branch-name.sh" ]; then
        if ! reason="$("$root/scripts/check-branch-name.sh" "$candidate" 2>&1)"; then
            deny "$reason"
        fi
    fi
fi

case "$cmd" in
    *"git push"*)
        deny "Pushing is never done unless the user asked for it in the message requesting the work. Ask first." ;;
    *"gh pr create"*|*"gh release"*|*"gh api"*)
        deny "This touches the remote. Ask before creating a pull request or release." ;;
    *"git reset --hard"*|*"git clean -fd"*|*"git checkout ."*)
        deny "This discards uncommitted work. Show the user what would be lost and let them decide." ;;
    *.env*)
        case "$cmd" in
            cat*|less*|more*|head*|tail*|grep*|echo*|printf*|bat*)
                deny "The environment file holds credentials. Do not read or echo it. Read the property names from application.properties instead." ;;
        esac ;;
    *"mvn deploy"*|*"mvn release:"*)
        deny "Publishing an artifact is a release decision. release-please owns versions and tags." ;;
    *"mvn "*)
        case "$cmd" in
            *"./mvnw"*) ;;
            *) deny "Use ./mvnw, not a globally installed maven. The wrapper pins the build version." ;;
        esac ;;
    *"ddl-auto=update"*|*"ddl-auto=create"*)
        deny "Flyway owns the schema. ddl-auto stays on validate." ;;
esac

# Writing a source file through the shell skips the checks that run on a write:
# the Java linter and the staged precheck both fire on Write and Edit and on
# nothing else. A heredoc into src/ therefore lands unexamined, and what it
# misses is exactly what those checks exist for.
case "$cmd" in
    *"src/main"*|*"src/test"*|*".claude/"*|*"docs/"*)
        case "$cmd" in
            *"cat >"*|*"cat >>"*|*"tee "*|*"sed -i"*|*"> src/"*|*">> src/"*)
                deny "Write this with the Write or Edit tool, not through the shell. The linter and the precheck run on a write and never see a shell redirect." ;;
        esac ;;
esac

exit 0
