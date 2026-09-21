# Roadmap — which document, in which order

A navigation aid, not a plan. Every claim here is a pointer; the plans themselves live where they
always did. If this file and a design document disagree, **the design document is right** and this
one is stale — fix it here.

---

## 1. Which document owns what

| Document | Owns |
|---|---|
| [PLAN.md](PLAN.md) | the 70 architecture rules, the version ladder (v0.2 → v1.0), phase status |
| [TIERS.md](TIERS.md) | the 7-rung item ladder — **generated** from `crafting/Tiers.java`, never edited by hand |
| [BACKLOG.md](BACKLOG.md) | systems work that is not content; pulled only when a tier needs it |
| [PLAYTEST.md](PLAYTEST.md) | what a human has to look at, because no gate draws a frame |
| [LORE.md](LORE.md) | the fiction |
| [NEXT-SESSION.md](NEXT-SESSION.md) | the session bootstrap prompt |
| `design/*.md` | one document per system, written before its code (rule 8) |

---

## 2. The current front — the codex and the research layer

Two design documents, written together, sharing one kit.

```
codex-rework.md ──── C0 layout ──── C1 motion ──── C2 panels ──┬── C5 figures
      │                                                        ├── C6 status strip
      │                                                        └── C7 screen split
      │
      └──────────── C4 calculators (codex-calculator.md) ────── C3 charts
                                │
astra-research.md ── M1 state ── M2 archive+atlas ── M3 sky ── M4 the loop ── M5 gates ── M6 debt
                                        ▲
                                        └── needs C0–C2
```

**REVISED 2026-08-21 — C0/C1/C2/C6 shipped, but not by building this diagram's steps 1–4.** LDLib2
landed as a hard dependency mid-rework and the codex was rebuilt on it wholesale (`CodexUi.java`);
see [codex-rework.md](design/codex-rework.md)'s implementation note for the full account. In this
diagram's own terms: C0/C1/C2's *outcomes* exist (adaptive layout, real animation, panelled pages),
C6 (status strip) shipped for real on 2026-08-21, C5 (figures) is untouched and still open, and C7
(screen split) is moot as written — `CodexUi.java` is 1030 lines today, its own split candidate.
M2's "needs C0–C2's kit" is satisfied in the sense that matters: `AtlasUi.java` exists, built on
the same LDLib2 stack, ready for M2 whenever the magic tier has content to put in it (§3, decision
3).

### Do them in this order

| # | Step | Document | Why here | Status |
|---|---|---|---|---|
| 1 | **C0** — adaptive layout | [design/codex-rework.md](design/codex-rework.md) §3 | everything else needs room; nothing else can be judged until the book fills the window | shipped (LDLib2) |
| 2 | **C1** — the motion kit | [design/codex-rework.md](design/codex-rework.md) §4 | the maths already exists (`Reveal`, `HudPaint`); this is wiring plus two guards | shipped (LDLib2) |
| 3 | **C2** — panels, cards, palette | [design/codex-rework.md](design/codex-rework.md) §5 | the last piece before the book stops looking like a 2015 mod | partially shipped (LDLib2) |
| 4 | **C5, C6, C7** — figures, strip, split | [design/codex-rework.md](design/codex-rework.md) §7–9 | independent of each other; take in any order | C6 + C7 shipped 2026-08-21; C5 open |
| 5 | **M1** — research state + `/astronima research` | [design/astra-research.md](design/astra-research.md) §8 | MC-free model with an honest first consumer (rules 1, 13) | **built** — [leaf plan](design/astra-research-m1.md) |
| 6 | **M2** — the archive block and the atlas | [design/astra-research.md](design/astra-research.md) §5 | needs C0–C2's kit — satisfied, `AtlasUi.java` exists | **partial** — object nodes at real positions built ([leaf plan](design/astra-research-m2a.md)); block, rail, node pane, real §6.1 backdrop open |
| 7 | **M3** — the sky projection | [design/astra-research.md](design/astra-research.md) §6 | the one leaf with real render risk (rule 50); has a named fallback | open |
| 8 | **M4** — laying evidence, resolve | [design/astra-research.md](design/astra-research.md) §4 | the loop becomes playable | **partial** — first claim resolvable end to end ([leaf plan](design/astra-research-m4a.md)); two of §3.3's three claims still open |
| 9 | **M5** — gates + `CraftingTree` | [design/astra-research.md](design/astra-research.md) §7 | **must not be reached with M4's gates already shipped** — the reachability proof comes first | open |
| 10 | **C4 → C3** — calculators, then charts | [design/codex-calculator.md](design/codex-calculator.md) | the largest single piece; a chart is a calculator with its controls removed | **C4a built 2026-08-21** ([leaf plan](design/codex-calculator-c4a.md)); C4b–C4f, C3 open |
| 11 | **M6** — decoherence debt | [design/astra-research.md](design/astra-research.md) §9 | after the loop is real | open |

