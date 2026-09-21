# Leaf plan — crust sounding, the tier's aspect system

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **◐ the model and the real instrument built and proven, 2026-08-30 — the real per-position
glow colour not yet.** Roadmap leaf 3 of [astra-field-live.md](astra-field-live.md) §5. Elaborates
[astra-systems.md](astra-systems.md) §3.3 ("the best idea in this document") and
[astra-content.md](astra-content.md) §4's real 11-band alphabet. Depended on leaf 2
([astra-extraction-loop.md](astra-extraction-loop.md), built — the field meter was this leaf's own
instrument precedent) and the existing ore tier (`sim/ore/Mineral`, `sim/ore/OreBody`, real,
already-placed worldgen ore blocks).

**What is actually built:** `sim/astra/CrustSounding` (the pure model, §2 below, mutation-tested)
and `astra/CrustColumn.scanBelow` (the real, 32-block column scan against already-placed
`ASTEROID_ROCK`/`METAL_RICH_ORE`/`ILMENITE_ORE` blocks) — shared, rule 46, between
`item/AstraSounderItem` (the real handheld instrument, mirroring `AstraFieldMeterItem`'s exact
chat-report shape) and the `/astronima magic astra sounding` debug command that was this leaf's own
honest first consumer before the item existed. Proven end to end by a real GameTest that places
real ore blocks and checks the scan against `OreBody`'s own arithmetic — not a value this leaf's
own code merely asserts about itself — with a real mutation (dropping the ilmenite branch)
confirmed to turn it red before being reverted. Two real codex pages exist where none did before:
`codex/instruments/crust_sounding.md` (the alphabet, the unaccounted discovery hook) and a
shortened JEI usage note pointing at it (`JeiCoverageTest` caught the first, too-long draft
honestly, before it shipped).

---

## 0. The headline idea, stated once

Astra leaves the core with one spectrum. Different minerals absorb different parts of it on the
way up, so **what reaches an instrument at a real position is a readout of everything really
beneath it** — not an invented "aspect" token, an actual absorption signature over real, already-
placed ore. `sim/ore/Mineral` already holds real densities and formulas for nine of the alphabet's
ten known minerals; the tenth (ice) and the eleventh ("unaccounted") are named honestly below as
real, current gaps rather than built around.

---

## 1. What already exists, checked directly (rule 2) before designing against it

Verified against the real source, not assumed:

