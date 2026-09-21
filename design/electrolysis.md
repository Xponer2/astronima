# Plan — Molten regolith electrolysis: ores.md Tier 3

> Re-read [PLAN.md](../PLAN.md) rules 1–67 before working from this, plus
> [ores.md](ores.md) (§3 Tier 3 is the paragraph this expands — read it first, this
> document does not repeat its framing), [power.md](power.md) (§2's honest watts —
> what this machine actually costs to run), and [oxygen.md](oxygen.md) (§1's table,
> which named this the only pre-power route ruled out — it no longer is).

Status: **built and gametested** (`ElectrolysisCellBlockEntity`,
`scenario_electrolysis_cell_targets_the_installed_electrode`). **Revised three times before the
build settled:**

1. First specified with a manual voltage dial (species unlocked by turning it up) — rewritten to
   remove player-set controls entirely, per the same instruction that already took the dial off
   the retort, the carbonyl refiner and the fluidized bed: *"убери крутилки у машин сделай просто
   автоматически... крутилки тупо бесполезны"* (see `design/calibration.md`'s update note).
2. That rewrite's replacement — *voltage read off the power network, more watts unlocks harder
   species* — turned out to break a standing rule the moment it was checked against
   `design/power.md`: **"powered crushers should be faster, not better — the physics must not
   change with the energy source"** (`power.md` §4, quoting `machines.md` §7 — the same contract
   every other powered machine in the game already keeps: crank rate, drum speed, throughput, never
   *what* the machine can do). Gating which metals are reachable behind watts available is exactly
   the violation that sentence exists to forbid, whatever the flavour text around it says. Caught
   before any code existed, so nothing needed undoing — only the design.
3. **The fourth rung, `TITANIUM`, was cut on the way into the build — this document used to plan
   for it and no longer does.** Everywhere below that used to read "four species" now reads
   "three": `ElectrolysisSpecies` is `IRON`, `SILICON`, `ALUMINUM`. Two reasons, both found while
   actually wiring the electrode ladder rather than while planning it: first, the same "teaches a
   player nothing new" argument §7 already made for dropping magnesium applies just as hard to a
   fourth rung sitting right next to aluminium's own real Ellingham-series difficulty. Second, and
   the one that decided it — routing `titanium_electrode` through `titania` here would have closed
   out `titania`'s existing `USE_PENDING → v0.62` debt (`NoDeadEndsTest`) through a side door in a
   *different* design document, years before the phase that debt actually names. `titania` stays
   exactly where `oxygen.md`'s ilmenite-reduction pass already left it, waiting for its own
   phase — not quietly spent here because a fourth electrode was convenient to reach for.

§2, §3, §5 and §6 below describe the corrected design: **what the cell can reach is set by which
electrode is installed — a crafted, swappable component, the same shape a suit repair part or a
crusher's jaw gap already is — and power buys only how fast it runs**, exactly like every sibling
machine.

Asked for: *"продолжай улучшать геймплей... хочу что-бы мод был огромным предметы руды,
ресурсы инструменты"*. `ores.md` §7's own "Definition of done" item 6 — *"Electrolysis
producing oxygen as a byproduct"* — is the one item on that list nothing in the
codebase answers. Tiers 1 (`Comminution`/`MagneticSeparation`) and 2 (`sim/metal
/Carbonyl`) are built and gametested; this is the third leg, and it is what closes
the "three-era oxygen progression" `oxygen.md` §1 named and explicitly deferred:
*"Molten oxide electrolysis of silicate | yes, and the plan schedules it | no —
power (v0.33 tier 3)."* Power (`power.md`, P1–P10) is now built. Nothing is blocking
this anymore.

---

## 1. The real chemistry, and the one number that has to be honest

Molten oxide electrolysis (MOE) is not speculative — it is a real, NASA-studied ISRU
process (Sirona Technologies / MSFC molten regolith electrolysis work), and the
reaction this design is built around is the easiest and best-characterised of the
oxides an asteroid regolith actually carries:

```
FeO (l)  →  Fe (l)  +  ½ O₂ (g)          ΔG°(1600 K) ≈ +170 kJ/mol O
```

Iron(II) oxide is the reference case in essentially every published MOE study
because it has by far the lowest decomposition voltage of the oxides present in a
silicate melt — which is exactly why **iron comes first, at low cell voltage, and
everything else needs progressively more.** The theoretical minimum energy to split
one mole of O₂ this way is `2 × 170 kJ ≈ 340 kJ` (two O atoms per O₂ molecule); real
cells run at 60–70% Faradaic efficiency once resistive and thermal losses are
counted, which is where the honest number for this design comes from:

```
Theoretical minimum, FeO route:  ~10.6 MJ / kg O₂   (340 kJ/mol ÷ 32 g/mol)
Real-cell efficiency (this design uses 65%):  ~16.3 MJ / kg O₂
```

**This is the number the whole balance turns on**, the same way `oxygen.md` §7 turned
on "a crystal must be worth several candles, not a few percent more." Named here so
the eventual test (`electrolysisCostsWhatTheChemistrySays`) has something real to
check against rather than a constant nobody can trace back to a source.

**Other oxides need more, in the order the real decomposition voltages say:**
SiO₂ roughly double FeO's voltage; Al₂O₃ more again; TiO₂ (already in the game as
`titania`, `USE_PENDING` since the ilmenite-reduction pass — see §4) is among the
hardest common oxides to reduce electrochemically. Modelling every species' own
exact voltage would be the kind of precision `ores.md` §8 already warns against
("grain-size distribution is a single number... carrying a distribution would
triple the model and buy nothing perceivable"); this design follows the same
discipline — see §3. (MgO is real and roughly as hard as Al₂O₃ in the actual
Ellingham series, but a fourth rung buys nothing this design doesn't already say
with three — see §7.)

## 2. What the player does

1. Feed crushed regolith (`asteroid_rock`, or the `OreBody` it already carries — see
   §4) into the cell.
2. Install an electrode — a crafted item, dropped into the cell's own electrode
   slot, the way a filter cartridge sits in the scrubber. **No electrode at all is
   a valid state** and targets iron, the cheapest and first oxide, for free: a
   fresh cell works the moment it is fed, with no crafting prerequisite gatekeeping
   its most basic job. A `silicon_electrode` or an `aluminum_electrode` — each
   progressively rarer to craft (§5) — retunes the cell to that harder oxide
   instead. **Swappable, not consumed**: pull the old
   electrode back out to run iron again, or keep spares of each tier and choose
   per batch, the same way a player already chooses which tool to hold.
3. Wire it into the power network (`power.md` P1–P10) and turn it on. Power buys
   **only how fast the cell runs** — crank rate, in exactly the shape every
   sibling machine already uses — never which oxide it can reach. That line is
   not a preference; it is `machines.md` §7's own contract (*"powered crushers
   should be faster, not better — the physics must not change with the energy
   source"*), and the first draft of this design broke it before anything was
   built (see the status note above).
4. Watch two things climb together: the metal accumulating at the cathode, and
   **oxygen going straight into the room the cell is sealed to** — the same
   `room.addGasAt(Gas.OXYGEN, ...)` shape `SolarRetortBlockEntity.finishChlorate`
   already established, so this is a second source using an already-proven
   mechanism, not a new one.
5. Feel the real decision land where it actually is — **on the workbench, in what
   electrode gets crafted, not on a handle in the machine's own window.** A player
   reaching for aluminium has to have already built the economy that makes an
   `aluminum_electrode` reachable (§5); the cell itself never asks them to decide
   anything at runtime.
6. Realise the byproduct is the point: **this is the machine that makes the rock
   itself breathable air**, the "stop surviving, start living there" moment
   `ores.md` §3 names for it.

## 3. The simulation model (MC-free, `sim/ore/`, per the architecture rule)

`MoltenElectrolysis` — the one class `ores.md` §5 lists and the codebase does not
have.

- **Input:** an `OreBody` (already exists — see §4) and an `ElectrolysisSpecies`
  target — read from whatever electrode is installed, exactly the way
  `SolarRetortBlockEntity#process()` already reads the retort's own target
  straight off what is loaded in its feed slot, not off a setting anybody turns.
  Watts are not an input to this class at all: rate is the block entity's job
  (`ProcessingBlockEntity`'s inherited `work`/`crank`/`drawPower` machinery every
  sibling machine already uses unmodified — see §4), and this model answers a
  different question entirely — *what* comes out of a given ore body at a given
  target, never *how fast*.
- **`ElectrolysisSpecies`** — three rungs, ordered by real relative decomposition
  voltage from §1: `IRON`, `SILICON`, `ALUMINUM`, each carrying its own
  `relativeVoltage` (against `FeO`'s baseline) and molar mass. The voltage itself
  is never computed or compared at runtime — it exists only to justify the
  *ordering* and the crafting cost curve in §5 (an aluminum electrode costs more
  than a silicon one because alumina is genuinely harder to reduce, not because a
  bigger number felt right).
- **One target, not a mixture.** A real cell at a fixed voltage would reduce every
  oxide below that threshold at once — chemically honest, but it would mean up to
  four simultaneous outputs from one block, which is the multi-slot machine this
  design deliberately does not want to be (§7 names this cut). Instead, an
  installed electrode *retunes* the cell the way loading chlorate instead of rock
  retunes the retort: only the target species' own share of the `OreBody`'s
  composition converts; the rest passes through as unreacted gangue, same as
  ungrown ore already does elsewhere in this tier.
- **What comes out, per unit of work:** the target oxide's share of the fed
  `OreBody`, converted at a fixed real-cell efficiency (§1's 65 %) into moles of
  the target metal and the matching moles of O₂ — `ENERGY_PER_MOL_O2` is carried
  for documentation and for a future honest-joules check against `power.md`, not
  consumed by this model, since work already stands in for time/energy the same
  way it does for every sibling machine.
- **Mass balance**, the same invariant `ores.md` §5 already requires of
  `Comminution`/`MagneticSeparation`: total input mass equals total output mass
  (target metal + oxygen + whatever of the body is not the target oxide, which
  stays behind as slag) across randomised inputs and every target species.

## 4. What already exists, and is not rebuilt

- **`OreBody`** (`sim/ore/OreBody.java`) already models a mineral assemblage — this
  reuses it directly rather than inventing a second "what is in this rock" model.
  Whatever fraction of a body is silicate gangue (`ores.md`'s own "oxygen source
  late" line about olivine/pyroxene) is exactly this tier's feedstock.
- **`titania`** (`ModItems.TITANIA`, from `IlmeniteReduction`) stays exactly where it
  was: `USE_PENDING → v0.62` in `NoDeadEndsTest`, with its own JEI note reading
  *"prefer save for the fine-materials tier"* (`PLAYTEST.md` §AB, item 7). An earlier
  draft of this design planned to close that debt here, through a fourth
  `titanium_electrode` crafted from `titania` itself — genuine MOE precedent
  (titanium-based inert anodes are real research), but also years earlier than the
  phase that debt actually names. Cut on the way into the build (see the status note)
  rather than spent through a side door; `titania` is still waiting for its own tier.
- **The oxygen-into-room mechanism** — reuse `SolarRetortBlockEntity.finishChlorate`'s
  own pattern (`room.addGasAt(Gas.OXYGEN, moles, cellTemperatureK)`) rather than
  inventing a second way for a machine to breathe air into a habitat. The receiving-
  room check (`receivingRoom()` — sealed, not open to space) is copied for the same
  reason `oxygen.md` §7 made it non-negotiable for the retort.
- **Power draw** — `power.md`'s existing consumer pattern (whatever
  `ProcessingBlockEntity`'s siblings that draw power already use — check
  `CarbonylRefinerBlockEntity` or the nearest power-drawing machine before inventing
  a new one).

## 5. What is new

1. `sim/ore/ElectrolysisSpecies.java` — the four metals, ordered, each with its
   `relativeVoltage` and molar mass.
2. `sim/ore/MoltenElectrolysis.java` — §3's model, MC-free, unit-tested including
   the mass-balance invariant for every target species.
3. A new machine — `ElectrolysisCellBlockEntity` (`ProcessingBlockEntity`
   subclass, three slots like the separator/bed: input, electrode, output). **No
   dial, no runtime control at all**: `Calibration.Drift.NONE`, the same
   declaration the retort, the refiner and the bed all carry now — the only thing
   an operator ever sets is which electrode is *installed*, which is a swap, not a
   handle (`design/calibration.md` §1.2). `process()` reads
   `ElectrolysisSpecies.of(getItem(SLOT_ELECTRODE))`, defaulting to `IRON` for an
   empty slot, the same shape `SolarRetortBlockEntity#process()` already uses for
   its own feed-driven target.
4. Two new electrode items — `silicon_electrode`, `aluminum_electrode` — a genuine
   crafting-cost ladder matching §1's real voltage ordering, built from materials
   this tier already proves reachable and never from this machine's own output
   (that would be circular): the silicon electrode from refined tier-1/2 materials
   (a `metal_billet` + `salvaged_circuit` pairing, matching the refiner's own
   recipe weight); the aluminum electrode a step up, adding `pure_nickel` from the
   refiner (§4), so it is provably the more expensive rung and provably not
   reachable before the chemistry tier under it is.
5. Recipe: the cell itself, craftable from what the four-trip ore economy already
   proves reachable (`design/progression-economy.md` §5) plus whatever this tier's
   own tools contribute — costed at the same "not a toy" tier `oxygen.md` §2 held
   the retort to.
6. JEI page (`CraftingTree` usage note) for the cell and each electrode, `ru_ru.json`
   entries, `/astronima ore` extended to show a cell's current target species and
   what it would take to reach the next one (§7 item 8's own debug-command rule).

## 6. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | no electrode (iron); silicon electrode; aluminum electrode; a body with none of the target oxide at all; a body that is entirely the target oxide |
| **Player behaviours** | never crafts an electrode and runs iron forever; crafts straight to an aluminum electrode without ever installing silicon first (must still work — nothing here should require a *history*, only the materials); swaps electrodes mid-idle between batches (gametested: `scenario_electrolysis_cell_targets_the_installed_electrode`); runs the cell on six panels vs. one (rate differs, target and yield-per-batch do not); runs it in an open room; feeds it something other than tailings, which the cell
refuses (§4: tailings *are* the silicate gangue this tier's feedstock is drawn
from, the same electrolytic-mineral-bearing residue Tier 1's separator already
leaves behind — raw `asteroid_rock` has not been through that separation yet) |
| **World events** | the power network dropping mid-batch (rate falls, exactly like every sibling machine — the target never changes because of it); the electrode being removed mid-batch; the receiving room's own bulkhead opening while a batch runs |
| **Expected** | the target species alone converts, at every install; power changes throughput and never which metal comes out (the row `machines.md` §7 exists for); mass balance holds for every randomised `OreBody` and every target; oxygen appears only in a sealed receiving room, exactly as the retort's own rule |

**The row that matters most:** *power changes the rate and never the target* —
mutate the block entity so watts available also gates which `ElectrolysisSpecies`
`process()` will accept, and this has to go red immediately. This is the exact
mistake the design already made once and caught only by re-reading `power.md`
before writing code (see the status note); the test is what stops it coming back
silently in a later edit.

**The second:** *iron never needs anything a starting player cannot already reach,
and aluminum never can be reached before its own ingredients are* — this tier has
to be gate-able by what got crafted, not by requiring an ore body the four-trip
economy hasn't proven reachable, or the "closes the loop" claim in §2 is
aspirational rather than true; and `aluminum_electrode`'s own recipe genuinely
costs more than `silicon_electrode`'s, or the ordering in §1 is decoration.

**Mutations planned:** make every electrode item map to the same species → the
ordering row goes red; wire watts into `process()`'s target selection instead of
only into `work` → the "power changes rate, never target" row goes red; skip the
sealed-room check → an open-room test that should read zero oxygen instead reads a
real number.

## 7. Deliberate simplifications, named

- **Three species, one `relativeVoltage` multiplier each**, not four or five
  independently derived Gibbs free energies. `ores.md` §8 already set this
  precedent for grain size; the same reasoning applies here — a player cannot
  perceive the difference between an engineering estimate and a literature
  citation, only the *ordering*, which this preserves exactly.
- **Magnesium dropped.** Real, and roughly as hard to reduce as aluminium in the
  actual Ellingham series, but a fourth "moderately hard" rung between silicon and
  aluminium would cost a whole electrode item and a whole test row to teach a
  player nothing they don't already learn from silicon. If magnesium ever earns
  its own use downstream, it slots in here later — the model does not have to
  change shape to add a rung, only the enum.
- **Titanium dropped too, for a different reason** (see the status note's third
  revision): not "teaches nothing new" like magnesium, but that reaching it here
  would have spent `titania`'s existing `USE_PENDING → v0.62` debt years before the
  phase that debt is named for. The rung is real, the ordering in §1 already places
  it, and the enum does not have to change shape to add it back — only the moment
  it gets added should be the one `titania`'s own debt actually names, not whenever
  a fourth electrode is convenient to reach for.
- **One target, not a mixture, per §3.** A real cell at a fixed voltage reduces
  everything below its threshold at once; this cell reduces only what its
  electrode is tuned for. Named there rather than repeated here because it is the
  decision the whole slot design turns on, not an incidental cut.
- **No electrode wear.** Real MOE anodes consume themselves; modelling that would
  turn a deliberate, occasional crafting decision (which electrode is installed)
  into a recurring consumable tax on top of it, which is a different mechanic this
  design is not asking for. The electrode is equipment, not a reagent.
- **No liquid metal handling as its own mechanic.** The cathode product is treated
  as an instant solid output, the same simplification `CarbonylProcess`'s own
  "plates out" already makes for its metal.
