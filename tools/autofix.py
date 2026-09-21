#!/usr/bin/env python3
"""Auto-fix: applies templated fixes for a narrow, named set of mechanically-safe gap classes.

Kept strictly separate from `./gradlew test` on purpose (PLAN.md rule 120): a test that
rewrites the code it is checking can never go red under a mutation, which breaks rule 12's
whole discipline — a green suite would stop meaning anything. The guard tests
(LootCoverageTest and friends) stay pure detectors, exactly as they were before this script
existed; this is the other half of the same pair, a separate, explicitly invoked remediation
step a developer (or an LLM) runs after seeing one fail, never automatically and never as part
of `test` itself.

Run:   python tools/autofix.py          (or: ./gradlew fix)
Then:  ./gradlew test                    to confirm the gap this closed is actually gone
Log:   tools/AUTOFIX_LOG.md              every fix this script has ever applied, timestamped

Currently handles one gap class, matching LootCoverageTest's own detection logic exactly
(PLAN.md rule 115): a block registered in ModBlocks.java with no ModBlockLoot entry and no
`.noLootTable()` declaration gets a templated `dropSelf(ModBlocks.X.get());` line appended
after the last existing one. Safe only because rule 115 already established dropSelf as the
right default for a *true absence* — this never touches a block that already has an entry
and never guesses that a block should drop something other than itself; a block that needs a
real loot table (multiple items, chance-based drops, a different item entirely) still needs a
human or an LLM to write that, and this script says so rather than silently guessing wrong.
Extend `GAP_FIXERS` below the same way if another mechanically-safe class turns up — the
point of this file is that the list grows, not that this one case is special.
"""
from __future__ import annotations

import datetime
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
LOG = ROOT / "tools" / "AUTOFIX_LOG.md"


# --------------------------------------------------------------------------- loot coverage
# Mirrors LootCoverageTest.java's own BLOCKS/LOOT paths, INTENTIONALLY_BARE set and regexes
# exactly (rule 46: one fact, one place would prefer this script parse the test instead of
# duplicating its logic — tracked as a real limitation, not an oversight; Python reading Java
# well enough to extract that safely is a bigger, separate job than this leaf needed).
_LOOT_BLOCKS = ROOT / "src/main/java/play/xponer/astronima/registry/ModBlocks.java"
_LOOT_TABLE = ROOT / "src/main/java/play/xponer/astronima/datagen/ModBlockLoot.java"
_LOOT_INTENTIONALLY_BARE = {"GAS_POCKET_CORE"}
_BLOCK_DECL = re.compile(r"DeferredBlock<[^>]+>\s+([A-Z][A-Z0-9_]*)\s*=")
_DROP_SELF_LINE = re.compile(r"^([ \t]*)dropSelf\(ModBlocks\.\w+\.get\(\)\);[ \t]*$", re.MULTILINE)


def _declares_no_loot_table(blocks_src: str, name: str) -> bool:
    at = blocks_src.find(f" {name} =")
    if at < 0:
        return False
    end = blocks_src.find(";", at)
    if end < 0:
        return False
    return ".noLootTable()" in blocks_src[at:end]


def _missing_loot_entries(blocks_src: str, loot_src: str) -> list[str]:
    missing = []
    for name in _BLOCK_DECL.findall(blocks_src):
        if name in _LOOT_INTENTIONALLY_BARE or _declares_no_loot_table(blocks_src, name):
            continue
        if f"ModBlocks.{name}" not in loot_src:
            missing.append(name)
    return missing


def fix_loot_coverage() -> list[str]:
    """Returns the block names it added a `dropSelf(...)` line for, empty if none were needed."""
    blocks_src = _LOOT_BLOCKS.read_text(encoding="utf-8")
    loot_src = _LOOT_TABLE.read_text(encoding="utf-8")
    missing = _missing_loot_entries(blocks_src, loot_src)
    if not missing:
        return []

    matches = list(_DROP_SELF_LINE.finditer(loot_src))
    if not matches:
        print("loot coverage: found gaps but no existing dropSelf(...) line to anchor the "
              "insertion on - ModBlockLoot.java's own shape has changed; fix by hand: "
              + ", ".join(missing), file=sys.stderr)
        return []

    indent = matches[-1].group(1)
    insert_at = matches[-1].end()
    new_lines = "".join(f"\n{indent}dropSelf(ModBlocks.{name}.get());" for name in missing)
    _LOOT_TABLE.write_text(loot_src[:insert_at] + new_lines + loot_src[insert_at:],
                            encoding="utf-8")
    return missing


# --------------------------------------------------------------------------------- the log

def _log(section: str, entries: list[str], detail: str) -> None:
    timestamp = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d %H:%M:%S UTC")
    if not LOG.exists():
        LOG.write_text(
            "# Auto-fix log\n\n"
            "Every fix `tools/autofix.py` (`./gradlew fix`) has ever applied automatically. "
            "Append-only, oldest entry first — this is a history, not something to keep "
            "re-sorting. Nothing in this file is written by a human editing it directly; if a "
            "line here looks wrong, the fix logic in `tools/autofix.py` is what needs fixing, "
            "not this file.\n",
            encoding="utf-8")
    with LOG.open("a", encoding="utf-8") as handle:
        handle.write(f"\n## {timestamp} — {section}\n\n{detail}\n\n")
        for name in entries:
            handle.write(f"- `{name}`\n")


# ------------------------------------------------------------------------------- the runner
# One entry per gap class this script knows how to fix. Each fixer returns the list of things
# it changed (empty if nothing needed fixing) and owns its own log detail line.
GAP_FIXERS = [
    ("loot coverage", fix_loot_coverage,
     "Added `dropSelf(...)` to `ModBlockLoot.java` for these blocks — registered with no loot "
     "table entry of any kind (PLAN.md rule 115's own gap class):"),
]


def main() -> int:
    total = 0
    for section, fixer, detail in GAP_FIXERS:
        changed = fixer()
        if not changed:
            print(f"{section}: nothing to fix")
            continue
        _log(section, changed, detail)
        print(f"{section}: fixed {len(changed)}: {', '.join(changed)}")
        total += len(changed)

    if total == 0:
        print("autofix: nothing needed fixing")
    else:
        print(f"autofix: applied {total} fix(es) - logged to "
              f"{LOG.relative_to(ROOT).as_posix()}. Run ./gradlew test to confirm.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
