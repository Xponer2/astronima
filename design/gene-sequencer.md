# System Design — Radiation-Hardened Crops via a Gene Sequencer (v0.75 Part C)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose into leaf plans before code
> (rule 10). Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Name every simplification (rule 8).

Status: **built and gated,** verified end to end via
`scenario_radiation_hardened_crop_survives_a_real_flare`. This was the leaf plan
`design/bioregeneration.md` §3 said would exist before any code. Checked against the real source
tree, not memory, on 2026-09-18.

## 0. Why this part, and the real interaction language it must reuse

`design/bioregeneration.md` §3 is explicit and binding: *"A gene-sequencer puzzle should mirror
[the medical lab's plate-reading bench's] real shape rather than inventing a new interaction
language."* Checked against the real source tree, not memory: that bench
(`sim/lab/GramStain.java`, `sim/lab/DiscDiffusion.java`, `client/screen/DishBody.java`) already
proves two real interaction primitives this design reuses wholesale rather than inventing a third:

1. **A timed press-and-hold**, read against two real thresholds (too short, safe window, too
   long) — `GramStain`'s decolorizing wash.
2. **A rendered signal read by hovering/clicking**, where the real quantity is a position on
   screen the player has to judge, not a number handed to them — `DiscDiffusion`'s ruler-read
   clear zones.

Both are real lab techniques already, and both apply directly to real gene sequencing without
inventing a third interaction shape:

- Real **PCR (polymerase chain reaction)** amplification needs a real denaturation hold at a
  specific temperature for a specific real time window — too short and the DNA strands do not
  fully separate; too long and the heat-tolerant polymerase enzyme itself degrades. The same
  "too short / safe window / too long" shape `GramStain` already proves.
- Real **gel electrophoresis** separates DNA fragments by size — smaller fragments travel farther
  through the gel, a real log-linear relationship (the same shape `DiscDiffusion.zoneMm`'s own
  real `zone ∝ −log10(MIC)` formula already uses). Reading which band is the real target means
  judging a rendered position, exactly like reading a clear zone against a ruler.

**The real gene donor is already in the mod.** `design/mold-growth.md` §"real species" already
cites *Cladosporium* among the real genera the shipped Mold hazard is modelled on. *Cladosporium
sphaerospermum* specifically is the real, documented radiotrophic fungus found growing on the
inside of the Chernobyl reactor's own containment structure, using melanin to perform real
"radiosynthesis" (Dadachova et al., 2007) — and the same real species was flown to the ISS in 2019
as a radiation-shielding experiment. This part does not invent a new organism: it takes a real
sample from the mold hazard this mod already ships.

**Splicing that gene into a food crop is this design's own real extrapolation, named as one.**
Real *Agrobacterium*-mediated transformation is the real, standard technique used to create most
transgenic food crops — but literally splicing a radiotrophic fungal gene into lettuce is not a
real, published experiment. Real biology (melanin, radiosynthesis, real transformation technique)
is being extended one real step further than any citation can follow, exactly the kind of leap
rule 8 requires naming rather than hiding.

## 1. The real science, in order

1. **Sample**: take a real scraping from a mature Mold colony (`MoldGrowth.canSpread` age —
   an established colony, not a fresh spore, the same real "needs enough biomass to sample"
   threshold the mod already uses for spreading).
2. **Amplify (PCR)**: a real timed denaturation hold, too short leaves the target strand
   unseparated, too long degrades the reaction.
3. **Read (gel electrophoresis)**: a real amplified sample runs out as one band at the real,
   fixed size the radiotrophic marker's own primers always produce, alongside real non-specific
   decoy bands — the player has to find the right one, not be told which one it is.
4. **Apply**: a verified marker, used on a mature crop, one real (collapsed) stand-in for real
   *Agrobacterium*-mediated transformation — genuinely different from every other multi-step real
   process this mod has already collapsed to one action (the carbon-fiber densification cut,
   `design/carbon-fiber.md` §3, is the precedent for naming this rather than hiding it).
5. **The payoff**: real radiosynthesis means melanin does not merely protect against radiation, it
   metabolises it — a hardened crop is not just unharmed by a flare, it is helped by one
   (design/anaerobic-digestion.md's own "closing the loop" ethos: the same hazard that already
   costs the player something elsewhere becomes a real resource here).

