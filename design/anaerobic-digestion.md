# System Design — Anaerobic Digester: Waste to Methane and Fertilizer (v0.75 Part E)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose into leaf plans before code
> (rule 10). Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Name every simplification (rule 8).

Status: **built and gated,** verified end to end via
`scenario_anaerobic_digester_runs_with_no_power_at_all`. This was the leaf plan
`design/bioregeneration.md` §5 said would exist before any code. Checked against the real source
tree, not memory, on 2026-09-17.

## 0. The load-bearing question, answered honestly (rule 14)

`design/bioregeneration.md` §5 refused to guess at this before Part A existed: *"the real question
of whether anything pre-Part-A could honestly feed one... needs a real answer before code, not an
invented one."* Checked against the real source tree, not memory: **nothing did, and nothing does
today.** `HydroponicCropBlock#useWithoutItem` drops exactly one item, `astronima:lettuce` — no
stalk, trimmings or waste item exists anywhere in it, in `HydroponicGrowth`, or anywhere else in
this codebase (grepped for every real synonym: compost, sewage, biowaste, manure, food scraps —
all zero hits outside this design doc's own prose). The algae bioreactor's own batch is just as
clean: a water bottle in, `algae_biomass` and room O2 out, nothing left over.

**This part's own honest first job, then, is not just building a digester — it is giving Part A2's
own harvest a real byproduct to feed it.** Real leafy-green harvest leaves behind real inedible
plant matter (outer leaves, roots, stem) — a real, well-documented agricultural fact, though this
design does not have a precise real mass fraction to cite and does not invent one (§5 names this).
`HydroponicCropBlock#useWithoutItem` gains a second drop, `astronima:crop_waste`, alongside the
existing `lettuce` — the same real right-click, the same real plant, a second real fact about it
that was simply never modelled.

## 1. The real science

**Anaerobic digestion**: bacteria break down organic matter in the absence of oxygen into biogas
(real, roughly 50-70% methane by volume, the rest mostly CO2) and digestate (a real, genuine
fertilizer — nitrogen/phosphorus/potassium-bearing solid/liquid residue).

**Real anaerobic conditions are the vessel's own property, not the room's.** A real industrial
digester is a sealed tank — the anaerobic environment exists *inside* it by construction,
independent of whatever air the room around it holds. This design follows that real fact rather
than inventing a "the room must be low-oxygen" requirement no other machine in this mod has ever
needed: the digester's own sealed body is where the real chemistry happens, the same way a gas
tank's own full collision shape (not the room's) is what keeps it airtight (`AirBlockKinds`'s own
real distinction, reused here at the design level).

**No external energy input required, named as a real, deliberate choice.** Real anaerobic
digestion is bacterial metabolism running on the chemical potential already in the waste — unlike
photosynthesis (needs light) or electrolysis (needs electricity), both of which the mod's own
`canRunWithoutPower() = false` machines already name as needing a real continuous external energy
source with no manual-labour equivalent (`AlgaeBioreactorBlockEntity`'s own doc). Digestion has no
such requirement in reality — mesophilic digestion runs at ambient temperature — so
`canRunWithoutPower() = true` here is the honest reading of real biology, not a balance shortcut.

**Methane's real consumer already exists and needs nothing new**: `Gas.METHANE` and
`CombustionGeneratorBlockEntity` already burn it straight from room atmosphere (confirmed against
the real source, not memory). **Fertilizer's real consumer does not exist yet** — Part A's own
hydroponic crop has no soil-quality or nutrient-boost input at all (`HydroponicGrowth.favorable`
checks only sunlight, room CO2 and room water vapour). Building that consumer now would be a third
pass over Part A2's own crop mechanic for a decision this part was not scoped to make; fertilizer
gets a real, honestly-named `NoDeadEndsTest.USE_PENDING` entry against `v0.75` itself instead — the
same phase that built Part A, since closing this real gap the hydroponic system now has is that
phase's own future debt, not an invented consumer here to avoid looking incomplete (rule 14).

## 2. The single mechanism: real waste in, real biogas and real fertilizer out

One verb, matching `BoschReactorBlockEntity`'s own real precedent (an item feed, a room gas
released, a second item produced — the closest existing "one batch, two real outputs" shape in
this codebase; `HfDigesterBlockEntity` is explicitly *not* a process precedent, per
`design/bioregeneration.md` — unrelated fluorite chemistry that merely shares the word
"digester"): one `crop_waste` item consumed per batch releases real biogas (60% methane, 40% CO2,
a real representative point in the real 50-70% published range, not a per-batch-measured number)
into the room's own atmosphere and produces one `fertilizer` item.

**Real batch scale**, named the same way `Photosynthesis.CO2_PER_BOTTLE_MOL` already is: a fixed
molar yield per real waste item, not a literal gram-for-gram mass balance this project has no real
per-item mass figure to back honestly.

## 3. Leaf breakdown (rule 10)

### 3a · `sim/chem/AnaerobicDigestion.java` (pure sim)

