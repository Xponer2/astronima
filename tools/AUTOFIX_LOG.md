# Auto-fix log

Every fix `tools/autofix.py` (`./gradlew fix`) has ever applied automatically. Append-only, oldest entry first — this is a history, not something to keep re-sorting. Nothing in this file is written by a human editing it directly; if a line here looks wrong, the fix logic in `tools/autofix.py` is what needs fixing, not this file.

## 2026-09-07 08:54:09 UTC — loot coverage

Added `dropSelf(...)` to `ModBlockLoot.java` for these blocks — registered with no loot table entry of any kind (PLAN.md rule 115's own gap class):

- `PARAFFIN_THERMAL_MASS`