## 2. The real threat this part introduces, and the real fix

Checked before writing any code: `HydroponicCropBlock`/`HydroponicGrowth` (Part A2) read only
sunlight, room CO2 and room water vapour — nothing about radiation. A surface greenhouse today has
no real reason to fear flare season at all, which would make "survives flare season" a fix for a
threat that does not exist. This part introduces the threat and the fix together, the same shape
`design/transmission.md`'s own contamination system already uses:

| | Real flare (`FlareSchedule.intensityAt`, reused, not reread from a second copy) at or above a real threshold |
|---|---|
| **Unhardened crop** | Growth holds for the flare's own real duration — no die-back, the same "held, not punished" ethos §4.2 of `design/hydroponics.md` already commits this exact crop to |
| **Hardened crop** | Growth is unaffected by the hold **and** gets a small real growth-chance bonus while the flare lasts — real radiosynthesis, metabolising what would otherwise be wasted energy |

`FLARE_SEED = 20260810L` is read the same way `AtmosphereEvents.java` and `AsteroidSkyRenderer`
already do — one real schedule, three readers, each carrying the same "must match exactly" warning
rather than a fourth copy inventing its own.

## 3. Leaf breakdown (rule 10)

### 3a · `sim/gene/PcrAmplification.java` (pure sim, mirrors `GramStain`)

| | |
|---|---|
| **Does what** | `run(holdSeconds)` returns `UNDER_DENATURED` / `AMPLIFIED` / `DEGRADED` against `MINIMUM_HOLD_SECONDS=2.0` / `SAFE_HOLD_SECONDS=6.0` |
| **Real science** | §0's real PCR denaturation window |
| **Proven how** | Unit tests: below minimum is under-denatured, within the window amplifies, above safe degrades, and the two boundaries themselves are exercised (not just their midpoints) |

### 3b · `sim/gene/GelElectrophoresis.java` (pure sim, mirrors `DiscDiffusion`)

| | |
|---|---|
| **Does what** | `travelMm(sizeBp)` — real log-linear distance from a real fragment size, smaller travels farther; `MARKER_SIZE_BP` is the real, fixed size the target marker's own primers always produce; `DECOY_SIZES_BP` are real non-specific bands at other real fixed sizes; `isMarkerBand(clickedMm)` reads a clicked position against `travelMm(MARKER_SIZE_BP)` within a real tolerance |
| **Real science** | §0's real gel electrophoresis relationship |
| **Proven how** | Unit tests: a smaller fragment travels farther than a larger one; the marker's own real position reads correct within tolerance and a decoy's position does not; a click exactly on a decoy is never read as the marker |

### 3c · `astronima:gene_sequencer` (item, carries a `GeneticSample` data component)

| | |
|---|---|
| **Does what** | `useOn` a mature Mold block loads an empty sequencer with a real sample (does not consume or reset the colony — a scraping, not a harvest); `use()` opens the real puzzle UI on a loaded sample; once verified, `useOn` a mature hydroponic crop applies hardening and resets the tool to empty, ready to sample again |
| **Player does what** | The same two verbs the medical lab's own `PetriDishItem` already teaches: use-on-a-surface to sample, use-in-hand to open the bench |
| **Fails how** | An unverified or empty sequencer used on a crop does nothing (`InteractionResult.PASS`) — no silent, wrong application |
| **Proven how** | Gametest: sampling mold loads a real sample; using the sequencer opens real state a test can read directly (the same "no gametest for the screen itself, unit-test the sim" precedent `sim.lab`'s own test suite already sets — `LaboratoryTest` proves `GramStain`/`DiscDiffusion` directly, not through `DishBody`) |

### 3d · `client/screen/GeneSequencerBody.java` (the UI, mirrors `DishBody` exactly)

| | |
|---|---|
| **Does what** | Two views, `PCR` and `GEL`, toggled the same way `DishBody`'s `PLATE`/`DISCS` are. `PCR` is a press-and-hold bar with tick marks at the two real thresholds (`DishBody.drawPourBar`'s own shape, retargeted). `GEL` renders the marker band and real decoy bands at their real relative lane positions; hovering/clicking near a band reads it, exactly like `DishBody.drawDiscs`'s ruler read |
| **Fails how** | Holding wrong or clicking the wrong band never destroys the mold colony or the crop — only the sequencer's own loaded sample is spent, needing a fresh scrape to retry (a real, meaningful but recoverable cost, not a punishing one) |
| **Proven how** | Not gametested, the same honest scope `DishBody` itself already has (§3c) — the sim classes underneath it carry the real proof |

