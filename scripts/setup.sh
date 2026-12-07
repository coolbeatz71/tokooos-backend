#!/usr/bin/env bash
# One-time setup for a fresh clone. Safe to run again.
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.." || exit 1

GREEN=$'\033[0;32m'; YELLOW=$'\033[1;33m'; NC=$'\033[0m'

# This repository is a submodule, so its hooks directory is not .git/hooks.
# `--git-path` resolves it wherever git actually keeps it.
HOOKS_DIR="$(git rev-parse --git-path hooks)"
mkdir -p "$HOOKS_DIR"

for hook in pre-commit pre-push; do
    cp ".githooks/$hook" "$HOOKS_DIR/$hook"
    chmod +x "$HOOKS_DIR/$hook"
    printf '%s\n' "${GREEN}installed${NC} $hook"
done

if ! command -v trivy >/dev/null 2>&1; then
    printf '%s\n' "${YELLOW}trivy is not installed, so the local dependency scan will be skipped${NC}"
    printf '%s\n' "  brew install trivy"
fi

printf '%s\n' "${GREEN}Setup complete.${NC}"
printf '%s\n' "  ./mvnw verify            build and both suites"
printf '%s\n' "  ./scripts/precheck.sh    format, CRAP, dependencies"
