# System Design — Hydroponics & Algae (v0.75 Part A)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose into leaf plans before code
> (rule 10). Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Name every simplification (rule 8).

Status: **A1 (algae bioreactor) and A2 (the lit greenhouse crop) are both built and gated,**
verified end to end via `scenario_algae_bioreactor_makes_real_food_and_oxygen_from_real_co2` and
`scenario_hydroponic_crop_grows_from_real_sunlight_co2_and_water_vapour`. Checked against the real
source tree, not memory, on 2026-09-17.

## 0. Why two parts, not one

[design/bioregeneration.md](bioregeneration.md) §1 already refused treating "hydroponics" as one
leaf just because `PLAN.md`'s own roadmap wrote it as one bullet, and named the expected split:
"the growing mechanic itself" and "algae as the lower-tier alternative." Real research this
session (not assumed) confirms they are genuinely different real mechanisms, not two skins on one:

- **Algae (Chlorella vulgaris, Spirulina platensis) bioreactors are real, flown hardware** — ESA's
  PBR@LSR experiment on the ISS and NASA's own MELiSSA project both run gas-lift photobioreactors
  under **LED illumination**, not sunlight, specifically because they do not need it: real algae
  reach useful photosynthetic yield under artificial light intensities a vascular crop would starve
  under. That is the real "lower light requirement" bioregeneration.md's own §1 named. (Sources:
  [ScienceAlert on PBR@LSR](https://www.sciencealert.com/the-iss-has-an-algae-bioreactor-that-will-generate-both-food-and-oxygen-on-board),
  [Frontiers, Chlorella vulgaris PBR for a Moon base](https://www.frontiersin.org/journals/astronomy-and-space-sciences/articles/10.3389/fspas.2021.700579/full).)
- **A lit crop greenhouse is a different real mechanism** — real, continuous gas exchange scaled
  by real light is the algae reactor's whole story; a vascular crop additionally needs real growth
  stages over real time, a real harvest event, and (being this mod's first-ever food item) a real
  answer to what happens to vanilla hunger. NASA's own Veggie/Veg-05 ISS experiments *also* use
  LED, not sunlight (ISS's orbital lighting is unusable for continuous natural growth) — but this
  mod's own asteroid is a real, slowly-rotating body with a real day/night cycle already modelled,
  and its own fiction already commits surface structures to needing real sky exposure (the solar
  retort, the solar array, and Part C's own "surface greenhouses survive flare season" line in
  `design/bioregeneration.md` §3). A surface greenhouse reading real sunlight is the honest choice
  *for this mod*, not a copy of the ISS's own engineering compromise. (Source: [NASA Veggie / Veg-05](https://science.nasa.gov/biological-physical/investigations/veg-05-rjtim/).)

That real difference — indoor/powered vs. surface/sky-gated — is also the real gameplay
difference PLAN.md's own tier logic wants: algae can run in a buried habitat the day it is built;
a greenhouse is a surface commitment with the flare-season exposure that implies. Building A1 first
answers "can the loop close" (real O2, real CO2 sink, this mod's first real food) without the
placement/blockstate/harvest-interaction surface A2 alone would add.

## 1. Part A1 — Algae bioreactor (leaf design; the part being built now)

### 1.1 The real chemistry

Real photosynthesis, unchanged by the organism: **6 CO2 + 6 H2O + light → C6H12O6 + 6 O2** — a
1:1:1:6 molar ratio between CO2 consumed and O2 released once the light and water requirements are
met, real and balanced. The mod's own room-gas API already reads and writes exactly the two gases
this needs: `RoomState.gases().get(Gas.CARBON_DIOXIDE)`, `.removeGas(Gas.CARBON_DIOXIDE, mol)`,
`.addGasAt(Gas.OXYGEN, mol, tempK)` (verified against `sim/Gas.java`, `sim/RoomState.java`,
`sim/GasMixture.java` this session) — the same calls `SabatierReactorBlockEntity` and
`WaterElectrolyzerBlockEntity` already make for their own room gases.

**Light is real electrical power, not sky exposure — named here as the one real choice this leaf
turns on.** A real photobioreactor's LED panel is exactly the load `ProcessingBlockEntity`'s own
`canRunWithoutPower()` doctrine was written for: *"nobody can hand-crank electron transfer across a
membrane"* is `WaterElectrolyzerBlockEntity`'s own real reasoning for returning `false`, and nobody
can hand-crank a grow light either — nothing about photosynthesis has a manual-labour equivalent.
The bioreactor returns `canRunWithoutPower() = false` for the same real reason, reusing the
mechanism rather than inventing a second one.

**Water is a bottled feed, not a modelled fluid.** `design/water-plumbing.md` §2's own finding,
reconfirmed this session: *"this mod does not model liquid volumes at all (no `FluidStack`)."*
Water already moves as a discrete item everywhere else in the mod, and
`WaterElectrolyzerBlockEntity.isWaterBottle(ItemStack)` is the exact, already-shipped predicate
(`stack.is(Items.POTION)` + `POTION_CONTENTS.is(Potions.WATER)`) this reactor's own feed slot
reuses rather than re-deriving.

### 1.2 The single machine, one real gate

Rule 8's single verb: **power**, in the specific sense above — not a dial, a hard requirement, the
same binary "electricity or nothing" shape the water electrolyzer already has (design's own
history already tried and removed player dials from three other machines;
`design/carbon-fiber.md` §2 names that precedent — this leaf never adds one to begin with).

```
water bottle (feed) + room CO2 (reagent, real, spent) --[Algae Bioreactor, powered]-->
    room O2 (real, 1:1 with CO2 spent) + algae_biomass (real food, this mod's first)
```

One new block, `AlgaeBioreactorBlockEntity`, two item slots (feed water bottle, product biomass) —
the same plain shape `TroiliteRoasterBlockEntity`/`SabatierReactorBlockEntity` already use, no new
UI geometry.

**Real yield, not an arbitrary constant.** One water bottle (a real, fixed volume the game already
gives every bottle) is the batch's own real water charge; CO2 drawn from the room is capped by
what a batch actually needs at the 1:1:1:6 ratio, exactly the same "hard reagent limit" shape
`SabatierReactorBlockEntity`'s own `NO_FEEDSTOCK_GAS` stall already uses for its own two-reagent
gate — starved of either water or CO2, the batch holds rather than running on a shortfall.

### 1.3 Real food — named, not deferred

`algae_biomass` is this mod's first-ever edible item. Checked this session: **no `FoodProperties`
exists anywhere in this codebase today** — hunger is untouched vanilla, read only once
(`physio/Infections.java`'s own immunity input). `design/bioregeneration.md` §2 (Part B) says
macronutrients "need Part A's own real grown food to have a reason to exist" — that only holds if
Part A actually ships real, edible food rather than deferring it, so `algae_biomass` gets a real
vanilla `FoodProperties` now: real Chlorella/Spirulina are already human dietary staples today,
>60% protein by mass and cited as up to ~30% of an astronaut's real daily intake in MELiSSA/PBR@LSR
literature — genuinely nutrient-dense, not a full meal's bulk. **Named simplification:** Minecraft's
`FoodProperties` is one integer (nutrition) and one float (saturation), nowhere near real
macronutrient tracking — this is deliberately a supplement-sized restoration (more saturating per
hunger point than a plain vegetable, smaller in total hunger than a cooked meal), the honest
approximation available before Part B's own real macronutrient model exists, not a claim to be one.

### 1.4 Closing the dead end

`algae_biomass` is consumed by eating it — a real, direct vanilla use, not a `USE_PENDING` debt.
`AlgaeBioreactorBlockEntity`'s own recipe: a `Shaped` machine recipe (hull_plate/metal_billet/
salvaged_circuit, a genuinely distinct grid from every sibling in that family — checked against
`CraftingTree.java`'s full existing set, same discipline `design/carbon-fiber.md` §2 already used
for the Graphitizer's own ring pattern).

### 1.5 Leaf breakdown (rule 10)

#### A1a · `sim/chem/Photosynthesis.java` — the real chemistry, Minecraft-free

| | |
|---|---|
| **Does what** | Given a water charge and available room CO2, says how much CO2 is consumed, O2 released, and biomass made this batch — real 1:1:1:6 stoichiometry, hard-capped by whichever of water or CO2 runs out first |
| **Real science** | 6 CO2 + 6 H2O + light → C6H12O6 + 6 O2, real and balanced — §1.1 |
| **Fails how** | N/A at this layer — the block entity's own `workState()` reports the stall; this is pure arithmetic |
| **Proven how** | Unit test: a matched batch consumes real 1:1 CO2:O2; a CO2-starved batch is capped by what the room actually has; a water-starved batch (charge already spent) makes nothing |

#### A1b · `AlgaeBioreactorBlockEntity` (`extends ProcessingBlockEntity`)

| | |
|---|---|
| **Does what** | Consumes a water-bottle feed and the room's own CO2 at real stoichiometry; requires real electrical power to run at all; vents real O2 into the room and yields `algae_biomass` |
| **Player does what** | Feeds it water bottles, wires it to power, builds (or does not need to build) anywhere — no sky access required, unlike a greenhouse |
| **Player sees what** | Per rule 9: fed/not, powered/not, and which reagent (water or CO2) is short, the same stall vocabulary `SabatierReactorBlockEntity`'s own two-reagent gate already established |
| **Fails how** | No power: held, same as the water electrolyzer's own real "no idle equivalent." No CO2 in the room: held, real remedy is breathing in the room or piping some in. Water bottle consumed at batch completion, same as `WaterElectrolyzerBlockEntity` |
| **Proven how** | Gametest: a powered reactor with a real water bottle and real room CO2 yields algae biomass and real O2 in the room; an unpowered one holds; a CO2-starved one holds |

## 2. A1 test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | powered/unpowered; water bottle present/absent; room CO2 ample/scarce/none; product slot full/free |
| **Player behaviours** | wire it to power, feed a water bottle, breathe in the room (ambient CO2 is enough); starve it of power; starve it of CO2 by sealing it in a scrubbed room |
| **World events** | the room's CO2 rising as the player breathes while a batch runs; power cut mid-batch |
| **Expected** | a powered, fed, CO2-ample reactor yields algae biomass and real O2 in the room, CO2 down by the same real molar amount; unpowered holds, feed intact; CO2-starved holds, feed intact |

**The row that matters most:** *real O2 out is exactly what real CO2 went in, 1:1* — without it,
this is a black box that makes food from nothing, not the loop bioregeneration.md's own §0 called
"every loop closes." **The second:** *no power means no photosynthesis at all, not a slow trickle*
— proves the "nobody hand-cranks a grow light" claim in §1.1 is a real gate, not a decoration.

**Mutations planned:**

| Mutation | Should go red |
|---|---|
| Let the reactor run without power | the row asserting an unpowered reactor holds |
| Decouple the O2 output from the real CO2 consumed (e.g. a fixed yield) | the row asserting O2 released equals CO2 spent, 1:1 |
| Drop the CO2 room-reagent check | the row asserting a CO2-starved room holds rather than running on nothing |
| Skip shrinking the water bottle on a finished batch | the row asserting the feed is consumed |

## 3. A1 deliberate simplifications, named (rule 8)

- **`algae_biomass`'s `FoodProperties` is a supplement-sized approximation**, not a real
  macronutrient model — named in §1.3, the honest placeholder Part B's own real model will replace.
- **One water bottle is treated as the batch's whole real water charge**, with no attempt to model
  the real litres a photobioreactor of any particular size would actually hold — the same
  per-item-charge abstraction every other batch machine in this mod already uses (a crushed-ore
  charge, a chlorate charge, and so on).
- **Real photosynthetic efficiency (how much incoming electrical/light energy converts) is not
  modelled** — the batch's real limits are water and CO2 only, not a third, energy-efficiency axis,
  the same "difference no player could act on differently" cut used throughout
  `design/carbon-fiber.md`.

## 4. Part A2 — the lit greenhouse crop (leaf design; the part being built now)

### 4.1 The real crop, and why not vanilla `CropBlock`

**Checked this session, not assumed:** vanilla `CropBlock` (`net/minecraft/world/level/block/CropBlock.java`)
gates growth on `level.getRawBrightness(pos, 0) >= 9` (any block light — torches count, not real
sunlight) and `getGrowthSpeed` reads `FarmlandBlock.MOISTURE` and neighbouring
`BlockTags.GROWS_CROPS` — real vanilla farmland, tilled soil and hydration none of which exist in
this mod's own world (no vanilla farming, by design). Extending it and overriding every one of
those methods to bypass farmland would not be reuse, it would be inheriting a name and replacing
the whole body — exactly the "looks like reuse, is actually a rewrite wearing vanilla's coat" rule
8 refuses. `block/MoldBlock.java` is the real precedent instead: a from-scratch `Block` (not a
`CropBlock`), a real `AGE` state property, growth paced by `randomTick` against this mod's own real
room conditions rather than vanilla's. A2 follows that shape, reusing `BlockStateProperties.AGE_3`
(the same four-stage property Mold already uses) rather than vanilla's own farmland-coupled
seven-stage `AGE_7`.

**The real crop:** NASA's own Veg-01/Veg-03/Veg-05 ISS experiments grow 'Outredgeous' red romaine
lettuce, real and specifically documented, harvested by removing individual mature leaves at
intervals while the plant keeps producing rather than a one-shot destroy-and-replant — a real,
citable "pick-and-eat" harvest, genuinely different from vanilla wheat's. (Source:
[NASA Veg-05](https://science.nasa.gov/biological-physical/investigations/veg-05-rjtim/): *"several
mature leaves were removed from plants at weekly intervals."*)

### 4.2 The single mechanism: three real conditions, one shared verb

Rule 8's single verb: **real photosynthesis, staged** — the same 6 CO2 + 6 H2O + light → C6H12O6 +
6 O2 equation A1 already uses (§1.1), now paced by `randomTick` against three real room/placement
conditions instead of a powered batch:

| Condition | Real check | Missing it |
|---|---|---|
| Light | `SkyExposure.sunlightAt(level, pos) > 0` — the same real sky-scan/day-night value the solar retort already reads | held, no loss (kept gentle — this is a benefit system, not a hazard; PLAN.md's own "imbalance debuffs, never instant death" line for Part B is the same ethos applied here) |
| CO2 | enough real CO2 in the room to cover one growth tick's own real charge, `RoomState.gases().get(Gas.CARBON_DIOXIDE) >= HydroponicGrowth.CO2_PER_GROWTH_MOL` — the same all-or-nothing reagent gate `Photosynthesis` already uses, not a rationed tick | held |
| Water | real water vapour present in the room, `RoomState.gases().get(Gas.WATER_VAPOR) > 0` — the same real room gas `Humidity`/`MoldGrowth` already read the room's air for, reused for a real reason (transpiration needs ambient moisture) rather than a new water-bottle feed slot | held |

All three favourable → a `randomTick` chance (mirroring `MoldBlock.GROWTH_CHANCE`) advances the
`AGE_3` stage, and the plant spends a small, real, fixed amount of the room's own CO2 and releases
the same molar amount of O2 (`Photosynthesis.O2_PER_MOL_CO2` — the exact 1:1 ratio A1 already uses,
reused rather than re-derived, at a per-plant scale named in §4.6). **No die-back**, unlike Mold:
missing a condition simply holds the stage — the same "held, not punished" shape A1's own stalls
already use, deliberately gentler than Mold's own punishing retreat because this is a benefit
system a player is trying to keep, not a hazard fought back.

**Placement, named as a simplification:** real hydroponics needs a real nutrient-water tray/channel
structure this design does not build as its own block — the crop is planted directly on
`astronima:hull_plate` (`mayPlaceOn`), read as "a habitat floor panel doubles as the tray bed."
Building a genuine tray block would be real content with no real gameplay decision behind it yet
(the ordering-principle cut `design/carbon-fiber.md` §2 already uses for its own collapsed steps).

**Harvest, matching the real Veg-05 shape named in §4.1:** right-clicking a fully-grown plant drops
lettuce and returns it to age 1, not age 0 or removal — the real plant survives its own harvest and
resumes growing, the same real "several mature leaves... at weekly intervals" fact this design is
built around rather than inventing a destroy-and-replant cycle vanilla wheat's own fiction would
have quietly imported.

### 4.3 The real seed source — this part's own load-bearing question, answered

The same shape Part E's own "what is waste" question needed (`design/bioregeneration.md` §5): no
seeds, plants or agriculture exist anywhere in this mod's fiction yet, so where does the first
lettuce come from? **A real seed bank survives a real crash** — actual seed banks (Svalbard being
the famous real example) are specifically engineered for exactly this kind of survival, and this
mod's own fiction already gives the player a wreck-salvaged starting kit (the EVA suit, per
`design/suit.md`). `lettuce_seedling` is a `SALVAGE`-tier `WorldSource`, the same "just have it,
found in the wreck" standing `asteroid_rock`/`tholin_clump` already carry — an honest answer, not
an invented synthesis chain to avoid looking incomplete (rule 14).

### 4.4 Closing the dead end

`lettuce` (the harvested item) is real, edible food — a second, larger, less nutrient-dense real
food than `algae_biomass` (§4.6 names the real `FoodProperties` split). Consumed directly by eating
it, the same standing `algae_biomass` already has — not a `USE_PENDING` debt.

### 4.5 Leaf breakdown (rule 10)

#### A2a · `HydroponicCropBlock` (`extends Block implements BonemealableBlock`)

| | |
|---|---|
| **Does what** | Grows through four real `AGE_3` stages, paced by `randomTick` against real sunlight, real room CO2 and real room water vapour together; spends real CO2 and releases real O2 on every stage advance; harvested by right-click at max age |
| **Real science** | 6 CO2 + 6 H2O + light → C6H12O6 + 6 O2 (§1.1); real sky-exposure/day-night reuse from `SkyExposure`; real ambient humidity reuse from `Humidity`/room `WATER_VAPOR` |
| **Player does what** | Plants a salvaged seedling on a hull plate with real sky access, keeps CO2 and humidity in the room (breathing already supplies both), returns to harvest by hand |
| **Player sees what** | Per rule 9: the plant's own visible stage *is* the readout — the same "state you can see" MoldBlock already proves works with no separate gauge |
| **Fails how** | Any of the three conditions missing: the stage holds, no loss, no die-back — a benefit system, not a hazard |
| **Proven how** | Gametest: real sky exposure + real CO2 + real water vapour advances the stage and moves the room's own gases 1:1; missing any one of the three holds the stage; harvesting at max age drops lettuce and returns to age 1, not age 0 |

### 4.6 Deliberate simplifications, named (rule 8)

- **The per-stage CO2/O2 amount is a small, fixed real constant**, not scaled by real plant biomass
  or leaf area at each stage — the same abstraction level MoldBlock's own fixed `GROWTH_CHANCE`
  already uses rather than a continuous biomass model.
- **The tray is `hull_plate`, not a real dedicated hydroponic structure** — named in §4.2.
- **`lettuce`'s `FoodProperties` is a second, larger, less nutrient-dense point on the same
  approximation `algae_biomass` already uses** (§1.3) — real lettuce is mostly water and fibre by
  mass, genuinely lower in the real nutrients `FoodProperties` can express than algae's real protein
  density, so it gets a real vanilla-scale hunger restoration with a lower saturation modifier than
  `algae_biomass`'s own.
- **Harvest returning to age 1 rather than modelling which specific leaves were removed** — real
  Veg-05 tracks per-leaf harvest; this mod tracks one `AGE_3` integer, the same single-number
  abstraction every other growth stage in this mod already is.

## 5. A2 test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | sunlight present/absent; room CO2 present/absent; room water vapour present/absent; age 0..3; product slot n/a (drops in world) |
| **Player behaviours** | plant a seedling on a hull plate under open sky; roof it over; seal it in a bone-dry, CO2-scrubbed room; breathe near it (real ambient CO2 + humidity, no extra plumbing); harvest at max age and watch it keep growing |
| **World events** | night falling mid-grow (sunlight drops to zero, growth holds until dawn); a scrubber drying the room out mid-grow |
| **Expected** | all three conditions favourable advances the stage and moves real CO2 down / real O2 up by the same molar amount; missing sunlight, CO2, or water vapour each hold the stage with no loss; harvest at max age yields lettuce and leaves the plant at age 1 |

**The row that matters most:** *missing any one of the three real conditions holds, it does not
kill* — without it, this reads as a hazard (like Mold) rather than the benefit system it is meant
to be, contradicting the "kept gentle" ethos this design is built on. **The second:** *harvest
returns to age 1, not age 0 or removal* — proves the real "cut and come again" fact in §4.1 is
actually modelled, not just described in prose.

**Mutations planned:**

| Mutation | Should go red |
|---|---|
| Let the crop grow with no real sunlight | the row asserting missing sunlight holds the stage |
| Let the crop grow with no real room CO2 | the row asserting missing CO2 holds the stage |
| Let the crop grow with no real room water vapour | the row asserting missing water vapour holds the stage |
| Decouple the O2 released from the CO2 spent (break the 1:1 ratio) | the row asserting real O2 out matches real CO2 in |
| Harvest resets to age 0 instead of age 1 | the row asserting harvest leaves the plant at age 1 |
