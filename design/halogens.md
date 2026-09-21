# System Design — Halogens, Cleanrooms & Semiconductors (v0.7)

> Before working from this document, re-read PLAN.md rules 1 (sim first), 8 (name
> simplifications), 9 (stateful blocks are readable), 12 (plan the test before writing it),
> 13 (same door the player uses), 14 (move the assertion when a scenario cannot be staged in
> plain JUnit), 16/46/96 (a second guarded copy, not a shared dependency, when two systems
> must agree), 20 (iterate a published list rather than writing N lines).

Status: **Part A built and gated** (rock salt → sodium + chlorine, the Downs process). **Part B
built and gated** (zone refining electrolytic silicon into wafer-grade stock). **Part C1 built and
gated** (real HF production). **Part C2 built and gated** (the contact hazard). **Part C3 built and
gated** (the cleanroom). **Part C4 building this session** (circuit fabrication) — the last piece
of v0.7.

## 0. Scope, stated up front

PLAN's v0.7 line names two things in one breath: a halogen chemistry chain (brine/dirty ice →
Cl2, Na, HF precursors) and a cleanroom/wafer/circuit-fabrication mechanic gated on it. Splitting
this into three parts, the same discipline `design/radiation.md` §0 used for gamma/neutron:

- **Part A — the Downs process (this session).** Rock salt, melted and electrolyzed, into real
  sodium metal and real chlorine gas. Self-contained: one new ore, one new machine, one new
  hazardous metal, and chlorine's own toxicity model (already built — see §4) gets its first
  actual source.
- **Part B — zone refining (not started).** PLAN.md's own v0.33 Tier-3 roadmap already named this
  exactly: *"Zone refining: semiconductor-grade silicon for wafers (v0.7 cleanroom)"* — the
  feedstock is `astronima:silicon`, already produced by the electrolysis cell
  (`ElectrolysisSpecies.SILICON`), purified further rather than sourced fresh. A single-input,
  single-output machine in the same shape as the titanium cell, once built.
- **Part C — HF, the cleanroom, and circuit fabrication.** PLAN's own hazard line —
  *"HF handling: contact = deep-tissue damage ignoring armor"* — bundles a real chemistry chain, a
  brand-new contact-hazard mechanism, a brand-new room quantity, and a machine gated on both. Rule
  "decompose and plan" refuses that in one pass exactly as hard as it refused bundling A/B/C
  together, so Part C splits again, the same way:
  - **C1 — HF production (this session).** Real fluorite digestion — `CaF2 + H2SO4 -> CaSO4 +
    2HF` — reusing the sulfuric acid plant's own product as a reagent rather than sourcing a third
    acid from scratch. Self-contained on purpose: it gives HF a real chemical source and gives
    `astronima:sulfuric_acid` its own first real consumer, without yet touching either of the two
    mechanisms below. The bottled acid it produces is inert cargo until C2 exists — named
    honestly as a `NoDeadEndsTest.USE_PENDING` entry, the same shape `wafer_silicon` already
    carries for C4.
  - **C2 — the contact hazard (this session).** Every hazard this mod has ever built is inhalation
    or exposure through `RoomState`'s partial pressure or an accumulated body dose (`GasToxicity`,
    `RadiationDose`); nothing models contact with a held liquid bypassing worn armor. A genuinely
    new mechanism, not a variant of an existing one — see §22 below.
  - **C3 — the cleanroom (this session).** A tracked room "cleanliness" quantity with no existing
    analogue (`Contamination.java`'s pathogen load is the closest shape, but it lives on
    surfaces/skin, not rooms) plus a controller block (positive pressure + HEPA) that raises it —
    see §30 for the real scope this session settled on, including the "bunny suit" cut it names
    honestly. A second genuinely new mechanism — bundling it with C2 would have been the exact
    two-new-mechanisms failure mode §0 already refused once at the Part C level.
  - **C4 — circuit fabrication (this session).** Wafer etching: `wafer_silicon` (Part B) plus C1's
    own HF, gated on the cleanroom controller's own certified cleanliness (C3) and reusing C2's own
    contact-hazard machinery at the one real moment handling HF by hand still makes sense. Produces
    this mod's real electronics gate — PLAN.md's own v0.81/v0.82 name it as what unlocks the smart
    visor and SCADA automation, so its output is this part's own honest "not yet," not an invented
    use. See §39 for the real scope this session settled on.

Named division of labour, not a promise about order: any of A/B/C1-C4 could land before another
regardless of which is picked up next, and C4 is the only one with a hard dependency (on C1, C2
and C3 all at once).

## 1. The real chemistry (Part A)

### 1.1 The Downs process

Molten sodium chloride electrolysis is real, industrial, and still how sodium metal is made
today — Faraday first isolated sodium this way in 1807, and the Downs cell is the modern version:

```
2 NaCl (l)  →  2 Na (l)  +  Cl2 (g)
```

NaCl melts at 1074 K. Real Downs cells mix in CaCl2 to lower the working temperature to roughly
850 K; this design cites NaCl's own melting point directly rather than modelling the flux
separately — the same class of simplification `design/titanium-reduction.md` already makes citing
~900 K for FFC-Cambridge's own CaCl2 bath.

### 1.2 Why sodium is the hardest metal this mod makes

Standard reduction potentials: E°(Na⁺/Na) = −2.71 V, E°(Cl2/Cl⁻) = +1.36 V. Theoretical minimum
cell voltage:

```
V = 1.36 − (−2.71) = 4.07 V
```

For comparison, `design/titanium-reduction.md` cites FFC-Cambridge at 1.7 V and Hall-Héroult
aluminium at ~2.73 V. Sodium's real electropositivity — the same property that makes it violently
reactive (§1.3) — is also why it needs more than twice titanium's voltage to reduce. Energy per
kilogram, at the same 65% real-cell efficiency `design/electrolysis.md` §1 already establishes as
this mod's standard:

```
Theoretical minimum:  (1000 g / 22.99 g/mol) × 96485 C/mol × 4.07 V ≈ 17.08 MJ / kg Na
This design's number (65% efficiency):  ≈ 26.3 MJ / kg Na
```

The highest energy cost per kilogram of anything this mod produces — named here so a future
`downsElectrolysisCostsWhatTheChemistrySays`-style test has a real number to check against.

### 1.3 Sodium's real hazard, and what this pass does with it

Real sodium reacts violently with water: `2 Na + 2 H2O → 2 NaOH + H2`, exothermic enough to melt
and often ignite the hydrogen it releases. This pass gives sodium a genuine, tested interaction —
right-click it against water and the real reaction runs (§5) — rather than a background
room-storage hazard. A full "sodium left in a humid room reacts on its own" mechanic is a
reasonable future extension (the room already tracks water vapor partial pressure), but it is not
built here: naming a real, working interaction and shipping it is worth more than a half-modelled
ambient hazard, and rule 8 asks that the cut be named, not that every cut be filled immediately.

### 1.4 Chlorine already has a hazard — this just gives it a source

`Gas.CHLORINE` and its toxicity bands (`GasToxicity.acute`, 0.00003/0.0003/0.003/0.01 kPa) have
existed since the solar retort's own chlorate-decomposition byproduct — `Gas.CHLORINE`'s own
javadoc names v0.7 by number, written in anticipation of this exact machine. Nothing new is needed
on the hazard side: the Downs cell vents into a room exactly like the troilite roaster vents SO2,
and the room already knows what to do with it.

## 2. Feedstock: halite ore

A new standalone `WorldSource` ore block, the same shape `hematite_ore`/`ilmenite_ore` already
are — not part of the crushed-ore/`OreGrade` composite system, since real rock salt is a
near-pure evaporite mineral, not a silicate assemblage a crusher/separator pair would improve.

**Depth band and rarity** (`AsteroidChunkGenerator`): scattered single-block ore, shell-coordinate
band `t ∈ (0.55, 0.90)` — deliberately overlapping the ice band (`t ∈ (0.45, 0.85)`, coherent noise
blobs), the mechanical honest version of PLAN's own "brines/dirty ice" framing: real evaporite salt
forms from evaporating water, so it reads naturally as a neighbour of the ice lenses without a new
mechanical coupling to them. `HALITE_BASE_CHANCE = 0.011` (between chlorate's 0.010 and hematite's
0.012 — a common feedstock, not a rare find, since it now roots two products) with a
`ResourceFloor`-guaranteed minimum of 40,000 across the asteroid, the same shape every other
scattered ore already uses.

## 3. The machine

One new `ProcessingMenu.Kind`, `DOWNS_CELL` — plain two-slot (ore in, sodium out), no dial, no
drift, mirroring `TroiliteRoasterBlockEntity`'s own shape exactly (one ore item = one fixed-mass
charge, converted in a single `finishBatch()` call, gas vented straight into the room). It needs
power the same generic way every processing machine already does (`workRequired()`/`work`), for
the same honest reason `design/electrolysis.md` already gives molten-oxide electrolysis one: this
is real electrochemistry, not a fire.

```
sim/chem/HaliteElectrolysis.java   — pure Downs-process stoichiometry (Minecraft-free, rule 1)
block/DownsCellBlock.java          — mirrors TroiliteRoasterBlock exactly
block/entity/DownsCellBlockEntity.java — mirrors TroiliteRoasterBlockEntity exactly
```