- **No runtime "what mineral is at `(x, y, z)`" query exists.** `worldgen/AsteroidChunkGenerator
  .selectBlock` decides a column's real block (`ModBlocks.ASTEROID_ROCK`, `METAL_RICH_ORE`, or
  `ILMENITE_ORE`) once, at generation time, from `AsteroidBody.shellCoordinate` plus a per-position
  noise/hash roll. That decision is never re-derivable at runtime except by reading the real,
  already-placed block — which is exactly what a sounding instrument should do anyway (astra-
  systems.md §12's own test-plan language: "a crust sounding over known minerals reports those
  minerals and nothing else" — the real world, not a re-rolled approximation of it).
- **The grade-to-composition mapping is real and already built.** `OreCrusherBlockEntity.gradeOf`
  reads `ASTEROID_ROCK → OreGrade.CHONDRITE`, `METAL_RICH_ORE → OreGrade.METAL_RICH`; each grade's
  `OreGrade.body()` returns a real `OreBody` (a mass-per-mineral assemblage) via
  `OreBody.chondrite`/`OreBody.metalRich`. `ILMENITE_ORE` is its own block, not part of either
  grade, carrying pure `Mineral.ILMENITE`.
- **`Mineral.PLATINUM_GROUP` is not one of the eleven named bands** (astra-content.md §4.1 lists
  nine real minerals by name, plus ice, plus unaccounted) — a trace constituent of metal-rich ore,
  never its own detectable band. Excluded from this leaf's signature on purpose, not by oversight.
- **No real ice deposit exists anywhere in this world yet.** `ObservationTarget`'s "ice lens" is a
  *sky* spectroscopy target (a comet-like body), unrelated to underground ice. Band 10 is therefore
  a real, current content gap: it stays in the alphabet, named honestly, always reading zero, until
  a later leaf places a real ice feature to detect. Building a detector for a substance nothing can
  place would be rule 6's own trap in reverse — an instrument reading a fiction.
- **The field meter's own shape is this leaf's direct precedent**
  (`item/AstraFieldMeterItem`): reduce a real position to one scalar (`AsteroidBody
  .shellCoordinate`) exactly once, feed a Minecraft-free pure function, report through chat. Crust
  sounding reuses the same shape with a richer input (a real scanned column) and a richer output
  (an 11-value signature instead of one density number).

---

## 2. The model (rule 41 — first-pass numbers, stated as player experience)

### 2.1 The column

A sounding reads the **32 real blocks directly beneath the player's feet**
(`SOUNDING_DEPTH_BLOCKS`) — "the column under you" (astra-content.md §5, branch 3), not the whole
path to the core (astra-systems.md §8.1's *region*-scale version is a later, fixed-installation
leaf, not this one's handheld instrument). Each recognised ore block along that column contributes
its own real `OreBody` (one block's worth, `OreGrade.GRAMS_PER_BLOCK`); unrecognised blocks (plain
stone, air, anything else) contribute nothing. The column's combined `OreBody` is the real, honest
sum of what is actually there — `OreBody.plus`, already built, already conservation-checked.

### 2.2 The nine real bands

Each named mineral's band reads as **that mineral's own real mass fraction of the combined
column** (`OreBody.fractionOf`) — not an invented absorption coefficient laid on top of density.
A pure-chondrite column reads every one of chondrite's eight minerals at chondrite's own real
fractions (kamacite thin, serpentine dominant); a column crossing a metal-rich seam or an ilmenite
block shows a real, comparable spike in exactly the band that mineral owns, diluted by however much
plain chondrite surrounds it. This is why prospecting by sounding works at all: the fraction is a
real statement about what is nearby, not a flat "found it / did not" flag.

### 2.3 Ice (band 10)

Always reads zero this leaf, for the honest reason in §1: nothing in the world can produce a
nonzero reading yet. The field stays real (a genuine `iceFraction`) rather than omitted, so the
alphabet is honestly eleven-wide even though only ten of its members can currently speak.

### 2.4 Unaccounted (band 11) — the discovery hook

**Deliberately not derived from the column at all.** The nine real bands and the sum of a chondrite
or metal-rich `OreBody` already account for the *entire* mass of every real block this leaf
recognises — there is no leftover fraction to call "unaccounted" without inventing one, and
inventing a residual from ordinary background rock would make band 11 an omnipresent, meaningless
hum rather than the "something is down there" signal astra-core.md §9 promises for free.

Instead: band 11 is a real function of **how close the reading itself is to the core**
(`AsteroidBody.shellCoordinate` at the player's own position — the same scalar the field meter
already reduces a position to), independent of what the column contains:

```
unaccountedFraction(shellCoordinate) =
    0                                              if shellCoordinate >= ONSET (0.1)
    1 - shellCoordinate / ONSET                    otherwise
```

Zero for the overwhelming majority of the body (any sounding taken at ordinary working depth or
shallower reads nothing anomalous, matching "the player does not know" — astra-core.md §9); rising
to a real, unmistakable 1.0 only once a player has dug uncomfortably close to the exact centre.
`ONSET = 0.1` is chosen, not measured (rule 41) — tuned by playtest at the leaf that gives a player
a real reason to keep descending once they see it start to move.

---

## 3. What this leaf builds — all built, 2026-08-30

1. **`sim/astra/CrustSounding`** — the pure model above: `Signature` (a `Map<Mineral, Double>` for
   the nine real bands, plus `iceFraction` and `unaccountedFraction`), `signatureOf(OreBody column,
   double shellCoordinate)`, and `unaccountedFraction(double shellCoordinate)` exposed separately
   so its own monotonicity is directly testable. Minecraft-free (rule 1); mutation-tested.
2. **`astra/CrustColumn.scanBelow`** — the real, 32-block world scan, factored out on purpose so
   the debug command and the real item can never quietly read the world two different ways
   (rule 46) — not named in the original plan, added once a second real consumer existed.
3. **`item/AstraSounderItem`** — the real instrument, mirroring `AstraFieldMeterItem`'s exact
   shape: a right-click scans the real column, computes the signature, reports it to chat. Only
   bands above a small display floor are named, plus an explicit "???" line once `unaccountedFraction`
   is meaningfully above zero — a player should never have to mentally filter eight near-zero lines
   to find the one that matters.
4. **Registration and content checklist** — `ModItems`, `ModCreativeTabs`, EN/RU lang, a real
   `CraftingTree` recipe (the tier's existing optics-palette rung, matching `astra_field_meter`'s
   own tier), `NoDeadEndsTest` terminal entry, a texture via `tools/textures.py`, and two real codex
   pages that did not exist before (`codex/instruments/crust_sounding.md`, and — found live,
   `JeiCoverageTest` catching its own too-long draft — a shortened JEI note pointing at it).
5. **Real GameTest proof** — a real column built from real placed ore blocks (`ASTEROID_ROCK`,
   `METAL_RICH_ORE`, `ILMENITE_ORE`, plus a plain, unrecognised `STONE` block) checked against
   `astra.CrustColumn.scanBelow`'s own real read, asserted equal to `OreBody`'s own arithmetic for
   exactly those blocks per astra-systems.md §12's own headline claim, plus the real item
   right-clicked to prove the actual door does not error. A real mutation (dropping the ilmenite
   branch) confirmed to turn the scenario red before being reverted.

**Deliberately not built this leaf, named rather than hidden:** the real per-position glow colour
(`WavelengthColor`) this leaf's own roadmap entry also names — needs a real mineral→wavelength
mapping this document does not invent, and is its own visual call, mocked or asked about rather
than guessed (this session's own standing lesson); the region-scale fixed sounding installation
(astra-systems.md §8.1); the magnetometer's independent core-discovery path (astra-core.md §9's
"second, independent discovery path," a distinct instrument); and ice's own real world feature.

---

## 4. Rule-10 plan

| | |
|---|---|
| **Does what** | Reduces a real column of already-placed ore blocks beneath a player into an honest 11-band absorption signature — nine real minerals at their own real fractions, ice always silent (nothing to detect yet), and an eleventh band that stays silent everywhere except very close to the core |
| **Player does what** | Right-clicks the sounder wherever they are curious, the same gesture the field meter already teaches |
| **Player sees what** | A chat report naming whichever real minerals are actually nearby, in proportion to how much of each there really is — and, only once they have dug seriously deep, a line that names nothing in the catalogue at all |
| **Learns it how** | The report itself: real mineral names for real nearby ore teaches the alphabet by using it, the same way the field meter's own reading taught density without a tutorial |
| **Fails how** | A sounding over ground with nothing recognisable reports nothing — a legible "quiet" reading, not a crash, an empty page, or a scripted "nothing here" that is really "not implemented" |
| **Proven how** | A GameTest builds a real column from real ore blocks and reads it through the item's own `use()`, asserting the reported signature matches `OreBody`'s own arithmetic for exactly those blocks — never a value this leaf's own code merely asserts about itself |

---

## 5. Test plan (rule 12), written before any test

**Variants.** A column of plain chondrite only. A column crossing one metal-rich block. A column
crossing one ilmenite block. A column with nothing recognisable at all (plain stone/air) — must
read every band at zero, including unaccounted, unless taken very close to the core. A reading
taken progressively closer to the core, holding the column fixed, to prove `unaccountedFraction`
is real and monotonic rather than a threshold flag.

**Player behaviours.** Sounds their own base's foundation before digging further. Sounds a known,
already-mapped seam to confirm the reading matches what mining it already showed. Digs steadily
deeper and watches the "???" line arrive.

**World events.** A sounding taken at the exact `ONSET` boundary (neither obviously "far" nor
obviously "close") — must not silently misclassify by floating-point slop.

**Expected outcome.** The headline claim astra-systems.md §12 already states for this exact
mechanic: *a crust sounding over known minerals reports those minerals and nothing else.* A second,
this leaf's own: unaccounted stays at exactly zero for the entire body except very close to the
core, where it becomes real and unmistakable.

**Then prove each test can fail (rule 12's second half).** Make the signature ignore the mineral
column entirely (return a fixed value regardless of what blocks are present) and confirm the
known-minerals scenario goes red — astra-systems.md §12's own named mutation for this mechanic.
Make `unaccountedFraction` return a constant instead of the real ramp and confirm the monotonicity
scenario catches it.

---

## 6. Open questions

1. **Real per-position glow colour** (§3's own deferral) — needs a mineral→wavelength mapping,
   decided at its own leaf once a drawing or a concrete proposal exists to react to.
2. **Ice's real world feature** — deferred entirely; band 10 stays honestly silent until something
   places real ice.
3. **The region-scale fixed installation** (astra-systems.md §8.1) — a later, bigger leaf; this one
   is deliberately the handheld, single-column instrument only.
