#!/usr/bin/env python3

"""Builds the coverage pull request comment from the two suites' JaCoCo reports.

The suites are reported side by side rather than merged. A merged view answers
whether a line is covered at all; these columns answer which suite covers it,
which is what separates a method that works from a method that is wired in.

Usage:
    coverage-comment.py --unit <jacoco.xml> --integration <jacoco.xml>
                        --out <comment.md> [--diff <diff-u0.txt>]
                        [--changed <changed-src.txt>] [--repo <slug>]
                        [--pull <number>]
"""

import argparse
import os
import re
import xml.etree.ElementTree as ElementTree

SOURCE_ROOT = "src/main/java"

# Mirrors the ignore list in codecov.yml, so the two never disagree.
IGNORED = ("/db/migration/", "/generated-sources/")
IGNORED_FILES = ("ApiApplication.java",)

HUNK = re.compile(r"^@@ -\d+(?:,\d+)? \+(\d+)(?:,(\d+))? @@")


def is_ignored(path):
    """Reports whether a source path is excluded from coverage reporting."""
    if any(fragment in "/" + path for fragment in IGNORED):
        return True
    return path.endswith(IGNORED_FILES)


def percentage(covered, missed):
    """Renders a counter as a percentage, or an em dash when nothing is measurable."""
    total = covered + missed
    if total == 0:
        return "—"
    return f"{100.0 * covered / total:.1f}%"


def counters(element):
    """Collects the counters on one element, keyed by type."""
    found = {}
    for counter in element.findall("counter"):
        found[counter.get("type")] = (
            int(counter.get("covered", "0")),
            int(counter.get("missed", "0")),
        )
    return found


def read_report(path):
    """Reads one JaCoCo report into totals, per package counters, and per line hits."""
    empty = {"totals": {}, "packages": {}, "lines": {}}
    if not path or not os.path.exists(path):
        return empty

    try:
        report = ElementTree.parse(path).getroot()
    except ElementTree.ParseError:
        return empty

    packages = {}
    lines = {}
    totals = {}

    for package in report.findall("package"):
        name = (package.get("name") or "").replace("\\", "/")
        tally = {}

        for source in package.findall("sourcefile"):
            target = f"{SOURCE_ROOT}/{name}/{source.get('name')}"
            if is_ignored(target):
                continue

            for kind, (covered, missed) in counters(source).items():
                running = tally.get(kind, (0, 0))
                tally[kind] = (running[0] + covered, running[1] + missed)

            hits = lines.setdefault(target, {})
            for line in source.findall("line"):
                number = int(line.get("nr", "0"))
                hits[number] = hits.get(number, False) or int(line.get("ci", "0")) > 0

        if not tally:
            continue

        packages[name] = tally
        for kind, (covered, missed) in tally.items():
            running = totals.get(kind, (0, 0))
            totals[kind] = (running[0] + covered, running[1] + missed)

    return {"totals": totals, "packages": packages, "lines": lines}


def label(package):
    """Renders a package path the way a reader names it, without the root prefix."""
    name = package.replace("/", ".")
    prefix = "com.tokooos."
    return name[len(prefix):] if name.startswith(prefix) else name


def headline(unit, integration):
    """Renders the two headline rows comparing the suites."""
    rows = []
    for title, counter in (("Line coverage", "LINE"), ("Branch coverage", "BRANCH")):
        left = unit["totals"].get(counter)
        right = integration["totals"].get(counter)
        rows.append(
            "| {} | {} | {} |".format(
                title,
                percentage(*left) if left else "—",
                percentage(*right) if right else "—",
            )
        )
    return rows


def package_rows(unit, integration):
    """Renders one row per package, in the order a reader walks the tree."""
    names = sorted(set(unit["packages"]) | set(integration["packages"]))
    rows = []

    for name in names:
        left = unit["packages"].get(name, {})
        right = integration["packages"].get(name, {})

        def cell(source, counter):
            found = source.get(counter)
            return percentage(*found) if found else "—"

        rows.append(
            "| {} | {} | {} | {} | {} |".format(
                label(name),
                cell(left, "LINE"),
                cell(left, "BRANCH"),
                cell(right, "LINE"),
                cell(right, "BRANCH"),
            )
        )

    return rows


def read_changed(path):
    """Reads the set of source files this change touched, or None when unscoped."""
    if not path or not os.path.exists(path):
        return None

    changed = set()
    with open(path, encoding="utf-8") as handle:
        for line in handle:
            target = line.strip()
            if target.startswith(SOURCE_ROOT) and not is_ignored(target):
                changed.add(target)
    return changed


def read_added_lines(path):
    """Reads the line numbers this change added or rewrote, per file."""
    added = {}
    if not path or not os.path.exists(path):
        return added

    current = None
    with open(path, encoding="utf-8", errors="replace") as handle:
        for line in handle:
            if line.startswith("+++ b/"):
                current = line[6:].strip()
            elif line.startswith("@@") and current:
                match = HUNK.match(line)
                if not match:
                    continue
                start = int(match.group(1))
                count = int(match.group(2) or "1")
                added.setdefault(current, set()).update(range(start, start + count))
    return added


