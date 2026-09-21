# Leaf plan — platinum-group metal

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Every test is a player scenario (rule 11) entered through the
> door the player uses (rule 13); plan the test before writing it (rule 12) and prove it can fail.

Status: **partially shipped, scope revised mid-leaf.** First material out of the real
iron-meteorite chemistry the user supplied (Fe, Ni, Co, Au, the full PGM suite, Ga/Ge, Cu, W, Re,
Cr; plus troilite/schreibersite/cohenite/graphite/silicate inclusions) — chosen first because it
had a real, immediate, already-built consumer, not because it was the easiest to draw.

**Revision, decided mid-implementation:** wiring §2.3/§2.4 (the winnowing-table extraction branch
and the Sabatier catalyst swap) turned out to require fixing `ProcessingMenu`'s winnower slot-
count gap first (§1.2/§1.3 below) — real, pre-existing, and out of scope for a single-item leaf.
The user's own call: register the mineral and the item now; the winnowing-table wiring and the
catalyst upgrade wait for the interface rework already planned for this mod's screens (the same
LDLib2 move the codex already made). **§2.3 and §2.4 below are therefore the intended future
mechanic, not what shipped** — kept in this document because the physical reasoning
(density-driven extraction, durable-catalyst upgrade) does not change, only its timing.

---

## 0. What this builds

**Platinum-group metal** (Pt, Pd, Ir, Os, Ru, Rh, modelled as one mineral — real iron meteorites
report them as a group because they occur together, as native alloy inclusions in the metal
phase, not as six separate mod items) becomes:

1. A new `Mineral`, present only in metal-rich seams (never in ordinary chondrite — PGMs
   concentrate in the metallic phase, which the silicate-dominant chondrite body barely has).
2. Extracted by the **winnowing table**, not the magnetic separator — real platinum is barely
   magnetic; its real extraction method on Earth is density separation (panning), which is
   exactly what the winnowing table already simulates.
3. A **durable catalyst upgrade** for the Sabatier reactor (and, if it fits as cleanly, the Bosch
   reactor) — real ruthenium is one of the best known Sabatier catalysts, and this is where the
   research turned up an existing slot rather than needing an invented one.

---

## 1. What checking the real code turned up

### 1.1 Separation physics is already generic — this is genuinely just data

`MagneticSeparation.pullFraction` and `Elutriation.stayFraction` read `mineral
.magneticSusceptibility()` / density directly, iterating `feed.masses().entrySet()`. A new
`Mineral` with correct physical constants behaves correctly in the existing separation model with
**zero new branching in either physics class.**

### 1.2 But the machines only convert one named mineral into an item each — this is the real work

`WinnowingTableBlockEntity.run()` and `MagneticSeparatorBlockEntity.run()` both explicitly read
`result.heavies()/.concentrate().massOf(Mineral.KAMACITE)` by name; every other mineral's mass in
the "valuable" stream is currently folded into bulk spoil. The machine's own comment states why,
plainly: *"an item produced by the ton with nothing to do with it is precisely what
`NoDeadEndsTest` was written to catch."* Adding a mineral to `OreBody` alone would produce nothing
a player can see — a real extraction branch is required, not optional.

### 1.3 The Sabatier reactor's catalyst slot is a real, existing door

