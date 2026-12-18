#!/usr/bin/env bash
# Builds the coverage pull request comment from the two suites' JaCoCo reports.
#
# The suites are reported side by side rather than merged. A merged view answers
# whether a line is covered at all; these columns answer which suite covers it,
# which is what separates a method that works from a method that is wired in.
#
# Usage: coverage-comment.sh --unit <jacoco.xml> --integration <jacoco.xml>
#                            --out <comment.md> [--diff <diff-u0.txt>]
#                            [--changed <changed-src.txt>] [--repo <slug>]
#                            [--pull <number>] [--no-header]
set -uo pipefail

python3 - "$@" <<'PY'
import argparse
import os
import re
import xml.etree.ElementTree as ElementTree

SOURCE_ROOT = "src/main/java"

# Mirrors the ignore list in codecov.yml, so the two never disagree.
IGNORED = ("/db/migration/", "/generated-sources/")
IGNORED_FILES = ("ApiApplication.java", "HandlerPointcuts.java")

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
    empty = {"totals": {}, "packages": {}, "lines": {}, "classes": {}}
    if not path or not os.path.exists(path):
        return empty

    try:
        report = ElementTree.parse(path).getroot()
    except ElementTree.ParseError:
        return empty

    packages = {}
    lines = {}
    totals = {}
    classes = {}

    for package in report.findall("package"):
        name = (package.get("name") or "").replace("\\", "/")
        tally = {}

        for declared in package.findall("class"):
            owner = f"{SOURCE_ROOT}/{name}/{declared.get('sourcefilename')}"
            if is_ignored(owner):
                continue
            counted = counters(declared).get("LINE")
            if counted:
                short = (declared.get("name") or "").split("/")[-1]
                classes.setdefault(name, []).append((short, counted))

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

    return {"totals": totals, "packages": packages, "lines": lines, "classes": classes}


def label(package):
    """Renders a package path the way a reader names it, without the root prefix."""
    name = package.replace("/", ".")
    prefix = "com.tokooos."
    return name[len(prefix):] if name.startswith(prefix) else name


def headline(suites):
    """Renders the headline rows, one column per suite that reported."""
    rows = []
    for title, counter in (("Line coverage", "LINE"), ("Branch coverage", "BRANCH")):
        cells = []
        for _, _, report in suites:
            found = report["totals"].get(counter)
            cells.append(percentage(*found) if found else "—")
        rows.append("| {} | {} |".format(title, " | ".join(cells)))
    return rows


def package_rows(suites):
    """Renders one row per package, in the order a reader walks the tree."""
    names = set()
    for _, _, report in suites:
        names |= set(report["packages"])

    rows = []
    for name in sorted(names):
        cells = []
        for _, _, report in suites:
            counters_for = report["packages"].get(name, {})
            for counter in ("LINE", "BRANCH"):
                found = counters_for.get(counter)
                cells.append(percentage(*found) if found else "—")
        rows.append("| {} | {} |".format(label(name), " | ".join(cells)))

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


def verdict(suites, diff_path, repo, pull):
    """Renders the header, saying whether this change left a reachable line untested."""
    link = f"https://app.codecov.io/gh/{repo}/pull/{pull}?dropdown=coverage&src=pr&el=h1"
    out = [f"## [Codecov]({link}) Report", ""]

    uncovered = []
    for target, numbers in read_added_lines(diff_path).items():
        if not target.startswith(SOURCE_ROOT) or is_ignored(target):
            continue
        for number in sorted(numbers):
            seen = [report["lines"].get(target, {}) for _, _, report in suites]
            if not any(number in hits for hits in seen):
                continue
            if any(hits.get(number, False) for hits in seen):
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


def write(path, rendered):
    """Writes the rendered report, creating the directory it belongs in."""
    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        handle.write("\n".join(rendered) + "\n")


RULE = "=" * 40

NAME_WIDTH = 72


