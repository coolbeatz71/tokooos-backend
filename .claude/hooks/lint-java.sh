#!/usr/bin/env bash
# PostToolUse check on written Java. Reports violations of the rules that
# are easiest to break and cheapest to catch by inspection.
set -uo pipefail

payload=$(cat)
file=$(printf '%s' "$payload" | jq -r '.tool_response.filePath // .tool_input.file_path // empty')
[ -f "$file" ] || exit 0

findings=()
add() { findings+=("$1"); }

report() {
    [ ${#findings[@]} -eq 0 ] && exit 0
    text=$(printf '%s\n' "${findings[@]}" | sed 's/^/- /')
    jq -nc --arg f "$file" --arg t "$text" '{
        hookSpecificOutput: {
            hookEventName: "PostToolUse",
            additionalContext: ("Project rule check on \($f):\n\($t)\nFix these before moving on.")
        }
    }'
    exit 0
}

# The header block is allowed to run long; anything below it is one line.
case "$file" in
    *.yml|*.yaml|*.sh|*.sql|*.properties|*Dockerfile|Dockerfile*|*.dockerignore)
        # Only SQL comments start with two dashes; elsewhere that is a long option.
        case "$file" in
            *.sql) marker='^[[:space:]]*--' ;;
            *) marker='^[[:space:]]*#' ;;
        esac
        if awk -v m="$marker" '
            /^[[:space:]]*$/ { next }
            /^#!/ { next }
            $0 ~ m {
                if (body && prev) { found = 1 }
                prev = 1
                next
            }
            { body = 1; prev = 0 }
            END { exit found ? 0 : 1 }' "$file"; then
            add "An inline comment runs over two lines. One line, a few words, or move it to the header."
        fi
        report
        ;;
esac

case "$file" in
    *.java) ;;
    *) exit 0 ;;
esac

awk '/^[[:space:]]*@Autowired[[:space:]]*$/ { pending = 1; next }
          pending && NF { if ($0 !~ /\(/) { found = 1 } ; pending = 0 }
          END { exit found ? 0 : 1 }' "$file" && \
    add "Field injection. Use constructor injection; @RequiredArgsConstructor on the bean."
grep -q "$(printf '^\t')" "$file" && \
    add "Tab indentation. Four spaces, everywhere. Run ./mvnw spotless:apply."
grep -qE '^import .*\.\*;' "$file" && \
    add "Wildcard import. Import the types explicitly."
grep -qE 'System\.(out|err)\.print' "$file" && \
    add "System.out or System.err. Log through the logger."
grep -qE '\.printStackTrace\(\)' "$file" && \
    add "printStackTrace. Log the exception with context instead."
grep -qE '(Instant|LocalDate|LocalDateTime|OffsetDateTime|ZonedDateTime)\.now\(\)' "$file" && \
    add "Wall clock read. Inject a Clock so the behaviour is testable."
grep -qE 'new java\.util\.Date|^import java\.util\.Date;' "$file" && \
    add "java.util.Date. Use Instant or OffsetDateTime."
if grep -qE '^@Entity' "$file"; then
    grep -qE '^@(Data|EqualsAndHashCode|AllArgsConstructor)' "$file" && \
        add "Lombok generated equality or constructor on an entity. Define equals and hashCode on the identifier by hand."
    grep -qE 'isDeleted|is_deleted' "$file" && ! grep -q 'SQLRestriction' "$file" && \
        add "Soft-deletable entity with no @SQLRestriction. Withdrawn rows will leak into every query."
fi
grep -qE '/\*\*.*\*/' "$file" && \
    add "Single-line Javadoc. Always the multiline block form."

# Only comment lines are scanned, so a field named yourId is not a false hit.
comments=$(awk '{ line = $0; sub(/^[[:space:]]+/, "", line);
                  if (line ~ /^(\/\*\*|\*|\/\/)/) print tolower(line) }' "$file")

say() { printf '%s' "$comments" | grep -qE "$1"; }

say '\<(we|our|us|let us|let'"'"'s)\>' && \
    add "Doc comment says 'we' or 'our'. Documentation has no author; describe the code."
say '\<(you|your|yours)\>' && \
    add "Doc comment addresses the reader. Describe what the code is, not what someone should do."
say 'note that|keep in mind|please note|bear in mind' && \
    add "Doc comment instructs the reader. State the constraint plainly instead."
say 'this (method|class|function|record|interface|enum|field) ' && \
    add "Doc comment starts with 'this <element>'. Start with the verb or the noun."
say 'here we|in this (implementation|version|change)|as (requested|discussed|agreed)' && \
    add "Doc comment narrates the writing of the code rather than the code."
say 'previously|used to be|changed from|no longer does|now also' && \
    add "Doc comment carries history. That belongs in the commit and the pull request."
say '\<(todo|fixme|hack|xxx)\>' && \
    add "TODO or FIXME in a comment. Fix it or raise an issue; a comment is not a tracker."
say '\<(obviously|simply|just|easy|trivial)\>' && \
    add "Doc comment calls the code simple. It is not simple to whoever hits the bug."
say '\<(ai|llm|claude|chatgpt|copilot|assistant|prompt)\>' && \
    add "A comment mentions AI or an assistant. Never, anywhere in the repository."

# Two consecutive inline comment lines: an inline comment is always one line.
awk '/^[[:space:]]*\/\// { if (prev) { found = 1 } ; prev = 1 ; next } { prev = 0 }
     END { exit found ? 0 : 1 }' "$file" && \
    add "Inline comment runs over two lines. One line, a few words, or make it a doc block."

# A public type with no doc block directly above it.
awk '
     /\*\// { doc = 1; next }
     /^[[:space:]]*@/ { next }
     /^[[:space:]]*$/ { next }
     /^[[:space:]]*(public|protected)?[[:space:]]*((final|abstract|static|sealed|non-sealed)[[:space:]]+)*(class|interface|record|enum)[[:space:]]/ {
         if (!doc) { found = 1 }
         doc = 0
         next
     }
     { doc = 0 }
     END { exit found ? 0 : 1 }' "$file" && \
    add "A type has no Javadoc block. Everything a person opens carries one."
grep -qE '^[[:space:]]*//[[:space:]]*[-=_*]{3,}' "$file" && \
    add "Separator comment. Group with a blank line instead."
if printf '%s' "$file" | grep -q '/internal/domain/'; then
    grep -qE '^import org\.springframework' "$file" && \
        add "Domain class importing Spring. Mapping annotations are allowed here; framework types are not."
    grep -qE '^import .*\.internal\.infrastructure\.' "$file" && \
        add "Domain class importing infrastructure. Dependencies point inward only."
fi
if printf '%s' "$file" | grep -qE 'Resolver\.java|Controller\.java'; then
    grep -qE '^import .*\.internal\.domain\.' "$file" && \
        add "Resolver or controller importing a domain entity. Return a DTO the slice owns."
fi

[ ${#findings[@]} -eq 0 ] && exit 0

text=$(printf '%s\n' "${findings[@]}" | sed 's/^/- /')
jq -nc --arg f "$file" --arg t "$text" '{
    hookSpecificOutput: {
        hookEventName: "PostToolUse",
        additionalContext: ("Project rule check on \($f):\n\($t)\nFix these before moving on.")
    }
}'
exit 0