| | |
|---|---|
| **Does what** | `run()` returns a fixed `Batch(methaneMol, co2Mol)` at the real 60/40 split |
| **Real science** | Real biogas composition (§1) |
| **Proven how** | Unit test: the two fractions sum to 1.0; methane is the real majority share; the exact molar amounts match the named constants |

### 3b · `AnaerobicDigesterBlockEntity` (`extends ProcessingBlockEntity`)

| | |
|---|---|
| **Does what** | `SLOT_INPUT` = `crop_waste`, `SLOT_OUTPUT` = `fertilizer`; `canRunWithoutPower() = true` (§1); on a finished batch, consumes one `crop_waste`, produces one `fertilizer`, and releases the batch's real methane and CO2 into the room |
| **Fails how** | The shared `NO_FEED`-shape stall every simple single-slot machine already has — no new `WorkState` value, since (unlike the algae bioreactor) this machine reads no room gas as an input, only writes to it, so there is no room-condition stall to name |
| **Proven how** | Gametest: a fed, unpowered digester still completes a batch (proving §1's real no-power claim), produces real fertilizer, and puts the real 60/40 methane/CO2 split into the room; an empty digester makes no progress and consumes nothing |

### 3c · `astronima:crop_waste` (item) and `HydroponicCropBlock#useWithoutItem`

| | |
|---|---|
| **Does what** | Harvesting a mature crop now drops both `lettuce` and `crop_waste` — the same real plant, a second real fact about it |
| **Real science** | §0 |
| **Proven how** | Gametest (extends the existing A2 harvest scenario's own claim): harvesting at maturity drops both items, not just lettuce |

### 3d · `astronima:fertilizer` (item)

| | |
|---|---|
| **Does what** | The digester's own real digestate product |
| **Fails how** | No real consumer yet (§1) — `NoDeadEndsTest.USE_PENDING` against `v0.75`, honestly, not invented to avoid looking incomplete |
| **Proven how** | Covered by 3b's own gametest — this item is the digester's real product, not a separate decision |

## 4. Real seed source and dead end

`crop_waste` is a `CraftingTree.WorldSource` — "trimmed by hand from a mature lettuce plant at
harvest, the same real right-click that yields the lettuce itself" — not a `Transformation`, for
the identical reason `lettuce` itself already had to become a `WorldSource` rather than one
(design/hydroponics.md's own fix, caught by `jei_machine_transformations_are_visible`): harvesting
is a real, drawn-out in-world interaction with no single JEI page that could honestly show it.
`fertilizer` is `USE_PENDING` (§1, §3d). The digester block itself is a real `Shaped` recipe, the
same crafting-tree shape every other machine already gets.

## 5. Test plan (rule 12)

1. **`AnaerobicDigestion.run()`**: methane and CO2 fractions sum to 1.0; methane is the real
   majority share (>50%); the exact molar amounts match the named 60/40 split.
2. **The row that matters most**: a fed digester with **no power at all** still completes a real
   batch — the one claim `canRunWithoutPower() = true` (§1) actually makes, and the one existing
   `AlgaeBioreactorBlockEntity` deliberately does not.
3. **End to end (gametest)**: a fed, unpowered digester consumes one `crop_waste`, produces one
   `fertilizer`, and puts real methane and CO2 into the room at the real 60/40 ratio; an empty
   digester makes no progress; harvesting a mature hydroponic crop drops both `lettuce` and the new
   `crop_waste`.

**Mutations, performed and reverted:** the 60/40 split changed to 40/60 —
`methaneIsTheRealMajorityShare` failed exactly as expected. `canRunWithoutPower()` flipped to
`false` — `scenario_anaerobic_digester_runs_with_no_power_at_all` failed exactly as expected ("An
unpowered, fed digester made 0.0 mol methane and 0.0 mol CO2"), confirming the row that matters
most is actually load-bearing, not just asserted. Both reverted after confirming the failure.

## 6. Deliberate simplifications, named (rule 8)

- **No real per-item mass figure for crop waste** — the same abstraction level `Photosynthesis`'s
  own bottle-scale CO2 figure already picks, a fixed named batch yield rather than an invented
  gram count (§2).
- **The digester's own vessel is anaerobic by construction; the room around it is not checked at
  all** — the real, honest reading of what makes a real digester anaerobic (§1), not a new
  room-condition mechanic invented for symmetry with the algae bioreactor.
- **`fertilizer` has no real consumer yet** — an honest, named `USE_PENDING` debt against `v0.75`
  itself (§1, §3d), not an invented hydroponic nutrient-boost mechanic this part was not scoped to
  design.
- **The algae bioreactor's own real spent growth-medium byproduct is not modelled** — real
  photobioreactors do eventually need medium replacement, but retrofitting a second output slot
  onto an already-shipped, gated machine is a bigger, riskier change than this part's own scope;
  `crop_waste` from Part A2's harvest is a sufficient, honest answer to §0's load-bearing question
  on its own.