**Model split** (standing preference): planning on Opus, implementation on Sonnet. Steps 5–11 above
are all still planned-not-built; each still needs its own leaf plan before code (rule 10's second
half). Steps 1–4 are past that stage for the parts marked shipped above.

---

## 3. Decisions taken, and what would undo them

Four, all recorded as stated assumptions inside the documents rather than as silent choices:

1. **REVISED 2026-08-21 — two visual languages, not one.** Originally "one visual language across
   the engineering book and the atlas, overruling it changes `CodexPalette` only." The user later
   explicitly asked for the opposite: engineering interfaces read as scientific instruments, magic
   interfaces read as magic. `CodexUi.java` and `AtlasUi.java` are separately styled screens on
   purpose, not two coats of paint over one shared palette module.
   → [codex-rework.md](design/codex-rework.md) §1, implementation note.
2. **REVISED 2026-08-20 — the atlas rides on a personal item, not a block alone.** Originally "a
   block, not a portable book"; the user asked for a portable Celestial Atlas, earned through a
   per-world ritual rather than crafted. Whether a station block still exists for the *resolve*
   verb specifically is now open, not settled.
   → [astra-research.md](design/astra-research.md) §5, §5.2 (the ritual note — an idea, not a plan).
3. **The item exists in code today with no way to obtain it, on purpose.** No recipe, no loot
   table, an empty (not lying) JEI page. `CelestialAtlasItem` + `AtlasScreen` are the honest stub
   until the ritual in §5.2 gets designed.
   → [astra-research.md](design/astra-research.md) §5.2's closing note;
   [PLAYTEST.md](PLAYTEST.md) §CY for how to check it by hand.
4. **C0 + C1 first.** The whole book improves without a single page being edited.
   → §2 above.

---

## 4. The consolidation pass — done 2026-08-20

| Was | Now |
|---|---|
| `PLAN.md`'s tail held a second, contradictory design for the magic tier (aether types, aspects, knowledge shards, golems, Warp) with nothing marking it historical | moved to [design/astra-incognita-gdd.md](design/astra-incognita-gdd.md), marked **superseded**, with a table of what was taken and what was refused; `PLAN.md` carries a pointer |
| `stitch/` looked like design and held two design systems that contradict each other | [stitch/README.md](stitch/README.md) marks the whole directory prototype input, names the contradiction, and lists what was taken. Nothing deleted — the directory is not tracked by git |
| Six design documents said nothing about whether they were current | all six now carry a `Status:` line, and the two that could not be fully verified say so rather than claiming more than was checked |
| `design/` had no index | [design/README.md](design/README.md), **generated** by `tools/design_index.py` from the documents' own status lines |
| The magic calculator roster existed in two places | `codex-calculator.md` §5.3 is the roster of record; `astra-incognita.md` §9.4 argues for them and points at it |
| Nothing kept any of this true | `DesignIndexTest` — every document declares a status, and the index is not stale. Mutation-verified both halves |

**And it turned up a live bug, now rule 70.** The new guard was run against a document carrying the
exact fault it was written to catch, and the build reported UP-TO-DATE and passed: `design/` and
`tools/` were not declared inputs of the `test` task, so guards that read them were served from
cache. `CodexDiagramFreshnessTest` and `CodexPortTest` had the same hole against
`tools/textures.py` and had had it the whole time. Fixed in `build.gradle`.

Suite after the pass: **1481 unit tests green, 0 skipped.**

### Still owed

- **Eleven design documents predate rule 12** and have no test plan and no mutation record.
  `ArchitectureRulesTest.PREDATE_RULE_12` names every one of them and refuses new entries. The debt
  is listed, not paid, and paying it means writing real plans rather than plausible ones.
- **`decontamination.md` and `chronic.md`** are marked *sim core built* with an explicit note that
  their player-facing verbs were **not** re-verified. Somebody should check them against the
  registry and either promote or downgrade the status.
