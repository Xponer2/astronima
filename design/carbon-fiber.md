# System Design — Carbon Closing: Graphite & Carbon Fiber (v0.75 Part D)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose into leaf plans before code
> (rule 10). Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Name every simplification (rule 8).

Status: **built and gated.** This was the leaf plan [design/bioregeneration.md](bioregeneration.md)
§4 (Part D) said would exist before any code; the graphitizer and its pitch-fiber carbon-fiber
chain are now registered, tested (`GraphitizerBlockEntity`, `graphitizerBurnsInsteadOfGraphitizingInAnUnpurgedRoom`),
and verified end to end. Checked against the real source tree, not memory, on 2026-09-16.

## 0. A correction this phase owes, found while scoping it

`astronima:carbon_powder`'s own shipped flavor text — `CraftingTree.java`'s JEI usage entry and
its `ru_ru.json` translation — currently says: *"real steelmaking feedstock... keep it for
whichever tier finally alloys it into iron."* That is a **different real fate** (alloying carbon
into iron to make steel) than the one `PLAN.md`'s own v0.75 line actually commits to: *"exhaled
CO2 → carbon (**graphite → carbon fiber**)."* No steel item exists anywhere in this codebase today
(`grep -i steel` turns up only this one flavor-text line and an unrelated "ferrocerium on steel"
description on `striker`) — so this was always a placeholder guess about a future that PLAN.md
has since decided differently, the same way a design document's own stale assumption gets
corrected once a later phase actually settles the question (`DesignIndexTest`'s whole reason for
existing). **This phase must rewrite that flavor text** (`CraftingTree.java`, `ru_ru.json`, and
the two codex pages that echo it — `sulfur_chain.md`/`.ru.md`, `regenerative_loop.md`/`.ru.md`) to
describe what actually consumes `carbon_powder` once this phase ships, the same bookkeeping this
session already did once for `hfDigester`'s own stale JEI text.

## 1. The real chemistry, and the honesty gap named in bioregeneration.md §4

Two genuinely different real processes, sharing one real fact (both end as fairly pure carbon,
reordered by heat) and nothing else:

- **Graphitization of amorphous carbon** (the Acheson process): anneal soot/coke at real
  industrial temperature, ~2500–3000 °C, and it reorders into crystalline graphite. No reagent,
  no reaction — a real anneal. `astronima:carbon_powder` (Bosch reactor soot, already
  `Chemistry.substance("carbon_powder", "C")`) is the honest feedstock.