def verdict(unit, integration, diff_path, repo, pull):
    """Renders the header, saying whether this change left a reachable line untested."""
    link = f"https://app.codecov.io/gh/{repo}/pull/{pull}?dropdown=coverage&src=pr&el=h1"
    out = [f"## [Codecov]({link}) Report", ""]

    uncovered = []
    for target, numbers in read_added_lines(diff_path).items():
        if not target.startswith(SOURCE_ROOT) or is_ignored(target):
            continue
        for number in sorted(numbers):
            in_unit = unit["lines"].get(target, {})
            in_integration = integration["lines"].get(target, {})
            if number not in in_unit and number not in in_integration:
                continue
            if in_unit.get(number, False) or in_integration.get(number, False):
                continue
            uncovered.append(f"{target}:{number}")

    if not uncovered:
        out.append(":white_check_mark: All modified and coverable lines are covered by tests.")
        return out

    out.append(f":warning: {len(uncovered)} modified line(s) are not covered by tests.")
    out.append("")
    out.append("<details><summary>Uncovered modified lines</summary>")
    out.append("")
    out.extend(f"- `{entry}`" for entry in uncovered)
    out.append("")
    out.append("</details>")
    return out


def gaps(report, scope):
    """Lists the files this suite alone leaves short of every line, worst first."""
    rows = []
    for target, hits in report["lines"].items():
        if scope is not None and target not in scope:
            continue
        if not hits:
            continue
        covered = sum(1 for hit in hits.values() if hit)
        if covered < len(hits):
            rows.append((target, covered, len(hits)))

    rows.sort(key=lambda row: (row[1] / row[2], row[0]))
    return rows


def section(title, rows, scoped, reported):
    """Renders one suite's list of files that are not fully covered."""
    out = ["", f"### {title} ({len(rows)})", ""]
    subject = "changed source file" if scoped else "source file"

    if not reported:
        out.append("_This suite reported no coverage, so nothing can be said about it._")
        return out

    if not rows:
        out.append(f"_None — every {subject} is fully covered by this suite._")
        return out

    out.append("<details><summary>Show files</summary>")
    out.append("")
    for target, covered, total in rows:
        out.append(f"- `{target}` — {100.0 * covered / total:.1f}% ({covered}/{total} lines)")
    out.append("")
    out.append("</details>")
    return out


def main():
    """Assembles the comment and writes it where the workflow will post it from."""
    parser = argparse.ArgumentParser(description="Build the coverage pull request comment.")
    parser.add_argument("--unit", required=True)
    parser.add_argument("--integration", required=True)
    parser.add_argument("--out", required=True)
    parser.add_argument("--diff", default="")
    parser.add_argument("--changed", default="")
    parser.add_argument("--repo", default="")
    parser.add_argument("--pull", default="0")
    arguments = parser.parse_args()

    unit = read_report(arguments.unit)
    integration = read_report(arguments.integration)
    scope = read_changed(arguments.changed)
    scoped = scope is not None

    out = verdict(unit, integration, arguments.diff, arguments.repo, arguments.pull)

    out += [
        "",
        "# Test Coverage (Unit vs Integration)",
        "",
        "| Metric | 🧪 Unit | 🔗 Integration |",
        "|:---|---:|---:|",
    ]
    out += headline(unit, integration)

    out += [
        "",
        "## Coverage by package",
        "",
        "| Package | Unit · Line | Unit · Branch | Integration · Line | Integration · Branch |",
        "|:---|---:|---:|---:|---:|",
    ]
    out += package_rows(unit, integration)

    heading = "Changed files below 100% coverage, per suite" if scoped else "Files below 100% coverage, per suite"
    out += ["", f"## {heading}"]

    if scoped and not scope:
        out += ["", "_No source file changed in this pull request._"]
    else:
        out += ["", "Covered by the *other* suite does not count here — each list is that suite alone."]
        out += section("⚠️ Not fully covered by **unit** tests", gaps(unit, scope), scoped, bool(unit["lines"]))
        out += section(
            "⚠️ Not fully covered by **integration** tests",
            gaps(integration, scope),
            scoped,
            bool(integration["lines"]),
        )

    out += [
        "",
        ":loudspeaker: Thoughts on this report? [Let us know!](https://github.com/codecov/feedback/issues/255)",
        "",
    ]

    os.makedirs(os.path.dirname(arguments.out) or ".", exist_ok=True)
    with open(arguments.out, "w", encoding="utf-8") as handle:
        handle.write("\n".join(out))

    print(f"packages={len(set(unit['packages']) | set(integration['packages']))} scoped={scoped}")


if __name__ == "__main__":
    main()