`HALITE_GRAMS_PER_ITEM = 200.0`: one halite ore item's own declared mass, the same
grams-per-item convention `IronSmelterBlockEntity` already established, chosen so one batch yields
a handful of sodium items rather than the dozens a whole-body-charge convention (`CHARGE_GRAMS =
4000`) would give for an already-near-pure feedstock. Molar mass NaCl = 58.44 g/mol:

```
200 g / 58.44 g/mol ≈ 3.42 mol NaCl → 3.42 mol Na, 1.71 mol Cl2 per batch
```

Sodium items counted at `MOL_PER_ITEM = 1.0`, the same convention `ElectrolysisCellBlockEntity`
already uses — 3 items per full batch.

## 4. Sodium's own interaction: water, for real

`SodiumItem extends Item`, `useOn(UseOnContext)` mirroring the shape every other custom-behaviour
item in this mod already uses (`PetriDishItem`'s swab, for the exact "check the clicked block,
run the real reaction, play a sound" structure). Right-clicking a placed sodium item onto a water
block:

- Shrinks the held stack by one.
- Vents real hydrogen (`Gas.HYDROGEN`, already in the roster) into the room touching the clicked
  position, if there is one sealed — the stoichiometric real ratio, 1 mol H2 per 2 mol Na.
- Plays a real fizzing/extinguish sound and a chat line naming the reaction (NaOH forms; no new
  item invented for it — see §6's `NoDeadEndsTest` note for why sodium does not need one).

This is Item behaviour, not a `ProcessingRecipe`/`CraftingTree` transformation — the exact shape
`NoDeadEndsTest`'s own `TERMINAL` set already keeps entries for ("consumed by being blown, which
no recipe can express"). Vented hydrogen is real and flammable: a player who does this near an
open flame in a sealed room is doing real, correctly-modelled chemistry to themselves, the same
"the diagnosis and the damage can never disagree" discipline every other hazard here already
keeps, through the existing `Ignition` system rather than a new one.

## 5. Test plan (rule 12)

| Variant | Covered |
|---|---|
| `HaliteElectrolysis.step` at a full charge | yields exactly the real 2:1 Na:Cl2 mole ratio |
| `HaliteElectrolysis.step` at partial rate | scales linearly, same shape every sibling `step` uses |
| A spent/empty charge | yields nothing, never negative |
| `DownsCellBlockEntity` with no ore | does not run |
| `DownsCellBlockEntity` with halite ore, room sealed | consumes ore, produces sodium items, vents
  the real Cl2 mol amount into the room |
| `DownsCellBlockEntity` with halite ore, no sealed room to vent into | holds (mirrors the
  electrolysis cell's own `BACKPRESSURE` gate) |
| `SodiumItem.useOn` a non-water block | does nothing, item untouched |
| `SodiumItem.useOn` water, room sealed | stack shrinks by one, real H2 mol appears in the room |
| `SodiumItem.useOn` water, no room | stack still shrinks (the reaction happens; there is just
  nowhere for the gas to go, matching an EVA'd player's own open-air case) |
| Player-scenario (rule 11): place halite ore in a Downs cell in a sealed room, run it, read real
  sodium out of the output slot and real Cl2 in the room afterward |

## 6. Reachability (rule 6) and item coverage

- `halite_ore`: `CraftingTree.WorldSource`, the same "scattered through deep rock" framing
  `chlorate_ore`/`hematite_ore` already use, naming the ice-adjacency from §2.
- `astronima:sodium`: `CraftingTree.Transformation("astronima:sodium", "astronima:halite_ore")` —
  a real machine step, not a hand recipe, the same shape `metal_billet`/`pure_nickel` already use.
- `NoDeadEndsTest.TERMINAL` gains `astronima:sodium`, with the same class of comment the set
  already carries for "consumed by an interaction no recipe can express" (§4) — real, tested
  functionality, not a dead end dressed up as one.
- Chlorine needs no entry anywhere in `CraftingTree`/`NoDeadEndsTest`: it is a gas, not an item,
  and its hazard model already existed before this machine gave it a source (§1.4).
- JEI: `MachinePages.DOWNS_CELL`, `ProcessingRecipe::downsCell` — one page, real input (halite ore)
  and real output (sodium), following `astronima:jei_machine_transformations_are_visible`'s own
  now-established discipline (PLAN.md rule 127): the Transformation above and this page's own
  input/output must actually agree, or the new gametest catches it the same way it caught
  `metal_billet`.

## 7. Mutations to prove (rule 12)

- Change `HaliteElectrolysis.NA_PER_NACL` from `1.0` to `2.0` —
  `aFullChargeAtFullRateYieldsTheRealTwoToOneRatio` must fail, since the real 2:1 Na:Cl2 ratio it
  asserts would be wrong. Confirmed: 2 of 6 tests failed. Reverted.
- Change `HaliteElectrolysis.CL2_PER_NACL` from `0.5` to `1.0` — the same test must fail on the
  chlorine half of the ratio instead. Confirmed: 1 of 6 tests failed. Reverted.
- Remove `DownsCellBlockEntity.finishBatch()`'s `feed.shrink(1)` — the real door, through
  `serverTick()`/`finishBatch()` rather than calling the sim directly.
  `scenario_downs_cell_splits_rock_salt` must fail on "the rock-salt feed survived a finished
  batch untouched". Confirmed against the real registry via `runGameTestServer`: failed with
  exactly that message. Reverted.

## 8. Phasing

Sim layer (`HaliteElectrolysis`) and its unit tests first (rule 13's honest first consumer is the
test itself, same as every other sim class here). Then the ore (worldgen + registry + datagen),
the machine (block/block entity/menu wiring — `ProcessingMenu.Kind`, `MachineKind`,
`MachineBody`'s five per-kind switches, `PanelLayout`), the JEI page, `SodiumItem`, then every
datagen/reachability/lang site, then the player-scenario gametest. Verified by
`./gradlew compileJava compileTestJava test`, `runData`, and `runGameTestServer` each run
standalone (PLAN.md rule 111 — never combined in one invocation). `runClient` remains the
player's own check per rule 4, recorded in PLAYTEST.md.

---

# Part B — Zone refining

Status: **building this session.** Feedstock already exists (`astronima:silicon`, off the
electrolysis cell's own silicon electrode) — this part purifies it further, rather than sourcing
anything new. No new ore, no new hazard: the smallest of the three parts, exactly as §0 said.

## 9. The real physics

### 9.1 Segregation, not reaction

Zone refining does not change what an atom is — it exploits the fact that a molten zone dragged
along a rod rejects most impurities into the liquid it is about to leave behind, rather than
letting them freeze into the crystal behind it. The ratio that governs this is the **segregation
coefficient**, `k = C_solid / C_liquid` at the freeze front. `k < 1` means an impurity prefers the
melt; the smaller `k` is, the more effectively one pass sweeps that impurity toward the tail.

This mod's own electrolytic silicon is a real, motivated case for this: `ElectrolysisSpecies`
(`sim/ore/ElectrolysisSpecies.java`) pools iron and silicon out of the *same* electrolytic-mineral
mass, with iron dominating that pool at `yieldFraction = 0.55` against silicon's own `0.18` — so
electrolytic silicon carrying trace metallic (iron-family) contamination from sharing a melt with
iron reduction is the honest in-fiction story, not an invented flaw.

### 9.2 The one real number this needs

Real published segregation coefficients for silicon (Trumbore 1960, *Solid Solubilities of
Impurity Elements in Germanium and Silicon*, Bell System Technical Journal, still the standard
reference table): transition metals segregate almost perfectly —

```
k(Fe in Si) ≈ 8 × 10⁻⁶
```

— against real silicon *dopants*, which segregate far worse: `k(P) ≈ 0.35`, `k(B) ≈ 0.8`. This is
exactly why real float-zone refining is celebrated for scrubbing metallic contamination in very few
passes and is nearly useless against boron — a real limitation this design does not need to model,
because nothing in this mod's own silicon story ever introduces a dopant; the contamination it
actually has is metallic, from the shared melt (§9.1), which is precisely the case zone refining is
real-world excellent at.

### 9.3 One pass is enough here, and the real formula says why

Pfann's own single-pass zone-melting result (W.G. Pfann, *Zone Melting*, 1958) gives the impurity
concentration left behind at position `x` along a rod of length 1, after a zone of length `l` has
swept from `x = 0`:

```
C(x)/C0 = 1 - (1-k) * e^(-kx/l)
```

valid for `0 <= x <= 1-l` — the final zone-length segment never gets swept by anything and freezes
in place carrying whatever it accumulated, which is exactly why that segment is cropped and
discarded rather than sold as wafer stock. With `k = 8×10⁻⁶`, `C(x)/C0` stays within a hair of `k`
itself across the *entire* purified length (at `x = 1-l`, `C(x)/C0 ≈ 8×10⁻⁵` — still five nines of
reduction) — real transition-metal segregation is so favourable that a single pass purifies
essentially the whole rod, which is exactly why this machine needs no dial, no multi-pass loop, and
no drift: the real physics already gives one clean, un-tunable answer, the same reasoning
`design/electrolysis.md` §4 gives for why that cell has no dial either.

### 9.4 The zone length: a real, named simplification

The molten zone's own length relative to the rod is a real *process* choice (a coil-width/travel-
speed tradeoff), not a material constant — practical float-zone rigs run zone lengths from roughly
5% to 20% of total charge length. This design picks the middle of that real range,
`ZONE_LENGTH_FRACTION = 0.1`, named here as the simplification rule 8 asks for: an invented-looking
round number that is in fact a real practitioner's free parameter, not a material property this mod
is pretending to have measured.

## 10. The machine

One new `ProcessingMenu.Kind`, `ZONE_REFINER` — plain two-slot (silicon in, wafer-grade silicon
out), no dial, no drift, mirroring `TitaniumCellBlockEntity`'s own shape (§10 of this doc; see
`design/titanium-reduction.md` §3 for the sibling this is closest to). Unlike the titanium cell,
it consumes several feed items per batch rather than one — the same `FEED_PER_BATCH`/
`feed.getCount() >= FEED_PER_BATCH` shape `SlsPrinterBlockEntity` already uses — because the real
yield fraction (§9.4) only produces a clean whole-item count off a batch bigger than one:

```
sim/ore/ZoneRefining.java            — pure segregation/yield math (Minecraft-free, rule 1)
block/ZoneRefinerBlock.java          — mirrors TitaniumCellBlock exactly
block/entity/ZoneRefinerBlockEntity.java — mirrors SlsPrinterBlockEntity's multi-item batch shape
```

`FEED_PER_BATCH = 10` silicon items (one rod's worth, an item-count convention the same way
`SLS_PRINTER.FEED_PER_BATCH` and `COLD_FORGE.GRAINS_PER_BILLET` already are), yielding
`floor(10 * YIELD_FRACTION) = floor(10 * 0.9) = 9` wafer-grade items — the tenth item's worth of
mass is the real cropped, contaminated tail (§9.3), discarded rather than turned into a new
tailings item, the same way `MoltenElectrolysis.Charge.residueGrams` already discards mass that
never converts without inventing a byproduct item for it.

No new feedstock, no new room reagent: this is the first machine in the mod whose entire input is
another machine's own output rather than raw ore or a crafted part.

## 11. Test plan (rule 12)

| Variant | Covered |
|---|---|
| `ZoneRefining.concentrationRatio(0)` | equals the real segregation coefficient `k` exactly (Pfann's formula at `x=0`) |
| `ZoneRefining.concentrationRatio` at the far end of the purified length | still far below 1 — the whole rod purifies, not just the leading edge |
| `ZoneRefining.wafersPerBatch` at a full batch | the real `floor(FEED_PER_BATCH * YIELD_FRACTION)` count |
| `ZoneRefining.wafersPerBatch` below `FEED_PER_BATCH` | not callable / not this machine's concern — `hasFeed()` gates it instead |
| `ZoneRefinerBlockEntity` with fewer than `FEED_PER_BATCH` silicon items | does not run |
| `ZoneRefinerBlockEntity` with a full batch | consumes exactly `FEED_PER_BATCH`, produces exactly `wafersPerBatch()` wafer-grade items |
| `ZoneRefinerBlockEntity` with output slot full | holds, same `hasRoomForProduct` gate every sibling machine already has |
| Player-scenario (rule 11): feed a zone refiner ten silicon items, run it, read nine real
  `wafer_silicon` items out of the output slot and one silicon item's worth of mass gone for good |

## 12. Reachability (rule 6) and item coverage

- `astronima:zone_refiner`: `CraftingTree.Shaped`, a fresh corner/edge/centre permutation of this
  tier's own billet/circuit/plate family (`CPC`/`PBP`/`CPC`) — every other permutation of those
  three parts across three roles is already spoken for by a sibling cell.
- `astronima:wafer_silicon`: `CraftingTree.Transformation("astronima:wafer_silicon",
  "astronima:silicon")` — a real machine step, not a hand recipe, next to silicon's own
  `Transformation` from tailings.
- `NoDeadEndsTest.USE_PENDING` drops `astronima:silicon` (it now has a real consumer) and gains
  `astronima:wafer_silicon -> v0.7`, the same "the phase names the future consumer" entry silicon's
  own entry already was — Part C's circuit fabrication is that consumer, not yet built.
- `astronima:zone_refiner` joins `NoDeadEndsTest.TERMINAL`: a machine, placed.
- JEI: `MachinePages.ZONE_REFINER`, `ProcessingRecipe::zoneRefiner` — one page, real input
  (10 silicon) and real output (9 wafer-grade silicon), checked the same way
  `astronima:jei_machine_transformations_are_visible` already checks the Downs cell.
- `Chemistry.java` gains `substance("wafer_silicon", "Si")` hand-written next to `silicon` itself —
  zone refining changes purity, not elemental identity, and this model has no purity axis to move
  (the same honest limit `design/chemistry-tooltip.md` already states for alloys' single
  representative ratio).

## 13. Mutations to prove (rule 12)

- Change `ZoneRefining.SEGREGATION_COEFFICIENT_IRON` from `8.0e-6` to `0.5` —
  `concentrationRatioAtStartEqualsK` stays green (Pfann's formula returns exactly `k` at `x=0` for
  *any* `k`, by construction — that test proves the formula, not the real value), but
  `concentrationStaysNearKAcrossTheWholePurifiedLength` fails: with `k=0.5` the far-end
  concentration comes back `0.994`, nowhere near the asserted "far below the feed". Confirmed:
  1 of 5 tests failed, and it was the one that actually encodes the real number, not the one this
  doc first guessed. Reverted.
- Remove `ZoneRefinerBlockEntity.finishBatch()`'s `feed.shrink(FEED_PER_BATCH)` — the real door,
  through `serverTick()`/`finishBatch()`. Confirmed against the real registry via
  `runGameTestServer`: `scenario_zone_refiner_purifies_silicon` failed with exactly "The silicon
  feed survived a finished batch untouched (10 astronima:silicon)". Reverted.

## 14. Phasing

Sim layer (`ZoneRefining`) and its unit tests first. Then the machine (block/block entity/menu
wiring — `ProcessingMenu.Kind`, `MachineKind`, `MachineBody`'s five per-kind switches,
`PanelLayout`), the JEI page, then every datagen/reachability/lang site, then the player-scenario
gametest. Verified by `./gradlew compileJava compileTestJava test`, `runData`, and
`runGameTestServer` each run standalone (PLAN.md rule 111). `runClient` remains the player's own
check per rule 4, recorded in PLAYTEST.md.

---

# Part C1 — HF production

Status: **building this session.** Real fluorite digestion, no new hazard model yet (that is C2)
and no cleanroom (C3) — see §0's own breakdown of why Part C could not be one pass.

## 15. The real chemistry

### 15.1 The reaction

The real industrial route to hydrofluoric acid (the "salt cake" or Bertrand process, still how
most of the world's HF is made today):

```
CaF2 (s)  +  H2SO4 (l)  ->  CaSO4 (s)  +  2 HF (g/aq)
```

Fluorite (calcium fluoride) digested by sulfuric acid — this mod's own `astronima:sulfuric_acid`,
off the plant `design/chemistry-loop.md` §2.7 already built, giving that item its first real
consumer rather than sourcing a third acid from nothing.

### 15.2 Why this needs real heat, not a cold mix

Standard formation enthalpies (kJ/mol, standard references): `CaF2(s) = -1228.0`,
`H2SO4(l) = -814.0`, `CaSO4(s) = -1434.5`, `HF(g) = -273.3`. Net reaction enthalpy:

```
dH = [CaSO4 + 2*HF] - [CaF2 + H2SO4]
   = [-1434.5 + 2*(-273.3)] - [-1228.0 + -814.0]
   = -1981.1 - (-2042.0)
   = +60.9 kJ/mol CaF2
```

Endothermic — real plants run this in a heated kiln (~200-250C), not a room-temperature mix, which
is exactly why this machine draws real power rather than reacting for free the moment both
reagents are present, the same "real power buys rate, never a free reaction" rule every other
machine in this mod already keeps.

### 15.3 HF's real hazard, deliberately not modelled yet

Real hydrofluoric acid is uniquely dangerous among laboratory acids: it penetrates skin painlessly
and attacks the calcium in bone and nerve tissue beneath it, which is why standard armor/PPE
against it is different in kind, not just degree, from an acid splash — the real fact behind
PLAN's own *"contact = deep-tissue damage ignoring armor."* This pass gives HF a real chemical
source and stops there on purpose (§0/C2): a bottled item, correctly composed, correctly reactive
in `Chemistry.java`, and inert as cargo until C2's contact-hazard mechanism exists to give it
teeth. Shipping a half-built hazard (a scary tooltip with no actual mechanism behind it) would be
worse than shipping none — the same discipline `design/radiation.md` §0 used to refuse a neutron
channel with no neutron source.

## 16. Feedstock: fluorite ore

A new standalone `WorldSource` ore block, the same shape `halite_ore` already is. Real fluorite is
a hydrothermal vein mineral, not an evaporite — geologically a neighbour of the deep, magmatic-
process minerals rather than the ice/salt band halite shares, so it is placed overlapping
ilmenite's own deep band (`t ∈ (0.0, 0.60)`) rather than halite's shallower one:
`FLUORITE_BASE_CHANCE = 0.009` (matching ilmenite's own rarity — a real vein mineral, not a bulk
one) with a `ResourceFloor`-guaranteed minimum of 20,000, the same shape every other scattered ore
already uses.

## 17. The machine

One new `ProcessingMenu.Kind`, `HF_DIGESTER` — the mod's second machine with two *required* feed
slots and two product slots at once (`IronSmelterBlockEntity` has two feeds but only one is
mandatory; this reaction has no crude-without-flux shortcut, both reagents are stoichiometric
requirements). Mirrors `IronSmelterBlockEntity`'s own slot-plumbing overrides
(`getSlotsForFace`/`canPlaceItemThroughFace`/`canPlaceItem`) exactly, with `hasFeed()` requiring
both reagents rather than just the first.

```
sim/chem/FluoriteDigestion.java   — pure digestion stoichiometry (Minecraft-free, rule 1)
block/HfDigesterBlock.java        — mirrors IronSmelterBlock's two-feed shape
block/entity/HfDigesterBlockEntity.java — mirrors IronSmelterBlockEntity, both feeds mandatory
```

`FLUORITE_MOL_PER_CHARGE = 3.0` — a designer's choice (this ore has no real per-item mass any more
than titania or halite do), picked so a full charge needs exactly three whole
`astronima:sulfuric_acid` items rather than a fractional one, the real 1:1 CaF2:H2SO4 ratio:

```
FLUORITE_GRAMS_PER_ITEM = 3.0 mol * 78.075 g/mol (CaF2) ~ 234.2 g
one charge: 3 mol CaF2 + 3 mol H2SO4 -> 3 mol CaSO4 + 6 mol HF
```

Both outputs counted at the same `MOL_PER_ITEM = 1.0` convention `SodiumItem`/`ElectrolysisCell`
already use: one full charge yields 3 `astronima:gypsum` and 6 `astronima:hydrofluoric_acid`.

## 18. Test plan (rule 12)

| Variant | Covered |
|---|---|
| `FluoriteDigestion` net enthalpy | matches the real formation-enthalpy arithmetic, and is positive (endothermic) |
| `FluoriteDigestion.hfMolFrom`/`gypsumMolFrom` at a full charge | real 1:2:1 CaF2:HF:CaSO4 ratio |
| A spent/zero feed | yields nothing, never negative |
| `HfDigesterBlockEntity` with only fluorite, no acid | does not run |
| `HfDigesterBlockEntity` with only acid, no fluorite | does not run |
| `HfDigesterBlockEntity` with both reagents at a full charge | consumes exactly 1 fluorite + 3 acid, produces exactly 6 HF + 3 gypsum |
| `HfDigesterBlockEntity` with output slots full | holds, same `hasRoomForProduct` gate every sibling machine already has |
| Player-scenario (rule 11): load a digester with fluorite and three sulfuric acid, run it, read real HF and gypsum out of both output slots |

## 19. Reachability (rule 6) and item coverage

- `fluorite_ore`: `CraftingTree.WorldSource`, the same "scattered through deep rock" framing every
  other scattered ore already uses, naming the real vein-mineral placement from §16.
- `astronima:hydrofluoric_acid`/`astronima:gypsum`: both
  `CraftingTree.Transformation(..., "astronima:fluorite_ore")` — a real machine step, not a hand
  recipe, the same shape `slag`'s own declaration from `hematite_ore` already uses. Sulfuric
  acid's own real consumption by this machine is not separately expressible (`Transformation`
  takes one parent, the same limitation `slag`'s own flux input already hits) — sulfuric acid
  keeps its own `NoDeadEndsTest.TERMINAL` entry, now naming this machine as its real use.
- `NoDeadEndsTest.USE_PENDING` gains `astronima:hydrofluoric_acid -> v0.7` — the same "the phase
  names the future consumer" shape `wafer_silicon`'s own entry already is; C4's circuit
  fabrication is that consumer, not yet built. `astronima:gypsum` joins `TERMINAL` instead: a real
  byproduct with real industrial uses (plaster, cement) this mod does not model, the same honest
  "not yet" `carbon_powder` already carries, since no phase names a specific future consumer for
  it.
- `astronima:hf_digester` joins `TERMINAL`: a machine, placed.
- **Found while here**: `NoDeadEndsTest.USE_PENDING`'s own `astronima:magnesium_oxide -> v0.33`
  entry was stale — PLAN.md's v0.55 Tier 2 section says outright *"Fluxing and slagging —
  built"*, naming `IronSmelterBlock` as the real, already-shipped consumer that entry claimed did
  not exist yet. Moved to `TERMINAL`, same reasoning as sulfuric acid above (a flux/second-feed
  input `Transformation` cannot separately express).
- JEI: `MachinePages.HF_DIGESTER`, `ProcessingRecipe::hfDigester` — one page, two real inputs
  (fluorite ore, sulfuric acid) and two real outputs (HF, gypsum), checked the same way
  `astronima:jei_machine_transformations_are_visible` already checks the zone refiner.
- `Chemistry.java` gains `substance("fluorite_ore", "CaF2")`, `substance("hydrofluoric_acid",
  "HF")`, `substance("gypsum", "CaSO4")` — three plain new formulas, no derivation needed.

## 20. Mutations to prove (rule 12)

- Change `FluoriteDigestion`'s `HF_PER_CAF2` from `2.0` to `1.0` — the ratio test must fail, since
  the real 1:2 CaF2:HF stoichiometry it asserts would be wrong.
- Remove `HfDigesterBlockEntity.finishBatch()`'s fluorite `shrink(1)` — the real door, through
  `serverTick()`/`finishBatch()`. `scenario_hf_digester_reacts_fluorite_and_acid` must fail on
  "the fluorite feed survived a finished batch untouched".

## 21. Phasing

Sim layer (`FluoriteDigestion`) and its unit tests first. Then the ore (worldgen + registry +
datagen), the machine (block/block entity/menu wiring, both feed slots mandatory), the JEI page,
then every datagen/reachability/lang site, then the player-scenario gametest. Verified by
`./gradlew compileJava compileTestJava test`, `runData`, and `runGameTestServer` each run
standalone (PLAN.md rule 111). `runClient` remains the player's own check per rule 4, recorded in
PLAYTEST.md.

---

# Part C2 — The contact hazard

Status: **building this session.** Gives `astronima:hydrofluoric_acid` — inert cargo since C1 —
its own teeth: real contact damage, on the real door a player uses, that does not ask whether a
suit is worn. No cleanroom (C3) and no circuit fabrication (C4) — this part is exactly the one
mechanism §0 named for it, and nothing more.

## 22. The real medicine, and why it needs a genuinely new mechanism

Every hazard this mod has shipped so far is one of two shapes: an inhaled/absorbed exposure read
off `RoomState`'s partial pressure (`GasToxicity` — H2S, SO2, NH3, Cl2, CO), or an accumulated body
dose gated on whether the suit is sealed (`RadiationDose`, `Barotrauma.damage(boolean sealedSuit,
…)`, the pathogen `Contamination`/`Exposure`/`Barrier` chain — `Barrier.GLOVES` stops
`Route.CONTACT` outright when intact). Every one of them asks the suit a question first.

Real hydrofluoric acid does not let you ask that question. Concentrated HF is a *small, weakly
dissociated* molecule — unlike a strong mineral acid, it does not immediately ionise and burn on
contact, so it crosses the stratum corneum with no pain and no warning. Once past skin, it
dissociates and its fluoride ion binds calcium and magnesium in the tissue beneath, forming
insoluble CaF2/MgF2 — deep enough to reach bone (PLAN.md's own "deep-tissue damage"), and in high
enough dose, systemically: depleting the blood's own ionised calcium (hypocalcemia) into a fatal
cardiac arrhythmia. This is real, well documented occupational-toxicology fact, and it is *why*
this mod's every other contact model (`Barrier.GLOVES`) is the wrong shape for it — that model
answers "is there an intact barrier," and HF's real danger is that an intact barrier not
specifically rated for it does not matter. A model that consulted `SuitCondition` at all would be
lying about the one fact this part exists to teach.

## 23. The mechanism: a dose, not a gate

`sim/physio/ChemicalBurn.java` — pure, Minecraft-free (rule 1), and deliberately shaped like
`RadiationDose` rather than like `Barrier`/`Exposure`: an accumulated real-gram dose that a contact
event adds to and that the body slowly clears, crossing named severity thresholds exactly the way
gamma dose does. The *shape* is a real, tested precedent worth reusing (rule 16/46: re-derive the
constants, don't just copy them); the *trigger* — a discrete contact event with no suit check at
all — is the genuinely new part §22 asks for.

**The real number.** This mod's own `hydrofluoric_acid` item already sits at one mole per item
(`HfDigesterBlockEntity.MOL_PER_ITEM = 1.0`, fixed by Part C1) and HF's own real molar mass is
already declared (`FluoriteDigestion.HF_MOLAR_MASS = 20.006` g/mol). One full item is therefore
**20.006 g of real HF** the instant it touches skin — not a new number invented for this part, the
same one Part C1 already fixed. Occupational-toxicology case literature documents fatal systemic
fluoride poisoning from concentrated (>50%) HF contacting only a few percent of body-surface area,
at absorbed masses on the order of a few grams to a few tens of grams — a single mishandled item's
real mass already sits inside that real lethal range. That is the honest reason one bottle is
already dangerous, not a tuned number.

```
MILD_AT_GRAMS     = 2.0
SEVERE_AT_GRAMS   = 8.0
CRITICAL_AT_GRAMS = 20.0
```

These four bands are this design's own reasoned pick inside the real cited range — the same "real
practitioner's free parameter, not a measured material constant" treatment §9.4 already gives
`ZONE_LENGTH_FRACTION` — chosen specifically so **one full item's own real mass (20.006 g) always
lands at CRITICAL**, never short of it: touching one bottle bare-handed is meant to be a genuine,
likely-fatal mistake, the same fear PLAN.md names it for ("the mod's most feared liquid, as in real
labs").

**Recovery**, `RECOVERY_GRAMS_PER_S = MILD_AT_GRAMS / 86400`, mirrors `RadiationDose`'s own "sized
so clearing the lowest band alone takes about a real day" convention. Clearing a full CRITICAL dose
this way takes on the order of ten real days — slower than any gas dose this mod models, which is
honest: real systemic fluoride poisoning recovers over days, not minutes, when it recovers at all.

**No suit parameter, anywhere in this file — checked by its own absence.** `ChemicalBurn.contact`
and `ChemicalBurn.recover` take a dose in grams and nothing else. There is no boolean to flip, no
`SuitCondition` import to remove by accident: the mechanism cannot be gated on armor because it was
never given the parameter to gate on.

## 24. The interaction: `HydrofluoricAcidItem`

Right-clicking the raw bottle (`use(Level, Player, InteractionHand)`, the plain-right-click shape
`DoseItem` already uses, not `useOn` — there is no block target here, the hazard is handling the
item itself) simulates the real moment of risk: opening, testing, or decanting it by hand. Before
C4 exists there is nothing else to do with the raw item, so this is the honest first "use" it ever
gets — and the lesson it teaches (this liquid has no safe manual handling protocol yet; wait for
real production tooling) is the same "look, don't touch" a real lab would teach a new hire around
unrated HF.

- Shrinks the held stack by one — the vial is spent on the mishap, the same `held.shrink(1)`
  `SodiumItem` already uses.
- Adds one item's real mass (§23) to `ModAttachments.CHEMICAL_BURN_DOSE`, a synced `Float`
  attachment mirroring `RADIATION_DOSE` exactly (same reason: the biomonitor/HUD needs to read it).
- Plays a quiet, unalarmed sound and a chat line that says the true, frightening thing: it does not
  hurt yet. No `CraftingTree`/`NoDeadEndsTest` change — this is an interaction no recipe can
  express, the same shape `SodiumItem`'s own water reaction already is, and `hydrofluoric_acid`'s
  real *productive* consumer is still C4, unaffected by this part.

Damage itself is **not** applied on the click. It is applied by a new
`AtmosphereEvents.applyChemicalBurn`, ticking every player exactly like `applyRadiation` does:
re-read the stored dose, decay it, classify severity, `hurt(...)` once a second at SEVERE/CRITICAL.
This is deliberate, not an implementation convenience: real systemic fluoride poisoning has a real
onset delay, and ticking it the same way radiation ticks means the biomonitor shows the ailment
appearing *before* the damage escalates — the instrument rule 7 requires, for free, from a shape
this codebase already trusts.

**Named cut, not filled (rule 8):** no antidote/treatment item ships in this part. Real emergency
medicine treats HF exposure with calcium gluconate; building that item now, before C4 gives players
a real reason to handle HF regularly, would be the exact "two genuinely new mechanisms in one part"
trap §0 already refused once at the Part C level. Natural recovery (§23) is the only way back to
NONE in this pass — a real, named "not yet," the same discipline §15.3 already used for HF's own
hazard before this part existed at all.

## 25. The instrument (rule 7)

Two channels, both already-established UI, no new client scope:

1. **The item's own tooltip** (`appendHoverText`, the `PetriDishItem`/`DoseItem` shape) states the
   real danger in the player's hand, before the click that starts it — read before it can kill,
   exactly rule 7's letter.
2. **`VitalsHud`, for free.** A new `Ailment.CHEMICAL_BURN` entry means the instant a contact event
   registers, the always-on ambient HUD shows it — the same "nothing new to build" precedent
   `RADIATION_SICKNESS` already set, and the same reasoning `GeigerCounterItem`'s own javadoc gives
   for why a plain readout satisfies rule 7 without a new payload or render layer.

`Ailment.CHEMICAL_BURN` joins `BodySystem.CIRCULATORY`/`BodyRegion.SYSTEMIC` — the same grouping
`RADIATION_SICKNESS` and `CARBON_MONOXIDE` already share, and for the same reason the enum's own
doc gives: this is a body burden travelling in the blood, not something felt at one place.

## 26. Test plan (rule 12)

| Variant | Covered |
|---|---|
| Zero dose | `Severity.NONE` |
| A dose just under each threshold | classifies one band below |
| A dose at/just over each threshold | classifies that band |
| One full item's real mass (`HfDigesterBlockEntity.MOL_PER_ITEM * FluoriteDigestion.HF_MOLAR_MASS`) | classifies `CRITICAL` — the real number, not a coincidence |
| `contact()` from zero, twice | adds, does not overwrite |
| `recover()` past zero | clamps at zero, never negative |
| `recover()` stepped 86400 s from exactly `MILD_AT_GRAMS` | lands at (approximately) zero — proves the doc's own "about a day" claim, not just the formula |
| Player-scenario (rule 11/13), through `HydrofluoricAcidItem.use` — the real door: a mock player holding two bottles uses one; the stack drops to one, the stored dose equals one item's real mass exactly, and that dose classifies `CRITICAL` |
| **Deliberately not covered (rule 14):** actual `hurt()`/damage landing on a real player — `hurtServer` needs a `ServerPlayer` the harness cannot join to the world (the same limit `Barotrauma`'s own entry in PLAN.md rule 14's table names). The damage *amount* is a literal already proven correct by precedent (`ModDamageTypes.RADIATION`'s own SEVERE/CRITICAL magnitudes, reused rather than invented); that the tick actually calls it at all is `PhysiologyWiringTest`'s job, automatically, the moment `applyChemicalBurn` exists and is called |

## 27. Reachability (rule 6) and item coverage

Unchanged from Part C1's own §19: `astronima:hydrofluoric_acid` stays in `NoDeadEndsTest.
USE_PENDING -> v0.7`, because this part's interaction is a hazard, not a productive recipe path —
exactly the same distinction `SodiumItem`'s own `TERMINAL` entry already draws between "consumed by
a real interaction" and "reachable through `CraftingTree`." C4's wafer-etching `Transformation` is
still the item's real, not-yet-built forward consumer. `CraftingTree`'s own JEI usage note for this
item is rewritten (both `en_us` and the hand-maintained `ru_ru`) to describe the real mechanism
this part just built rather than the "no mechanism yet" text Part C1 left behind — the one thing
that *does* go stale the moment this part ships.

## 28. Mutations to prove (rule 12)

- Change `ChemicalBurn.CRITICAL_AT_GRAMS` from `20.0` to `25.0` — the "one full item's own real
  mass classifies CRITICAL" test must fail, since 20.006 g would then fall in the `SEVERE` band
  instead. Confirmed: 1 of 9 tests failed, and it was exactly that one. Reverted.
- Remove `HydrofluoricAcidItem.use()`'s `held.shrink(1)` — the real door, through the same method a
  right-click calls. `scenario_hydrofluoric_acid_burns_skin_on_contact` must fail on "the item that
  touched skin survived." Confirmed against the real registry via `runGameTestServer`: failed with
  exactly that message. Reverted.

## 29. Phasing

Sim layer (`ChemicalBurn`) and its unit tests first. Then the damage type (`ModDamageTypes.
CHEMICAL_BURN` + its JSON + lang), the `Ailment` entry, the `ModAttachments` dose, the item
(`HydrofluoricAcidItem`, replacing the plain `Item` Part C1 registered), the `AtmosphereEvents`
wiring, the JEI usage-note rewrite, then the player-scenario gametest. Verified by `./gradlew
compileJava compileTestJava test`, `runData`, and `runGameTestServer` each run standalone (PLAN.md
rule 111). `runClient` remains the player's own check per rule 4 — specifically, that the tooltip
warning actually renders and the chat line actually appears — recorded in PLAYTEST.md.

---

# Part C3 — The cleanroom

Status: **building this session.** A tracked room-cleanliness quantity — genuinely new, no
existing analogue — plus a controller block that raises it through real HEPA filtration and real
positive pressure. C4 (circuit fabrication) is still not started and still depends on this part.

## 30. Scope, settled this session

§0's own one-line spec names three things at once: "a controller block (positive pressure + HEPA +
a bunny suit)". Rule 10's own decomposition discipline applies at this level too — a wearable
cleanroom garment would be a **third** genuinely new mechanism (this mod has no protective-garment
slot beyond the one EVA suit; `ModCuriosProvider` fixes exactly six named slots — `suit`, `tank`,
`cartridge`, `implant`, `boots`, `goggles` — none of them a plausible bunny-suit stand-in, confirmed
by grepping the whole codebase for any garment/coverall precedent and finding none). Stacking that
on top of "a room quantity" and "a controller" in one pass would be the exact two(-now-three)
-new-mechanisms trap §0 already refused once at the Part C level. **Cut, named honestly, the same
way C2 named its own missing antidote:** no wearable ships in this part. The controller's own real
HEPA + positive-pressure system is what earns the room its cleanliness; a personnel-shedding
penalty for entering ungloved/unsuited is a real, reasonable future extension once C4 gives players
an actual reason to work inside a certified room — not invented here to avoid looking incomplete.

**Where the number lives is also a deliberate, named choice, not an oversight.** `RoomState` today
holds only what a physical volume of gas and heat can honestly claim (`gases`, `temperatureK`) —
adding a fourth field there would mean it survives every rescan, and `Atmosphere.materialize()`
(the routine "something changed nearby, rebuild this room" path — see the class's own rule 16/19
war story about identical two-rooms-one-id bugs, all of them living exactly in this function) does
**not** carry anything forward automatically except gas (`inheritGas`, explicitly) and temperature
(carried by construction). Teaching that function to also inherit a brand-new quantity, correctly,
across every split/merge/partial-overlap case that story already found expensive to get right once,
is a second hard problem this part does not need to solve. **Cleanliness instead lives on
`CleanroomControllerBlockEntity` itself**, a plain persisted `double`, read fresh from the room
(`Atmosphere.readingNear`) every tick rather than stored on it — the same shape
`ScrubberBlockEntity.capacityLeftMol` already uses for its own quantity, and arguably the more
honest one anyway: a real cleanroom's certified class is only as good as its own currently-installed,
currently-calibrated particle counter, not a fact floating free in the air that survives the
counter being unplugged.

## 31. The real science

**Positive pressure.** A real cleanroom is built to run at a small positive pressure relative to
the corridor outside it, so that any leak at a door or seam pushes air *out* rather than drawing
unfiltered air *in*. Real specifications state this as a tiny differential (often on the order of
10-15 pascals, ≈0.01-0.015 kPa) — far below this simulation's own working resolution, where rooms
already sit at whole kilopascals and comparing two independently-scanned `RoomState`s across a
doorway has no existing precedent anywhere in this codebase (confirmed: grepping `RoomState`,
`Atmosphere`, `Barotrauma`, `SuitCondition` and `DecompressionModel` for a room-vs-room pressure
comparison turns up nothing — every existing use is either a single room's own before/after, or two
independently-read doubles combined only for a gauge fraction, never a boolean). Building that
comparison for the first time here, just to reach a 15-pascal target this sim cannot resolve
anyway, would be a second genuinely new predicate spent on a false precision. This design
substitutes an **absolute** threshold — the room's own pressure measurably above standard sea-level
atmosphere (`GasMixture.EARTH_PRESSURE_KPA = 101.325`) — as the observable, in-engine proxy for "a
blower is actively overpressurizing this room," named here as the simplification rule 8 asks for.

It is not merely convenient: the threshold is **self-verifying** for exactly the property real
positive pressure certifies. `Atmosphere.exchangeThroughLeaks` already equalizes pressure between a
room and anything beyond its leak cells every tick (`GasFlow.equalize`, `LEAK_CONDUCTANCE`) — so a
room with real cracks or an open door cannot hold pressure above ambient no matter how hard the
controller blows into it; the excess simply leaks away as fast as it arrives. Sustained overpressure
is therefore only achievable in a room that is *actually* well-sealed, which is precisely the real
fact a positive-pressure spec exists to guarantee. One number does the job two would otherwise need.

**HEPA filtration.** Real HEPA media captures ≥99.97% of particles at 0.3 μm (the "most
penetrating particle size" — smaller and larger particles are each caught more easily, by diffusion
and interception/impaction respectively) and has a finite dust-holding capacity before it needs
replacing. This sim tracks no literal particle count, so filtration is modelled the same way this
mod already models every other absorbent bed (`Scrubber`'s own LiOH cartridge): a real consumable
with a finite real-unit capacity, consumed by the volume of air actually pushed through it — here,
moles of air injected, the same molar convention every gas quantity in this mod already uses,
rather than an invented "cleanliness points" currency.

**Recovery time.** Industry cleanroom-design guidance commonly targets full recovery to a room's
certified class within roughly 15-20 minutes after a disturbance (a door cycle, a spill) — this
design's own `RISE_PER_SECOND` is sized so a full climb from 0 to 1 takes about 20 real minutes
under ideal (sealed, positively pressurized, fresh filter) conditions, a real industry figure rather
than a tuned one. A breach is real-world dramatically faster: studies of door-opening events show
significant particle-count excursions within tens of seconds. This design's `BREACH_DECAY_PER_SECOND`
wipes a full 1→0 in about 60 real seconds when the room is not even sealed — a real order of
magnitude, named as this design's own reasoned pick within it (the same "real practitioner's free
parameter" treatment §9.4 already gives `ZONE_LENGTH_FRACTION`). A sealed-but-unfiltered room (no
power, an exhausted filter, or simply switched off) does not hold its cleanliness forever either —
real sealed rooms slowly reacquire particulate load from settling and outgassing even without a
breach, much more slowly than an open door: `IDLE_DECAY_PER_SECOND` is sized for a full 1→0 drift
over about a real hour, an order of magnitude slower than the breach case and an order of magnitude
slower than the rise, the same three-tier honesty `GasToxicity`'s own acute-vs-accumulated split
already keeps for two different real timescales in one hazard family.

## 32. The mechanism

`sim/Cleanroom.java` — pure, Minecraft-free (rule 1):

```
POSITIVE_PRESSURE_MARGIN_KPA = 5.0      // real margin above standard atmosphere (§31)
TARGET_PRESSURE_KPA = GasMixture.EARTH_PRESSURE_KPA + POSITIVE_PRESSURE_MARGIN_KPA  // ~106.3 kPa

RISE_PER_SECOND          = 1 / (20 * 60)   // 0->1 in ~20 real minutes, sealed + pressurized
BREACH_DECAY_PER_SECOND  = 1 / 60          // 1->0 in ~60 real seconds, not sealed at all
IDLE_DECAY_PER_SECOND    = 1 / 3600        // 1->0 in ~1 real hour, sealed but not pressurized

HEPA_CAPACITY_MOL      = 500.0   // designer's choice, this mod's own molar convention (§9.4-style)
AIR_INJECTION_MOL_PER_S = 0.5    // the blower's real throughput
SWAP_THRESHOLD_MOL      = 25.0   // 5% of capacity, the same "well before mathematically zero"
                                  // reasoning Scrubber.SWAP_THRESHOLD_MOL already uses
```

`isPositivelyPressurized(roomPressureKPa)` — the one new predicate §31 describes, defined exactly
once (rule 16/46/96) so a future Jade tooltip or the field indicator asks the same question the
controller itself does, never a second copy. `stepCleanliness(cleanliness, sealed, pressurized,
dtSeconds)` picks one of the three real rates above and steps, clamped 0..1 — the three-branch
shape §31's own three real timescales require. `chargeFraction`/`needsSwap` mirror `Scrubber`'s own
two gauge/maintenance helpers exactly, same reasoning: the gauge and the machine must read one
number, never two independently-tuned ones (`design/indicators.md` §0).

`GasMixture.earthAirMoles(totalMol)` — a small, real refactor of the existing `earthAir(volumeM3,
pressureKPa, temperatureK)` factory (which now simply calls it), so the controller's own blower
injects the *same* real 21/79 O2/N2 split every other earth-air source in this mod already uses,
rather than re-typing the ratio a second time (rule 16).

## 33. The block: `CleanroomControllerBlock`/`CleanroomControllerBlockEntity`

Mirrors `ScrubberBlock`/`ScrubberBlockEntity` exactly in shape — a `ReadableBlockEntity`, no menu,
a field indicator (rule 9) plus a right-click-to-load interaction, `serverTick` gated to
`Atmosphere.TICK_INTERVAL` — because a cleanroom controller *is* a room-effect utility block in
exactly that family, not a batch `ProcessingBlockEntity`. Real power, unlike the scrubber's passive
chemistry: moving air against a pressure gradient is real mechanical work, so the controller draws
`HeatBalance.WORKED_MACHINE_W` through `CableNetworks`/`PowerRun` the same way
`DeconStationBlockEntity.drawLampPower` already does — power buys rate, never a free reaction, the
same rule every active machine in this mod already keeps.

**Each tick** (`Atmosphere.get(level).readingNear(pos)` — the same method `AtmosphereEvents`
already uses for a player, now reused for a block, rather than a second lookup path):

1. No room, or the room is open to space → nothing to do; cleanliness cannot rise or fall from a
   volume that cannot hold air at all (the same honest "holds" shape the Downs cell's own
   `BACKPRESSURE` gate already uses).
2. Room sealed and below `TARGET_PRESSURE_KPA` and the filter has capacity → draw power; whatever
   fraction it actually got, inject that fraction of `AIR_INJECTION_MOL_PER_S` real earth-air moles
   (`GasMixture.earthAirMoles`, §32) into the room and consume the identical molar amount from the
   filter — the same "the load removed and the capacity consumed must be the same number"
   discipline `ScrubberBlockEntity.serverTick` already keeps between `absorbed` and
   `capacityLeftMol`.
3. `stepCleanliness` picks the real rate: rising (sealed + at/above target pressure), draining slow
   (sealed, below target — an idle or exhausted controller), or draining fast (not sealed at all).

**The self-regulating leak lesson (found designing this, not tuned in afterward):** a room with any
real leak conductance to a neighbour will keep needing injection every tick to stay above
`TARGET_PRESSURE_KPA`, continuously spending filter capacity to stand still — while a genuinely
sealed room reaches the target once and then only needs the odd top-up. A player burning through
HEPA filters far faster than expected is not shown a diagnosis; they are shown the real, honest
consequence of a real leak, exactly the "the diagnosis and the damage can never disagree" standard
every other hazard in this mod already keeps (§4).

**The filter cartridge, `astronima:hepa_filter`.** Unlike `astronima:lithium_hydroxide_cartridge`
(which is genuinely shared — suit helmet scrubbing *and* the room scrubber, and therefore needs a
real durability value tracking partial use across both), this item has exactly one job: fed whole
into the controller and immediately consumed, tracked from that instant on as the controller's own
`capacityLeftMol` double. It never exists half-used in an inventory, so it needs no `durability()`
component at all — a plain item, simpler than its closest cousin because it genuinely does less,
not because something was skipped.

## 34. The instrument (rule 7)

The field indicator, `PlumbingReadings.cleanroom(cleanlinessFraction, chargeFraction)` — same
family as `PlumbingReadings.scrubber`/`condenser`, one `BlockReadings.of` case added. The bar's own
fraction is cleanliness (the number the player actually came to read); the label and band fold in
filter health exactly the way `scrubber()`'s own label already folds "% absorbent" into one string
— a filter at/below `SWAP_THRESHOLD_MOL` forces `Reading.Band.CRITICAL` regardless of how clean the
room currently reads, because a clean room about to lose its only means of staying clean is not
nominal. Same delivery pipeline as every other gauge in the mod (`ReadableBlockEntity.setChanged`
→ `refreshReading` → synced `published` field → crosshair readout) — nothing new to build there.

## 35. Test plan (rule 12)

| Variant | Covered |
|---|---|
| `isPositivelyPressurized` just under / at `TARGET_PRESSURE_KPA` | false / true |
| `stepCleanliness`, sealed + pressurized | rises at `RISE_PER_SECOND` |
| `stepCleanliness`, sealed, not pressurized | falls at the slower `IDLE_DECAY_PER_SECOND` |
| `stepCleanliness`, not sealed | falls at the faster `BREACH_DECAY_PER_SECOND` |
| `stepCleanliness` clamps | never exceeds 1, never drops below 0 |
| `chargeFraction`/`needsSwap` | mirror `Scrubber`'s own thresholds at the new capacity |
| `GasMixture.earthAirMoles` | 21/79 split of the real total, matching `earthAir`'s own composition exactly (a shared-refactor regression check) |
| `CleanroomControllerBlockEntity`, no room touching it | does not run, does not throw |
| `CleanroomControllerBlockEntity`, sealed room, fresh filter, no power | cleanliness drains at the idle rate, filter untouched (no power, no injection) |
| `CleanroomControllerBlockEntity`, sealed room, fresh filter, powered | room pressure rises, filter capacity drops by the same real amount injected, cleanliness eventually crosses into "rising" |
| `CleanroomControllerBlockEntity`, filter exhausted | cannot inject even with power; cleanliness behaves as unfiltered |
| Player-scenario (rule 11/13): build a small sealed room, place a controller with a fresh filter
  and real power, run it forward, and read a real, rising cleanliness plus real depleted filter
  capacity off the block entity — the same door `serverTick` already is |
| **Deliberately not covered:** a genuine room-vs-corridor pressure differential (§31 names why:
  no such comparison exists anywhere in this codebase and this design substitutes a real,
  self-verifying absolute threshold instead) |

## 36. Reachability (rule 6) and item coverage

- `astronima:cleanroom_controller`: `CraftingTree.Shaped` — hull plate frame, iron-ingot blower,
  a `circuit_plate` control core (the same three-part-family shape `zone_refiner`/`scrubber`
  already use), joining `NoDeadEndsTest.TERMINAL` as a machine, placed.
- `astronima:hepa_filter`: `CraftingTree.Shapeless` from real, already-reachable parts (mineral
  salts for the filter medium, the same flavour `lithium_hydroxide_cartridge`'s own recipe already
  gives its medium, plus string for the mesh). `NoDeadEndsTest.TERMINAL`: consumed whole by the
  controller, an interaction no recipe can express, the same shape `SodiumItem`'s own entry and
  `HydrofluoricAcidItem`'s own C2 entry already are.
- JEI: `MachinePages`/usage-note entries for both new ids, following the same discipline rule 20's
  own update already enforces mechanically (`JeiCoverageTest`) — an item or block shipped without
  one fails an ordinary build.
- No change to `astronima:hydrofluoric_acid`'s own bookkeeping: this part builds the room quality
  C4 will eventually certify against, not a new consumer of HF itself.

## 37. Mutations to prove (rule 12)

- Change `Cleanroom.TARGET_PRESSURE_KPA`'s margin from `5.0` to a negative number so standard
  atmosphere alone already satisfies it — `isPositivelyPressurized` must go green for ordinary
  ambient air, and the "does not rise without real injection" scenario must fail.
- Remove `CleanroomControllerBlockEntity.serverTick`'s own `capacityLeftMol -= injected` line — the
  real door: the filter gauge must report full capacity forever regardless of how much air the
  controller has actually pushed, and the player-scenario assertion on depleted filter capacity
  must fail.

## 38. Phasing

Sim layer (`Cleanroom`, plus the small `GasMixture.earthAirMoles` refactor) and its unit tests
first. Then the block/block entity/item (no menu — a field indicator and a right-click load,
mirroring `ScrubberBlock` exactly), the field indicator (`PlumbingReadings.cleanroom` +
`BlockReadings.of`), every datagen/reachability/lang site, then the player-scenario gametest.
Verified by `./gradlew compileJava compileTestJava test`, `runData`, and `runGameTestServer` each
run standalone (PLAN.md rule 111). `runClient` remains the player's own check per rule 4 —
specifically that the gauge actually renders and the right-click load actually feels like loading
something — recorded in PLAYTEST.md.

---

# Part C4 — Circuit fabrication

Status: **building this session.** The last piece of v0.7: a real machine gated on both C2 and C3
at once, closing the debt `wafer_silicon` and `hydrofluoric_acid` have each carried since Parts B
and C1. No new hazard, no new room quantity — every mechanism this part needs already exists;
what it builds is the machine that puts them to real use together.

## 39. Scope, and where PLAN's own one-liner needed correcting

§0's original phrase was *"using C2's own hazard model to make skipping the suit a real mistake
rather than a formality"* — written before C2 existed. C2 itself already settled the real
question that sentence was reaching for: no suit helps against this hazard at all
(`ChemicalBurn`/`HydrofluoricAcidItem` take no suit parameter, on purpose — §23). There is no
"skip the suit" branch left to gate, because C2 never gave the suit a role to skip. Re-deriving a
suit check here to satisfy the old sentence literally would mean contradicting a decision this
design doc already made and tested.

The real, honest tie-in is narrower and still real: **most actual HF injuries in real fabs happen
at manual dispensing, not inside sealed process equipment** — exactly the shape C1's own digester
already models safely (fluorite and acid load and react with no player contact at all). This part
reuses that same real distinction rather than inventing a new one: wafer_silicon loads normally
(a solid, no special hazard, hopper-safe); the HF this machine needs is **hand-loaded only, every
time**, and hand-loading it is the same real contact event `HydrofluoricAcidItem#use` already
models (§24) — not a new mechanism, the *same* one, called from a second real door.

**No new item beyond the real output and its real byproduct.** No antidote, no PPE upgrade, no
new hazard tier — everything this part is allowed to lean on already exists (rules 8/16).

## 40. The real chemistry

Real wafers exposed to air grow a native oxide skin (SiO2) — this mod's own `wafer_silicon`
represents a wafer already carrying it, the same honest "the background chemistry is not
separately modelled" restraint §1.3 already took for sodium's own ambient hazard. Photolithography
patterns a mask onto that oxide; a wet etch then strips the oxide in the exposed pattern, opening
a window down to bare silicon where a real circuit's features get built. The real reaction, in
excess aqueous HF — the wet-etch-bath case this machine actually is, not a dry/vapor process:

```
SiO2 (s)  +  6 HF (aq)  ->  H2SiF6 (aq)  +  2 H2O (l)
```

Real, industrial, still the basis of wet oxide etching today. Molar masses: SiO2 = 60.08 g/mol
(a new real fact, this class's own to own); HF = 20.006 g/mol — not redeclared, reused directly
from `FluoriteDigestion.HF_MOLAR_MASS` (rule 16). Real 1:6:1 CaF2-shaped stoichiometry (here
SiO2:HF:H2SiF6, plus 2 H2O this design does not track — the same "not every real product needs an
item" restraint §4/§19 already take for NaOH and gypsum's own unmodelled siblings).

No enthalpy is claimed here, unlike C1's own digester: this design does not have confident real
formation-enthalpy data for H2SiF6(aq) to compute one honestly, and rule 2 (verify, never guess)
applies to citations as much as to APIs. The real reason this machine draws power instead of
reacting for free is process control, not heat: real photolithography/wet-etch needs precise,
repeatable timing, agitation and bath temperature — a real requirement this design can state
honestly without a fabricated number attached to it.

## 41. The cleanroom gate

Real wafer fabs run wet-etch benches inside certified clean space because airborne particulates
land on an open bath and ruin the pattern. This machine's own `hasFeed()` requires an adjacent
`CleanroomControllerBlockEntity` (one of its own six neighbours — the same direct-touch shape
`Scrubber`/`TroiliteRoaster` already use for a room, applied here to a specific device rather than
inventing multi-device binding (rule 17) for what is, in the fiction, one integrated bench: a real
laminar-flow etch bench built into its own local air handling, not scattered across a big room)
whose own `cleanliness() >= ETCH_MIN_CLEANLINESS`. `ETCH_MIN_CLEANLINESS = 0.9` is this design's
own reasoned pick (§9.4-style: a real practitioner's free parameter, not a measured constant) —
"clean enough for real photolithography," deliberately demanding, since C3's own controller was
sized so reaching it takes real, uninterrupted time (§31).

A machine with feed loaded but a room that is not clean enough **holds**, the same honest gate
every other feed-complete-but-blocked machine in this mod already uses (the Downs cell's own
`BACKPRESSURE`) — and the panel says which of the two real gates (feed, or cleanliness) is the one
currently failing (§43), so a stalled etch station is diagnosable rather than a silent "nothing
happens."

## 42. The machine

One new `ProcessingMenu.Kind`, `ETCH_STATION` — the mod's third `twoFeedsTwoProducts` kind
(joining `IRON_SMELTER`/`HF_DIGESTER`), reusing that exact shape rather than inventing a new
2-feed/1-product slot layout the UI has never drawn (`ProcessingUi.addMachineSlots` hard-codes
`IRON_SMELTER`/`HF_DIGESTER` into its own two-feed/two-product layout; a genuinely new slot shape
would mean new UI code for a machine that already has a real second output to report). The real
byproduct earns its own slot honestly rather than being invented to fit the shape:

```
sim/chem/WaferEtching.java        — pure etch stoichiometry + the cleanliness gate constant
block/EtchStationBlock.java       — mirrors HfDigesterBlock, plus the hand-load HF interception
block/entity/EtchStationBlockEntity.java — mirrors HfDigesterBlockEntity's two-mandatory-feed shape
```

`WAFER_MOL_PER_CHARGE = 1.0` (one wafer, the natural unit — this mod's own new convention for
`wafer_silicon`, nothing prior to conflict with). `HF_PER_CHARGE = 6` whole items, the real 1:6
ratio. One full charge: 1 wafer + 6 HF -> 1 `astronima:etched_die` + 1
`astronima:fluorosilicic_acid`, both counted at the same `MOL_PER_ITEM = 1.0` convention every
sibling machine's own output already uses.

**The HF slot cannot be filled any other way.** `ProcessingMenu.feedAccepts(ETCH_STATION,
SLOT_HF, stack)` returns `false` unconditionally — not "false until hand-loaded", *always* false
for slot-driven placement, hopper included. The only door into that slot is
`EtchStationBlock#useItemOn`, which calls the exact same `ChemicalBurn.contact` (§23) a reckless
bare-handed use of the raw bottle would, then moves the *whole* held stack into the slot — a real,
productive transfer this time, not a mishap, but the same real contact every time, whether or not
anything is accomplished with it. This is the honest fact §39 names: handling concentrated HF is
never free, useful or not.

`astronima:wafer_silicon` loads through the ordinary `SLOT_WAFER` feed slot exactly like every
other machine's solid feed — no special interaction, hopper-safe, because a solid wafer in a
cassette is not the real risk a liquid transfer is.

## 43. The instrument (rule 7/9)

Two real numbers, both otherwise invisible, both already-synced channels reused rather than new
plumbing: `DATA_REAGENT_A` (already carries a fraction for six sibling machines) now also carries
`EtchStationBlockEntity.nearbyCleanlinessFraction()`, drawn as one panel row — `drawReagentBar`,
the same bar `drawPolymerizerReadouts` already uses — so a stalled station tells a player *which*
gate is failing (feed vs. cleanliness) rather than just "not working." No new HUD, no new render
path: the exact "reuse the pipeline" discipline `design/halogens.md` §25/§34 already established
for C2 and C3's own instruments, applied a third time.

## 44. Test plan (rule 12)

| Variant | Covered |
|---|---|
| `WaferEtching` stoichiometry at a full charge | real 1:6:1 SiO2:HF:H2SiF6 ratio |
| A spent/zero feed | yields nothing, never negative |
| `WaferEtching.readyRoom` just under / at `ETCH_MIN_CLEANLINESS` | not ready / ready |
| `EtchStationBlockEntity` with only a wafer, no HF | does not run |
| `EtchStationBlockEntity` with both feeds, no adjacent controller | does not run |
| `EtchStationBlockEntity` with both feeds, an adjacent controller below the cleanliness gate | holds |
| `EtchStationBlockEntity` with both feeds and a certified-clean adjacent controller | consumes exactly 1 wafer + 6 HF, produces exactly 1 etched die + 1 fluorosilicic acid |
| `ProcessingMenu.feedAccepts(ETCH_STATION, SLOT_HF, stack)` | always false, any stack — the real door is closed structurally, not by a runtime check that could be bypassed |
| Player-scenario (rule 11/13), through `EtchStationBlock#useItemOn` — the real door: hand-loading HF registers the exact real contact dose (§23/§24) *and* the item lands in the slot; loading a wafer through the ordinary slot needs no such event |
| **Deliberately not covered:** the machine actually finishing a batch inside a *genuinely* clean room built end-to-end in the harness — building both a sealed room and a controller that has run long enough to certify it inside one gametest's own tick budget is what §35's own cleanroom scenario already proves standalone; this scenario instead sets the block entity's own cleanliness directly to prove the gate's own logic, the same "assert the gate, not re-prove the whole chain twice" discipline `HfDigesterBlockEntity`'s own scenario already takes for the acid plant behind it |

## 45. Reachability (rule 6) and item coverage

- `astronima:etch_station`: `CraftingTree.Shaped` — hull plate, circuit plate, precision
  bearing (the same real-part family `rtg`/`cryo_cooler` already draw on for precision equipment),
  joining `NoDeadEndsTest.TERMINAL` as a machine, placed.
- `astronima:etched_die`: `CraftingTree.Transformation("astronima:etched_die",
  "astronima:wafer_silicon")` — a real machine step. `NoDeadEndsTest.USE_PENDING` gains
  `astronima:etched_die -> v0.81`, taking over the "honest not yet" `wafer_silicon`'s own entry
  carried since Part B — v0.81's smart visor and v0.82's SCADA are its real, not-yet-built
  consumers.
- `astronima:wafer_silicon` **leaves** `USE_PENDING`: it now has the real productive consumer
  that entry always named as pending.
- `astronima:hydrofluoric_acid` **moves from `USE_PENDING` to `TERMINAL`**: it now has a real
  productive consumer (this machine), but `Transformation` can only name one parent per result
  and `etched_die`'s own entry already names `wafer_silicon` — HF's own consumption here is the
  same "second reagent, not separately expressible" shape `astronima:sulfuric_acid`'s own entry
  already carries next to the HF digester itself.
- `astronima:fluorosilicic_acid`: `CraftingTree.Transformation("astronima:fluorosilicic_acid",
  "astronima:wafer_silicon")`, joining `TERMINAL` — a real byproduct with no consumer this mod
  models, the same honest "not yet" `astronima:gypsum`'s own entry already carries next to it.
- JEI: `MachinePages.ETCH_STATION`, `ProcessingRecipe::etchStation` — two real inputs (wafer,
  6 HF), two real outputs (die, fluorosilicic acid), checked the same way
  `astronima:jei_machine_transformations_are_visible` already checks the HF digester. **Found
  and fixed in passing:** `ProcessingRecipe::hfDigester`'s own JEI page still said HF's contact
  hazard "needs a mechanism this mod does not have yet" — true when Part C1 wrote it, false since
  Part C2 shipped, and the one place that description had not been updated (`CraftingTree`'s own
  usage note for the same item *was* updated in Part C2 — this JEI recipe-page description is a
  second, independent copy of the same fact, exactly the rule 16/46 shape this whole file keeps
  warning about).

## 46. Mutations to prove (rule 12)

- Change `WaferEtching.HF_PER_WAFER` from `6.0` to `4.0` — the real-ratio test must fail, since the
  real 1:6 SiO2:HF stoichiometry it asserts would be wrong.
- Remove `EtchStationBlockEntity.finishBatch()`'s wafer `shrink(1)` — the real door, through
  `serverTick()`/`finishBatch()`. The player-scenario gametest must fail on "the wafer feed
  survived a finished batch untouched."

## 47. Phasing

Sim layer (`WaferEtching`) and its unit tests first. Then the block/block entity/menu wiring
(`ProcessingMenu.Kind`, `MachineKind`, `MachineBody`'s per-kind switches, `PanelLayout`) — the
mod's third `twoFeedsTwoProducts` machine, so every one of those sites already has two existing
answers to extend rather than a first one to invent. Then the hand-load interception on
`EtchStationBlock`, the JEI page, every datagen/reachability/lang site (including the two moves
out of `USE_PENDING` and the one move into `TERMINAL`), then the player-scenario gametest.
Verified by `./gradlew compileJava compileTestJava test`, `runData`, and `runGameTestServer` each
run standalone (PLAN.md rule 111). `runClient` remains the player's own check per rule 4 —
specifically that hand-loading HF here feels exactly as alarming as it does raw, and that the
cleanliness row on the panel actually tells you why a stalled station is stalled — recorded in
PLAYTEST.md.

This closes v0.7 end to end: Parts A/B/C1-C4 all built and gated, and every debt each part handed
forward (silicon → wafer_silicon → etched_die; HF → its own real hazard → its own real productive
use) resolved by the part named to resolve it.