- **Pitch-based carbon fiber**: real industry (confirmed via literature search, not memory) spins
  a pitch precursor into green fiber, then **stabilizes** it — oxidative cross-linking in air,
  ~250–350 °C, converting it from thermoplastic to thermoset — then **carbonizes/graphitizes** it
  in an inert atmosphere, first to ~700 °C (where it gains handling flexibility) and on to
  1500–3000 °C for full carbon/graphite fiber. Skip stabilization and the fiber just melts/fuses
  under later heat instead of carbonizing — stabilization is not decoration, it is the step that
  makes the rest of the process possible.
  (Sources: [ScienceDirect – Pitch-Based Carbon Fiber](https://www.sciencedirect.com/topics/engineering/pitch-based-carbon-fiber),
  [Science Advances via PMC](https://pmc.ncbi.nlm.nih.gov/articles/PMC8932655/).)

**bioregeneration.md §4's own gap:** graphite is not carbon fiber respun, and a design that
quietly treated `graphite_powder` as directly re-formable into fiber would be exactly the
lazy shortcut rule 8 refuses. This design keeps them as two real, separate chains that happen to
share one machine's heat, not one shortcut.

**Is `sludge` an honest pitch analogue?** `sludge`'s own doc comment says *"carbon and sulfur
compounds"* — `Chemistry.java` already carries it as `note("sludge", NOTE_MIXTURE)`, the same
"real substance, no fixed formula" honesty `Formula.tryParse` already gives kerogen
(`design/petrochemicals.md` §2). Real petroleum and coal-tar pitch are themselves exactly that: a
complex, no-fixed-formula mixture of heavy aromatic hydrocarbons, coal-tar pitch specifically
carrying real sulfur/nitrogen heteroatoms — compositionally the same *family* of substance as a
sulfur-bearing kerogen residue, even though the real geological/industrial origins differ. **Named
simplification:** real mesophase-pitch spinnability depends on aromatic content kerogen is not
guaranteed to have; this design treats `sludge` as behaving like a spinnable pitch precursor
without asserting kerogen reliably forms a real liquid-crystalline mesophase the way refined
coal-tar pitch does. Close enough to ship honestly-labeled; not close enough to call exact.

## 2. The single machine, no dial, two feeds, two atmospheres

Rule 8's single verb: **temperature** — but **not a player-operated dial.** Checked against the
actual precedent, not assumed: this codebase already tried a player-turned temperature/spin dial
on three machines (the solar retort's focus, the carbonyl refiner's temperature, the fluidized
bed's drum speed) and **removed the player-facing control from all three**, on direct player
feedback recorded in `design/fluidized-bed.md`'s own Update note — *"убери крутилки у машин...
крутилки тупо бесполезны"* ("get rid of the dials on machines... dials are just useless"). The
carbonyl refiner's `setpointK()` now heats itself straight to the one temperature the loaded
process needs; a design that gave the Graphitizer a hand-turned dial would be reintroducing the
exact mechanic this project already tried once, disliked, and removed twice more since. **The
Graphitizer follows `CarbonylRefinerBlockEntity.setpointK()`'s own pattern exactly:** it reads its
own feed and heats itself to whichever real temperature that feed needs. One new block, housed
like the carbonyl refiner (a simple cube, no new geometry — rule 15 stays trivially satisfied).

```
carbon_powder     --[Graphitizer, self-heats to 2500 °C]-->      graphite_powder   (room O2 low)
sludge            --[crafting table, shaping only]-->            pitch_fiber
pitch_fiber       --[Graphitizer, self-heats to 300 °C]-->       stabilized_fiber  (room O2 present)
stabilized_fiber  --[Graphitizer, self-heats to 2500 °C]-->      carbon_fiber      (room O2 low)
graphite_powder + carbon_fiber --[crafting table]-->             carbon_composite_plate
```

**The real, player-facing lever is the room, not a dial** — the same shape the troilite roaster
(needs real O2 to roast) and the freeze dryer (needs real vacuum + LN2) already established: no
dial, a room precondition instead. Which temperature the vessel runs is decided entirely by what
is loaded, the same as the carbonyl refiner; what the *player* actually decides is which item to
feed it and whether the room around it has the atmosphere that feed needs:

| Feed | Self-heats to | Room needs |
|---|---|---|
| `pitch_fiber` | ~300 °C (stabilization) | **Oxygen present** — real cross-linking needs it |
| `carbon_powder` / `stabilized_fiber` | ~2500 °C (carbonization/graphitization) | **Oxygen purged out** — hot carbon burns in it otherwise |

**One shared threshold for both real high-temperature processes, named:** graphitization
(2500–3000 °C) and pitch-fiber carbonization/graphitization (1500–3000 °C, per §1) overlap; this
design uses one real number, 2500 °C, as the Graphitizer's one high setpoint for both feeds, rather
than two thresholds a few hundred degrees apart that no player decision would ever hinge on — the
same ordering-principle cut the cracking tower's own uncounted coke residue already makes
(`design/petrochemicals.md` §2).

**The high-setpoint hazard is a real reaction, not an arbitrary fail-gate.** Oxygen present at
2500 °C does not just "block" the batch — real hot carbon in air genuinely burns: C + O2 → CO2.
So a Graphitizer run hot in an unpurged room does not stall, it **runs the combustion branch
instead of the carbonization branch**, consuming the charge as smoke and drawing down the room's
own oxygen exactly the way `TroiliteRoasterBlockEntity` already spends real room O2 for its own
real reaction — the same mechanism, a different real reaction on the other end of it. This mirrors
`WorkState.BLOWING_OUT`'s own shape (`design/fluidized-bed.md` §7): the batch is
still *advancing*, but advancing badly, and reads as a warning rather than a healthy run. There is
no separate "you fed the wrong item to the wrong band" mistake to guard against any more, because
there is no dial for a player to point at the wrong band with — the vessel always heats to what
its own feed needs, exactly as `CarbonylRefinerBlockEntity` already never sits anywhere but the
one temperature its own loaded process wants.

**Spinning is not a third machine.** Real melt-spinning is pure shaping — no reaction, no reagent
— the same standing `design/petrochemicals.md` §2 already gives mylar/kapton/acoustic-foam/
sleeping-bag: "ordinary content, not a new mechanic." `sludge → pitch_fiber` is an ordinary
crafting-table `Shapeless`, not a fourth dial. **Real industrial pitch lines run spinning,
oxidation, and carbonization as three separate pieces of equipment in series; this design
collapses the two thermal stages into the Graphitizer's two bands and keeps only the
non-thermal shaping step outside it — named here so the collapse is a decision, not an oversight.**

**Why oxygen, not "vacuum."** This codebase already has a real, established, different meaning
for "vacuum": `atmosphere.outsideIsVacuum()` / `reading.openToSpace()`, the freeze dryer's own
real exterior hard vacuum (`design/cryogenics.md`). Reusing that word here for "a sealed room with
low O2" would give it a second meaning, which rule 16 exists to refuse. The Graphitizer's high
band checks the room's own oxygen level, not whether it is open to space — a player purges a
sealed room with CO2 or N2 (both already produced elsewhere in this mod's own chemistry) to starve
it of oxygen, the same "build the room the machine needs" pattern the cleanroom (`design/halogens.md`
Part C3) and the troilite roaster already established. **Named and deliberately not modeled:**
CO2 is not truly inert to carbon above ~700 °C (the real Boudouard reaction, C + CO2 ⇌ 2CO) —
real N2 purging would be lossless where CO2 purging is not. This mod does not track that
distinction as a second yield variable; both gases satisfy the same "oxygen is low" gate. A real
detail worth a codex/tooltip line, not a second simulated number — the same "difference no
player could act on differently" cut used throughout this design.

## 3. What each new/changed item does

| Item | `Chemistry` entry | Real standing |
|---|---|---|
| `graphite_powder` (new) | `substance("graphite_powder", "C")` | Crystalline graphite — same formula as `carbon_powder`'s amorphous soot, a real different allotrope, not a duplicate fact (rule 16 governs *identifiers*, not real allotropes sharing a formula) |
| `pitch_fiber` (new) | `note("pitch_fiber", NOTE_MIXTURE)` | Green, unstabilized — carries `sludge`'s own undefined-composition honesty forward; thermoplastic, will fuse if carbonized directly |
| `stabilized_fiber` (new) | `note("stabilized_fiber", NOTE_MIXTURE)` | Oxidatively cross-linked, infusible; still no fixed formula (the cross-linking is real but partial and mixture-dependent) |
| `carbon_fiber` (new) | `substance("carbon_fiber", "C")` | Carbonized/graphitized — genuinely near-pure carbon, a real formula same as graphite |
| `carbon_composite_plate` (new) | no entry (manufactured good) | Real aerospace practice: carbon-fiber reinforcement in a carbon/graphite matrix. **Named simplification:** real C-C composite densification is repeated pitch-impregnation-and-pyrolysis cycles, not one mix-and-press step — collapsed here the same granularity `petrochemicals.md` gives mylar/kapton off one `polyethylene` stock |

## 4. Closing the dead ends (no orphans, no invented uses)

`NoDeadEndsTest` requires every produced item either consumed or honestly `USE_PENDING` against
an real, existing `PLAN.md` heading (`plan.contains("## " + heading)`, checked directly — not
assumed). `PLAN.md`'s own **v0.8 — The Hostile Rock II** already names a real consumer: *"Structural
blowouts: pressurized rooms audit their wall thickness vs internal pressure... Titanium struts
(v0.55) reinforce."* Carbon-fiber composite overwrap reinforcing a pressure vessel is completely
real, standard aerospace practice (COPV — composite-overwrapped pressure vessels) — at least as
apt a reinforcement as a titanium strut, and a real second path to the same fix, the same "which
one a player has on hand" choice `mylar`/`insulation_weave` already are for `THERMAL_LAYER`
(`petrochemicals.md` §3).

| Item | Consumed by | Dead-end status |
|---|---|---|
| `carbon_powder` | Graphitizer, high band | was `TERMINAL`; now consumed |
| `graphite_powder` | crafting table, → `carbon_composite_plate` | not a dead end |
| `sludge` | Graphitizer *or* cracking tower (both accepted, same `hasFeed()`-accepts-either-id shape the cracking tower already uses for `tholin_clump`/`sludge`) | not a dead end — unchanged, just a second real consumer |
| `pitch_fiber` | Graphitizer, low band | not a dead end |
| `stabilized_fiber` | Graphitizer, high band | not a dead end |
| `carbon_fiber` | crafting table, → `carbon_composite_plate` | not a dead end |
| `carbon_composite_plate` | `USE_PENDING("v0.8 — The Hostile Rock II")` | honest debt, not invented — real heading, real named consumer, not yet built |

## 5. Leaf breakdown (rule 10)

### D1 · The Graphitizer block + entity (`GraphitizerBlockEntity extends ProcessingBlockEntity`)

| | |
|---|---|
| **Does what** | Self-heats to whichever real temperature its own feed needs (`CarbonylRefinerBlockEntity.setpointK()`'s exact pattern — no player dial); stabilizes `pitch_fiber` at ~300 °C when the room has real oxygen; carbonizes `carbon_powder`/`stabilized_fiber` at ~2500 °C when the room's oxygen is purged; at 2500 °C with oxygen present, runs the real combustion branch instead (C + O2 → CO2) and burns the charge away |
| **Real science** | Acheson graphitization (~2500-3000 °C, no reagent); pitch-fiber oxidative stabilization (~250-350 °C, needs O2) and carbonization/graphitization (1500-3000 °C, needs O2 purged) — §1; hot-carbon combustion (C + O2 → CO2) is the same real reaction `TroiliteRoasterBlockEntity` already spends real room O2 on, applied to carbon instead of iron sulfide |
| **Player does what** | Feeds it the item for the job, and builds the room the job needs — oxygen-bearing for stabilizing, purged (CO2 or N2) for carbonizing — the same "the room is the control surface" pattern the troilite roaster and freeze dryer already established |
| **Player sees what** | Per rule 9: which real reaction is currently running (stabilize / carbonize / *burning*), and what the room is short of |
| **Fails how** | `pitch_fiber` with no O2: held, no loss, real remedy is "let air into this room." `carbon_powder`/`stabilized_fiber` with O2 present: **not held** — it runs, but burns the charge to CO2 instead of making product, a real and growing loss the longer it is left, the same shape `WorkState.BLOWING_OUT` already reads as a warning rather than a healthy run |
| **Proven how** | Gametest: a matched stabilize-then-carbonize sequence yields `carbon_fiber`; `carbon_powder` carbonized in a purged room yields `graphite_powder`; either high-setpoint feed run in an unpurged room loses charge to CO2 instead of yielding product, and the room's own O2 measurably falls |

### D2 · Two new `WorkState` values (rule 9)

Reusing an existing state only where its remedy text would still be true (checked, not assumed) —
`NO_OXYGEN`'s and `BLOWING_OUT`'s remedy strings are each hard-coded to a different machine's own
fix (the troilite roaster's "roasting a sulfide," the fluidized bed's "spin faster"), so reusing
either here would misdirect a player the same way `WorkState`'s own class doc already refuses for
`NO_ETHYLENE` vs `NO_REAGENT`. Two new values, one held and one working — the second following
`BLOWING_OUT`'s own shape (`isWorking()` false, but the batch still advances) rather than its text:

- **`NEEDS_OXIDIZER`** — "Needs oxygen in the room" / "Stabilizing pitch fiber needs real oxygen — this band will not run without it." Held: no loss.
- **`COMBUSTING`** — "Burning, not carbonizing" / "Purge the oxygen out of this room before the charge is gone." Not held: the batch keeps advancing while it burns, the same real-loss-while-still-running shape `BLOWING_OUT` established, so the panel never shows a losing run as a healthy green one.

Nothing else is needed. There is no "fed the wrong item to the wrong band" mistake to guard
against, because there is no dial for a player to point at the wrong band with — the vessel always
heats to what its own feed needs (§2).

### D3 · `sludge → pitch_fiber` (crafting table, `Shapeless`)

| | |
|---|---|
| **Does what** | Ordinary shaped/shapeless recipe, no machine — melt-spinning is real shaping, not reaction |
| **Player does what** | Crafts it like any other recipe |
| **Fails how** | N/A — no failure mode, matching the standing petrochemicals.md §2 already gives ordinary crafting-table steps |
| **Proven how** | `RecipeProviderCoverageTest`, same as any other shaped/shapeless recipe |

### D4 · `graphite_powder + carbon_fiber → carbon_composite_plate` (crafting table)

| | |
|---|---|
| **Does what** | Ordinary shaped recipe — the named simplification in §3 collapses real multi-cycle densification into one step |
| **Fails how** | N/A |
| **Proven how** | `RecipeProviderCoverageTest` |

## 6. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | feed = carbon_powder / pitch_fiber / stabilized_fiber / none; room O2 present / purged; product slot full/free |
| **Player behaviours** | stabilize then carbonize in sequence (the intended path); carbonize `stabilized_fiber` or `carbon_powder` in a normal breathable room (the mistake — burns instead); stabilize `pitch_fiber` in a purged room (the opposite mistake — holds, no loss); graphitize `carbon_powder` alongside, unaffected by the fiber-only stabilization step |
| **World events** | room oxygen rising mid-carbonize (a breach, or a life-support fault re-adding O2) turns a clean run into an ongoing loss; power cut mid-batch |
| **Expected** | matched sequence yields `carbon_fiber`; `carbon_powder` carbonized in a purged room yields `graphite_powder`; either high-setpoint feed in an unpurged room reports `COMBUSTING` and loses charge + room O2 continuously rather than holding; `pitch_fiber` with no O2 holds as `NEEDS_OXIDIZER`, feed intact; the `carbon_powder` path needs no oxygen precondition of its own beyond the shared high-setpoint one |

**The row that matters most:** *oxygen present at the high setpoint is a real, ongoing loss, not a
friendly held stall* — without it, the whole "hot carbon burns in air" hazard in §2 is unproven,
and a player would never learn why the room has to be purged first. **The second:** *stabilizing
still needs its own oxygen precondition, separate from carbonizing's* — proves the two bands
genuinely want opposite room atmospheres rather than one gate covering both.

**Mutations planned:**

| Mutation | Should go red |
|---|---|
| Let the high setpoint carbonize successfully regardless of room O2 | the row asserting oxygen present at the high setpoint reports `COMBUSTING` and loses charge |
| Make `COMBUSTING` a held (non-working) state, like `NEEDS_OXIDIZER` | the row asserting the panel does not show a burning run as a healthy hold |
| Drop the room-oxygen check on `pitch_fiber`'s stabilization band | the row asserting no-oxygen at the low setpoint holds as `NEEDS_OXIDIZER` |
| Route `carbon_powder`'s setpoint through the fiber-only stabilization gate | the row asserting the carbon_powder path needs no oxygen-*present* precondition |

## 7. Deliberate simplifications, named (rule 8, gathered from above)

- **One shared 2500 °C high-band threshold** for two real processes with overlapping but not
  identical real ranges (§2).
- **Spinning collapsed to a crafting-table step**; real industrial lines run it as separate
  equipment from the thermal stages (§2).
- **CO2 and N2 purging treated identically**, ignoring the real Boudouard reaction that makes CO2
  imperfectly inert to hot carbon (§2).
- **`carbon_composite_plate` is one crafting step**, not real multi-cycle densification (§3).
- **`sludge` as pitch analogue is not asserted to reliably form a real mesophase** the way refined
  coal-tar pitch does (§1).
- **`carbon_powder` and `stabilized_fiber` are given the same combustion sensitivity** at the high
  setpoint; real bulk-powder graphitization is less surface-exposed to stray oxygen than a fine
  fiber tow would be, a difference this design does not separately model (§2).
