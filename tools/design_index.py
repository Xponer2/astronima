#!/usr/bin/env python3
"""Generates design/README.md — the index of design documents.

Why this is generated rather than written: a hand-kept index of fifty-nine files is an index that
is wrong, and the same argument that put the codex's contents in `CodexBook` rather than in a page
somebody edits (rule 20). The status shown for each document is **the document's own `Status:`
line**, not a second opinion about it, so the index cannot disagree with the thing it indexes.

Run:  python tools/design_index.py
Check: DesignIndexTest fails the build when the committed README is stale.
"""

from __future__ import annotations

import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
DESIGN = ROOT / "design"
OUT = DESIGN / "README.md"

HEADER = """# design/ — the index

> **Generated from the documents themselves by `tools/design_index.py`.** Do not edit by hand —
> regenerate with `python tools/design_index.py`. The status column is each document's own
> `Status:` line, condensed; if a status here looks wrong, the document is what needs fixing.

Every design document declares a status in its first lines (rule 8's companion: a document that
cannot say whether it is current will be believed anyway). `DesignIndexTest` fails the build when a
document has no status line, or when this file is stale.

| Marker | Means |
|---|---|
| **built** | shipped and, where the document says so, guarded |
| **partial** | some phases in, some named as not |
| **designed** | written before code; nothing built from it yet |
| **superseded** | kept as history; something else is the design of record |

"""

FOOTER = """
---

## Where to start

[../ROADMAP.md](../ROADMAP.md) — which document, in which order, and what the current front is.
"""


def classify(status: str) -> str:
    """The document's own words, condensed to one marker. Order matters: the first match wins."""
    low = status.lower()
    if "superseded" in low:
        return "superseded"
    # Written-before-code phrasings, checked first because several of them contain the word "built"
    # further along ("design, written before code. The previous implementation is condemned").
    for phrase in ("plan only", "written before code", "no code until", "nothing built",
                   "not yet built"):
        if phrase in low:
            return "designed"
    for phrase in ("partial", "sim core", "identification core", "◐", "started",
                   "building this session", "deferred", "blocked", "rejected", "server-side"):
        if phrase in low:
            return "partial"
    for phrase in ("built", "done", "complete", "works end to end", "reworked",
                   "mutation-verified", "gametested", "verified"):
        if phrase in low:
            return "built"
    return "designed"


def title_of(text: str, fallback: str) -> str:
    match = re.search(r"^#\s+(.+?)\s*$", text, re.MULTILINE)
    if not match:
        return fallback
    heading = match.group(1)
    for prefix in ("System Design — ", "Source material — "):
        if heading.startswith(prefix):
            heading = heading[len(prefix):]
    return heading


def status_of(text: str) -> str | None:
    """The whole `Status:` paragraph, joined and condensed — several of them wrap over lines, and a
    status read as its first line only says the opposite of what the document meant twice."""
    lines = text.splitlines()
    for i, line in enumerate(lines):
        if not line.startswith("Status:"):
            continue
        block = [line[len("Status:"):].strip()]
        for follow in lines[i + 1:]:
            if not follow.strip():
                break
            block.append(follow.strip())
        joined = " ".join(block)
        joined = joined.replace("**", "").replace("*", "")
        first = re.split(r"(?<![A-Z0-9])\.(?:\s|$)", joined)[0].strip().rstrip(",;:")
        return (first[:117] + "…") if len(first) > 118 else (first or None)
    return None


def render() -> str:
    rows = []
    missing = []
    for path in sorted(DESIGN.glob("*.md")):
        if path.name == "README.md":
            continue
        text = path.read_text(encoding="utf-8")
        status = status_of(text)
        if status is None:
            missing.append(path.name)
            continue
        rows.append((path.name, title_of(text, path.stem), classify(status), status))

    if missing:
        print("design documents with no Status: line - " + ", ".join(missing), file=sys.stderr)

    body = ["| Document | What it designs | Status | Its own words |", "|---|---|---|---|"]
    for name, title, marker, status in rows:
        body.append(f"| [{name}]({name}) | {title} | **{marker}** | {status} |")
    return HEADER + "\n".join(body) + "\n" + FOOTER


def main() -> int:
    text = render()
    if "--check" in sys.argv:
        current = OUT.read_text(encoding="utf-8") if OUT.exists() else ""
        if current != text:
            print("design/README.md is stale - run python tools/design_index.py", file=sys.stderr)
            return 1
        return 0
    OUT.write_text(text, encoding="utf-8", newline="\n")
    print(f"wrote {OUT.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