def text_report(suites):
    """Renders the plain text listing a terminal reads, one block per suite."""
    out = []

    for _, short, report in suites:
        line = report["totals"].get("LINE")
        branch = report["totals"].get("BRANCH")
        out.append(RULE)
        out.append(f"{short} Coverage Summary")
        out.append(RULE)
        out.append("")
        out.append(
            "line {}   branch {}".format(
                percentage(*line) if line else "—",
                percentage(*branch) if branch else "—",
            )
        )
        out.append("")

        if not report["packages"]:
            out.append("  no coverage recorded")
            continue

        for package in sorted(report["packages"]):
            counted = report["packages"][package].get("LINE")
            out.append(
                "{:<{width}}{:>6}".format(
                    label(package),
                    percentage(*counted) if counted else "—",
                    width=NAME_WIDTH,
                )
            )
            for declared, measure in sorted(report["classes"].get(package, [])):
                out.append(
                    "{:<{width}}{:>6}".format(
                        f"  {declared}",
                        percentage(*measure),
                        width=NAME_WIDTH,
                    )
                )
            out.append("")

    return out


def main():
    """Assembles the report and writes it where its reader will pick it up."""
    parser = argparse.ArgumentParser(
        prog="coverage-comment.sh", description="Build the coverage report."
    )
    parser.add_argument("--unit", default="")
    parser.add_argument("--integration", default="")
    parser.add_argument("--out", required=True)
    parser.add_argument("--diff", default="")
    parser.add_argument("--changed", default="")
    parser.add_argument("--repo", default="")
    parser.add_argument("--pull", default="0")
    parser.add_argument("--no-header", action="store_true")
    parser.add_argument("--text", action="store_true")
    arguments = parser.parse_args()

    suites = []
    if arguments.unit:
        suites.append(("🧪 Unit", "Unit", read_report(arguments.unit)))
    if arguments.integration:
        suites.append(("🔗 Integration", "Integration", read_report(arguments.integration)))

    if not suites:
        parser.error("at least one of --unit or --integration is required")

    if arguments.text:
        write(arguments.out, text_report(suites))
        print(f"suites={len(suites)} text")
        return

    scope = read_changed(arguments.changed)
    scoped = scope is not None

    out = []
    if not arguments.no_header:
        out += verdict(suites, arguments.diff, arguments.repo, arguments.pull) + [""]

    title = " vs ".join(short for _, short, _ in suites)
    out += [
        f"# Test Coverage ({title})",
        "",
        "| Metric | {} |".format(" | ".join(name for name, _, _ in suites)),
        "|:---{}".format("|---:" * len(suites) + "|"),
    ]
    out += headline(suites)

    columns = []
    for _, short, _ in suites:
        columns += [f"{short} · Line", f"{short} · Branch"]

    out += [
        "",
        "## Coverage by package",
        "",
        "| Package | {} |".format(" | ".join(columns)),
        "|:---{}".format("|---:" * len(columns) + "|"),
    ]
    out += package_rows(suites)

    subject = "Changed files" if scoped else "Files"
    suffix = ", per suite" if len(suites) > 1 else ""
    out += ["", f"## {subject} below 100% coverage{suffix}"]

    if scoped and not scope:
        out += ["", "_No source file changed in this pull request._"]
    else:
        if len(suites) > 1:
            out += ["", "Covered by the *other* suite does not count here — each list is that suite alone."]
        for _, short, report in suites:
            out += section(
                f"⚠️ Not fully covered by **{short.lower()}** tests",
                gaps(report, scope),
                scoped,
                bool(report["lines"]),
            )

    if not arguments.no_header:
        out += [
            "",
            ":loudspeaker: Thoughts on this report? [Let us know!](https://github.com/codecov/feedback/issues/255)",
        ]

    out.append("")

    write(arguments.out, out)

    print(f"suites={len(suites)} scoped={scoped}")


if __name__ == "__main__":
    main()
PY