`SabatierReactorBlockEntity.SLOT_CATALYST` accepts exactly `PURE_NICKEL`, shrunk by
`NICKEL_PER_BATCH` (1) every batch — *"a real heterogeneous catalyst is not stoichiometrically
consumed... a named simplification,"* the class's own doc already says. `ElectrolysisCell
BlockEntity.SLOT_ELECTRODE` already establishes the alternative pattern this leaf uses:
*"equipment, not a reagent... no wear"* — an item dropped into a slot, read by identity, never
shrunk. Platinum-group metal fits that second pattern exactly: expensive, precious, durable.

### 1.4 `NoDeadEndsTest` names the exact trap to avoid

Its own history: *"separator tailings, produced by the ton and used by nothing, with a
description promising later tiers that do not exist yet."* Several existing terminal items are
explicitly marked with **the refusal to invent a future phase as an excuse** (`carbon_powder`,
`sulfuric_acid`, `sintered_frame`: *"inventing one now would be the lie this state exists to
avoid"*). This leaf's catalyst item must have a real, working use *today* — which §1.3 gives it —
or it must honestly declare itself terminal with a true reason, the way the electrodes do.

---

## 2. The numbers

### 2.1 `Mineral.PLATINUM_GROUP`

| Property | Value | Why |
|---|---|---|
| Formula | `Pt,Pd,Ir,Os,Ru,Rh` | Real elements, modelled as one mineral because they occur together |
| Density | 19.0 g/cm³ | Weighted toward platinum (the most abundant PGM in most iron meteorites); iridium/osmium run denser still (~22), platinum itself is 21.45 — 19 is a defensible group average, not platinum alone |
| Magnetic susceptibility | 0.003 | Platinum is weakly paramagnetic — a magnet does essentially nothing to it, which is *why* it needs the winnowing table rather than the separator, not an arbitrary low number |
| Metal mass fraction | 1.0 | Native alloy, exactly like kamacite — no oxide or sulfide bond to break |
| Tier | `MECHANICAL` | Same reasoning as kamacite: already metal, no chemistry needed to use it |

### 2.2 `OreBody.metalRich()` gets a trace fraction

Real iron meteorites carry PGMs at parts-per-million to low parts-per-thousand of the metal
phase — genuinely trace, unlike kamacite's tens of percent. Proposed: **0.003** (0.3%) of the
metal-rich body's mass, renormalized in with the rest (`OreBody.of` already divides by the
fraction sum, so adding a small entry does not need every other fraction hand-adjusted).
`chondrite()` is untouched — no PGM entry there, matching the real absence of native metal (and
therefore PGM) from the silicate-dominant assemblage.

### 2.3 Winnowing table's new extraction branch — **corrected once, and the correction matters**

Given density 19.0 g/cm³ (denser than kamacite's 7.9), `Elutriation.stayFraction` concentrates it
into `heavies` at least as strongly as kamacite — real physics, not tuned to be generous. The
branch: `result.heavies().massOf(PLATINUM_GROUP)`, converted to a new item,
**`platinum_group_grains`** (naming it to sit beside its sibling `iron_nickel_grains`, produced by
the same machine).

**The first draft of this section proposed a rate 50× `GRAMS_PER_HEAVY` (2750g) and it was wrong
in a way that mattered: a batch never accumulates mass across calls.** `WinnowingTableBlockEntity
.run()` processes exactly one `OreGrade.GRAMS_PER_BLOCK` (4000g) per call, computes its `Split`,
and returns — nothing carries a remainder to the next call. At the real, renormalised fraction
(§2.2), one batch of metal-rich rock contains ≈ **11.96 g** of platinum-group mass before
separation, and `stayFraction` at `BEST_SHARPNESS` recovers at most ≈ **92.5%** of it into
heavies — **≈ 11.07 g at best, ≈ 5.98 g at worst (unsorted feed).** A 2750g threshold would never
be crossed by any single batch, ever: the item would be unobtainable by construction, not merely
rare. Caught by computing the real per-batch numbers before writing the code, not after.

**Corrected rate: `GRAMS_PER_PLATINUM = 10.0`.** This sits inside the real achievable range
(5.98–11.07 g), which makes it a genuine skill gate rather than an on/off switch: `floor(mass /
10)` only reaches `1` once the feed is ground fine enough to push `stayFraction` above roughly
0.84 — around the top fifth of the fineness range. Below that, the batch yields nothing. This is
deterministic, not a dice roll — the existing separation model has no randomness in it anywhere,
and inventing some for this one mineral would be a second, needless departure from the rest of
the chain.

### 2.4 The Sabatier reactor's catalyst upgrade

`SLOT_CATALYST` accepts `platinum_group_grains` as an alternative to `PURE_NICKEL`: same
`BATCH_WORK`, same stoichiometry — **the only difference is durability.** Nickel shrinks by
`NICKEL_PER_BATCH` every batch; platinum-group does not shrink at all, exactly matching the
electrode precedent's *"no wear"* rule. This is the entire mechanical payoff: a real, permanent
upgrade a player earns through real prospecting and real winnowing, not a bigger number bolted on.

**Bosch reactor is deliberately left out of this leaf.** Its catalyst is `IRON_POWDER`
(iron itself, not nickel) — real Bosch catalysts are usually iron or cobalt, and platinum-group
metals are not the standard choice there the way ruthenium is for Sabatier. Extending the upgrade
to Bosch without a real reason would be the same "add scope because it is nearby" mistake this
plan is trying to avoid elsewhere.

---

## 3. What actually shipped this pass

Registered and tested; **no extraction, no catalyst wiring** — see the revision note above.

- `Mineral.PLATINUM_GROUP` (§2.1), formula `(Pt,Pd,Ir,Os,Ru,Rh)` — a solid-solution site, the
  same notation kamacite's `(Fe,Ni)` already uses, extended from two members to six. All six
  symbols already existed in `Element` (Ru, Rh, Pd, W, Os, Ir, Pt, Au were all already there from
  earlier chemistry work) — only the enclosing parentheses were missing from the first draft, and
  `FormulaTest.everyMineralFormulaIsEitherRealOrKnownNotToBe` caught the bare comma-list failing
  to parse before it shipped.
- `OreBody.metalRich()`'s trace fraction (§2.2).
- `ModItems.PLATINUM_GROUP_GRAINS`, its procedurally-drawn texture (`tools/textures.py`, a new
  `PLATINUM_PAL` and `tex_item_platinum_grains`, sparser and brighter than its sibling
  `tex_item_grains` rather than a recolour of it), English and Russian display names, and a
  creative-tab entry.
- Declared honestly unreachable in `JeiCoverageTest.DELIBERATELY_BARE`, the exact pattern
  `celestial_atlas` already uses for a different pending system — and *not* added to
  `CraftingTree`/`ModRecipeProvider`'s `itemLookup()`, so `NoDeadEndsTest` and
  `BootstrapReachabilityTest` never see it and cannot be broken by its absence of a recipe.

### Rule-10 plan (what shipped)

| | |
|---|---|
| **Does what** | Makes platinum-group metal a real, physically-grounded part of the ore model, and gives it a real registered item — ahead of the mechanic that will produce it |
| **Player does what** | Nothing yet — not obtainable in survival this pass, by design |
| **Player sees what** | The item exists (creative tab, JEI shows an honest empty page, not a broken one) |
| **Learns it how** | N/A this pass |
| **Fails how** | N/A — nothing is reachable yet, so nothing can fail for the player |
| **Proven how** | `FormulaTest` (the formula really parses as six real elements), a full run of every existing ore/separation/language/JEI-coverage guard confirming nothing already shipped broke |

### Test plan (rule 12) — what shipped

**Variants.** Every existing `Mineral`-iterating test (`FormulaTest`, `OreBodyTest`-adjacent
suites, `MagneticSeparation`/`Elutriation` tests) re-run with the new enum member present, since
several of them iterate `Mineral.values()` generically.

**Expected outcome.** The full suite stays green with the new mineral in it — the headline claim
being that *nothing* generic broke by adding a ninth mineral, which is exactly what §1.1's
"separation is already generic" finding predicted.

**Then prove it can fail (rule 12's second half) — done, twice, both real:**

1. **First mutation, found before any test was written for it:** the initial formula string
   `"Pt,Pd,Ir,Os,Ru,Rh"` (no parentheses) failed `FormulaTest
   .everyMineralFormulaIsEitherRealOrKnownNotToBe` immediately on the first full-suite run —
   caught by an existing guard, not a new one written for this leaf. Fixed by wrapping it as a
   solid-solution site, `(Pt,Pd,Ir,Os,Ru,Rh)`.
2. **Second, the same run:** the English-only language entry failed `LanguageTest
   .everyEnglishStringHasARussianOne` — fixed by adding the missing `ru_ru.json` line.

Both are real defects an existing test caught on the first try, which is itself evidence the
guards are doing their job rather than passing by construction.

---

## 4. The future mechanic — §2.3/§2.4, not built this pass

### Rule-10 plan (once wired)

| | |
|---|---|
| **Does what** | Adds platinum-group metal as a real, winnowed, trace find, and lets it permanently upgrade the Sabatier reactor's catalyst so it never needs re-feeding |
| **Player does what** | Prospects and winnows metal-rich ore as before; occasionally gets a platinum-group grain instead of iron-nickel; drops it into a running Sabatier reactor's catalyst slot once and never touches that slot again |
| **Player sees what** | A new, visually distinct grain in their winnowing output; the Sabatier reactor's catalyst slot holding a stack that never shrinks |
| **Learns it how** | By winnowing enough ore to notice the rare item, and by JEI/the codex explaining the swap directly, matching how the nickel recipe is already documented |
| **Fails how** | No new failure mode — this is a strict upgrade path with no penalty for not having it yet |
| **Proven how** | A wiring check that the Sabatier reactor's catalyst-acceptance and shrink logic really branch on the new item (source-level, matching `MicrogravityWiringTest`'s pattern, since `ProcessingBlockEntity` needs a bootstrapped game the same way `AsteroidChunkGenerator` does); `NoDeadEndsTest` extended or satisfied without a new terminal entry, whichever the real consumption graph demands at that time |

### Test plan (rule 12), once wired

**Variants.** A Sabatier reactor with nickel in the catalyst slot (shrinks), with platinum-group
(does not shrink), and with neither (no feed). Winnowing feed at the fineness values around
§2.3's real threshold — just below and just above the point where `stayFraction` crosses 10g.

**Player behaviours.** Winnows metal-rich ore repeatedly until a platinum-group grain appears —
which, per §2.3's honest math, requires deliberately fine grinding, not luck. Drops it into a
running Sabatier reactor and lets many batches complete, checking the stack size never drops.
Swaps back to nickel and confirms it still shrinks as before — the new branch must not have
broken the old one. Also exercises the already-known winnower GUI gap this leaf did not fix: does
extending it to four real slots finally also expose `SLOT_LIGHTS`, and if so that fix needs its
own scenario, not an assumption that it rode along for free.

**World events.** Save/load with a platinum-group catalyst mid-installation. A reactor with a
part-consumed nickel stack, then swapped to platinum-group — no batch should be lost or
double-charged in the transition.

**Expected outcome.** The headline claims: platinum-group's real, low magnetic susceptibility
means the magnetic separator does *not* meaningfully concentrate it (only the winnowing table
does); the winnowing table's new branch produces the item at the rate §2.3's corrected arithmetic
predicts; the Sabatier reactor accepts either catalyst and only nickel is ever consumed.

**Deliberately uncovered.** Whether the drop rate *feels* right in an actual playthrough —
`PLAYTEST.md`, same as every other worldgen rarity in this mod.

**To prove once written (rule 12's second half, not yet run — nothing exists to mutate):** mutate
the reactor's `hasFeed()`/`finishBatch()` to shrink platinum-group the same as nickel and confirm
the no-shrink test goes red. Mutate the winnowing branch to read the wrong mineral and confirm the
extraction-rate test catches it.

---

## 5. Open questions

1. **The trace fraction (§2.2, 0.3%)** and **the corrected 10g threshold (§2.3)** are both
   rule-41 numbers — stated as an intended rarity, not derived, and want a playtest.
2. **Whether other PGM-real uses exist worth building later** — electrical contacts, high-
   temperature equipment — deliberately not attempted here; this leaf ships the one real,
   existing consumer and stops.
3. **Texture**: drawn with `tools/textures.py`'s existing procedural pipeline (ramps, dithering,
   scuffing — the same system `iron_nickel_grains` already uses), not hand-authored pixel art.