### 3e · `HydroponicCropBlock` extension

| | |
|---|---|
| **Does what** | A new `RADIATION_HARDENED` boolean blockstate property, set once by a verified sequencer applied to a mature crop, persisting across harvest (a real genetic trait, not a per-plant state that a harvest should reset) |
| **Real science** | §2's table |
| **Player sees what** | A visibly different, real-melanin-dark mature-stage texture when hardened — the state a player most needs to see, at the moment (harvest/observation) it is most likely to be checked (§6 names why earlier stages do not also get one) |
| **Proven how** | Gametest: a hardened crop's growth is unaffected by a forced flare that holds an unhardened one, extending A2's own existing crop-growth scenario rather than duplicating its setup |

## 4. Real seed source and dead end

`gene_sequencer` is a `Shaped` recipe (a real tool, craftable from known materials). The
`GeneticSample` a sequencer carries is not its own separate item — no new `CraftingTree` entry, no
new `NoDeadEndsTest` obligation, the same "the dish is the notebook" shape `PetriDishItem`'s own
`Culture` data component already proves for exactly this reason.

## 5. Test plan (rule 12)

1. **`PcrAmplification.run`**: both real boundaries, both real failure directions, the real safe
   window.
2. **`GelElectrophoresis`**: smaller fragments travel farther (the real relationship itself, not
   just the marker's own fixed number); the marker's real position is distinguishable from every
   real decoy within tolerance.
3. **The row that matters most**: a hardened crop's growth is unaffected (and mildly boosted) by
   the exact same forced flare that holds an unhardened one — the one claim the whole chain exists
   to deliver, proven end to end through the real block, not asserted on the property alone.
4. **End to end**: sampling mature mold loads a real sample; a verified sequencer applied to a
   mature crop sets real, persistent hardening; an unverified or empty one does nothing.

**Mutations, performed and reverted:** `PcrAmplification`'s two branches swapped (short holds
reading `DEGRADED`, long holds reading `UNDER_DENATURED`) — both `tooShortLeavesTheStrandUnderDenatured`
and `tooLongDegradesTheReaction` failed exactly as expected. `GelElectrophoresis.travelMm` inverted
(larger travels farther) — `smallerFragmentsTravelFartherThanLargerOnes` failed exactly as
expected, catching the real-relationship break directly rather than only through the marker's own
fixed position. Both reverted after confirming the failure.

## 6. Deliberate simplifications, named (rule 8)

- **Splicing is one right-click, not a real multi-step transformation protocol** — the same
  collapsed-step reasoning `design/carbon-fiber.md` §3 already names for real multi-cycle
  densification.
- **A misread gel or a bad PCR hold costs only the loaded sample, never the mold colony or the
  crop** — a real, recoverable cost, matching this crop's own established "held, not punished"
  ethos (`design/hydroponics.md` §4.2) rather than inventing a harsher failure this design has no
  real reason to add.
- **Decoy band sizes are fixed, not randomized per sample** — real specific PCR primers do produce
  a real, consistent product size run to run; a fixed layout is the honest reading of that fact,
  not a missed opportunity for variety.
- **No gametest for the screen itself** — the same scope `DishBody` already has; the real proof
  lives in the Minecraft-free sim classes underneath it (§3a, §3b), proven directly.
- **Only the mature-stage texture changes when hardened** — hardening is set on an already-mature
  plant and persists through harvest, so an earlier regrowth stage *could* also be hardened; this
  design ships the one visible tell that matters at the moment a real decision (rely on this plant
  for the next flare, or not) actually gets made, not four new textures for stages where the
  answer to that question is not yet being asked.
