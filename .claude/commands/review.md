---
description: Review the change and, with a spec number, verify and tick its Definition of done
argument-hint: [spec number, e.g. 03]
---

Run the `code-reviewer` agent on the current change.

It is the gate that runs **after** the other agents have generated the
code. It runs the suites and the three analysers, reviews what they cannot
see, and is the only agent permitted to tick a Definition of done.

If `$1` is given, it is the spec in `docs/identity-module/specs/` to
verify: the agent checks that spec's acceptance items and its Definition of
done, ticking only what it proved by running a command in this session.

If `$1` is empty, review the change without ticking anything.

Remind it of the two rules it exists to enforce:

- A box is ticked from a command run now, never from reading.
- An analyser with no data on this branch is not a passing analyser.

Report back: the verdict, every box left empty with its reason, and the one
thing to fix first. Do not commit. Do not push.
