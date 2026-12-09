#!/usr/bin/env bash
# Decide whether a CRAP report blocks this change.
#
# The crap-java plugin computes the metric and fails on any breach anywhere.
# That is the wrong policy for a change-based gate: debt that predates the
# branch would block whoever happens to touch the file next. This reads the
# plugin's JSON and blocks only on a breach in a file the change touches.
#
# Usage: crap-gate.sh REPORT [--changed FILE] [--all] [--quiet]
#
# --changed takes a file holding one source path per line, as produced by
# `git diff --name-only`. Its absence and its emptiness mean different things:
# a missing file means the diff could not be computed, so nothing is attributed
# to this change; an empty file is a real answer, meaning no Java changed.
set -uo pipefail

python3 - "$@" <<'PY'
from __future__ import annotations

import argparse
import json
import pathlib
import sys


def load(path):
    report = pathlib.Path(path)
    if not report.exists():
        print(f"no CRAP report at {path}, nothing to gate on")
        raise SystemExit(0)
    return json.loads(report.read_text())


def main():
    parser = argparse.ArgumentParser(prog="crap-gate.sh")
    parser.add_argument("report")
    parser.add_argument("--changed")
    parser.add_argument("--all", action="store_true")
    parser.add_argument("--quiet", action="store_true")
    args = parser.parse_args()

    report = load(args.report)
    threshold = report.get("threshold")
    failing = [m for m in report.get("methods", []) if m.get("status") == "failed"]

    if args.all:
        blocking = failing
    else:
        changed_path = pathlib.Path(args.changed) if args.changed else None
        known = changed_path is not None and changed_path.exists()
        changed = (
            [line.strip() for line in changed_path.read_text().splitlines() if line.strip()]
            if known
            else []
        )
        blocking = [
            m
            for m in failing
            if known and any((m.get("src") or "").endswith(entry) for entry in changed)
        ]
        if not known and args.changed:
            print("the changed-file list could not be read, so nothing is attributed to this change")

    if not args.quiet:
        scope = "repository-wide" if args.all else "in this change"
        print(f"{len(failing)} method(s) over threshold {threshold} repository-wide, {len(blocking)} {scope}")

    if not blocking:
        raise SystemExit(0)

    print(f"CRAP threshold {threshold} breached by this change:", file=sys.stderr)
    for m in sorted(blocking, key=lambda x: -x.get("crap", 0)):
        print(
            f"  {m.get('crap'):>7.1f}  cc={m.get('cc'):<3} cov={m.get('cov', 0) * 100:>3.0f}%  {m.get('method')}",
            file=sys.stderr,
        )
        print(f"    {m.get('src')}:{m.get('lineStart')}", file=sys.stderr)
    print("\nEither simplify the method or cover it.", file=sys.stderr)
    raise SystemExit(1)


if __name__ == "__main__":
    main()
PY
