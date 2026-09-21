# System Design — Macronutrients (v0.75 Part B)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose into leaf plans before code
> (rule 10). Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Name every simplification (rule 8).

Status: **built and gated,** verified end to end via
`scenario_starving_one_macro_debuffs_and_drops_immunity`. This was the leaf plan
`design/bioregeneration.md` §2 said would exist before any code. Checked against the real source
tree, not memory, on 2026-09-17.

## 0. Why this part, and what it replaces

Part A gave the mod its first two real, grown foods (`algae_biomass`, `lettuce`) — but both
currently carry only vanilla `FoodProperties` (nutrition/saturation), the same abstraction any
vanilla apple uses. `design/hydroponics.md` §1.3/§4.6 already names this an honest placeholder:
real algae is genuinely protein-dense, real lettuce is genuinely almost nothing but water and
fibre, and vanilla hunger cannot tell those two facts apart. Part B is what makes that real
difference matter.

**The one existing integration point, found and named in `design/bioregeneration.md` §2 before
any code:** `Infections.immunityOf(Player)` (`physio/Infections.java:216-221`) currently reads
`player.getFoodData().getFoodLevel() / 20.0` as *both* the rest and nutrition inputs to
`Immunity.of(rest, nutrition)` — the method's own javadoc already calls this "one honest input"
standing in for a second one the mod does not track yet. Part B is that second, real input:
nutrition stops being a rumour about vanilla hunger and becomes a real measurement of what the
player actually ate.

**Rule 16, applied up front:** "how well fed this body is" must keep meaning exactly one thing.
Today it means vanilla hunger. After this part, `immunityOf`'s nutrition input means real
macronutrient sufficiency, full stop — not a blend of both, not a second parallel meaning. Vanilla
hunger keeps doing everything it already does (health regen, sprint, starvation damage); this part
never touches that system.

## 1. The real science

Three real macronutrients: protein, carbohydrate, fat. Real human physiology depletes its reserves
of each at genuinely different real rates when intake stops — this is not an invented gameplay
knob, it is a well-documented real ordering:

- **Carbohydrate (glycogen)** is the fastest real reserve to exhaust — liver glycogen is
  substantially depleted within about a real day of fasting.
- **Protein (lean tissue)** is drawn down over real days-to-weeks once glycogen is gone —
  documented muscle wasting in real starvation studies (e.g. the Minnesota Starvation
  Experiment) develops over weeks, not hours.
- **Fat** is the real long-term reserve — healthy adults have real documented survival well past
  a month on stored fat alone in prolonged fasting.

That fastest-to-slowest ordering (carb, then protein, then fat) is the real fact this design
builds its three drain rates from (§3.1).

**Liebig's Law of the Minimum** — a real, long-established principle (originally about limiting
nutrients in plant growth, and broadly invoked wherever multiple independent inputs can each cap
an outcome): overall status is capped by the *scarcest* input, not the average of all of them.
Eating nothing but protein-rich food does not compensate for zero carbohydrate — it is exactly
this principle that makes "one honest number" (§0) the right shape for `immunityOf`'s nutrition
input: `overallSufficiency = min(protein, carbohydrate, fat)`, not their average.

**Real per-food composition**, the two foods that exist today:

| Food | Real composition | Real macro split used here |
|---|---|---|
| `algae_biomass` | Real Spirulina/Chlorella dry mass runs roughly 55-70% protein, 15-25% carbohydrate, 5-8% fat (the same real citation `design/hydroponics.md` §1.3 already uses for "60%+ protein by mass") | protein-heavy, moderate carbohydrate, low fat |
| `lettuce` | Real raw romaine is >95% water; of its small dry content, roughly 1.2 g protein, 2.9 g carbohydrate (mostly fibre) and 0.3 g fat per 100 g — low across the board | low on all three, matching `design/hydroponics.md` §4.6's own "mostly water and fibre" |

Neither food is a complete diet alone — a real, honest fact this design keeps rather than
smooths over: relying only on algae still starves you of carbohydrate over time, and lettuce
barely feeds any of the three. This is not a punishing puzzle (§4's "gentle" ethos) so much as an
honest incompleteness the mod does not yet have a fix for (more real foods are future content,
not this part's job to invent).

## 2. The single mechanism: three real reserves, one shared real speed dial

Three independent 0..1 sufficiency scalars — `PROTEIN`, `CARBOHYDRATE`, `FAT` — each behaving like
a fuel gauge: it drains at a fixed real rate over real time, and refills when the player eats a
food with real content of that macro.

**The real speed dial is not a new one.** `Config.METABOLISM_SCALE` already exists and is already
used for more than its own doc comment claims narrowly (`AtmosphereEvents.java:408` for real O2
consumption, `AtmosphereEvents.java:682` for real tissue-nitrogen decompression modelling) — it is
this mod's one real "how fast does real human physiology run relative to real wall-clock time"
dial, at a default of 60x. Macronutrient depletion is exactly the same real physiology running at
exactly the same real speed, so this design reuses `METABOLISM_SCALE` rather than inventing a
second, parallel speed constant that could silently drift out of sync with it (rule 16 again: one
real fact, one identifier).

| Macro | Real time to empty (unscaled) | At default `METABOLISM_SCALE` (60x) |
|---|---|---|
| Carbohydrate | ~1 real day (24 h) | ~24 real minutes |
| Protein | ~1 real week (168 h) | ~2.8 real hours |
| Fat | ~30 real days (720 h) | ~12 real hours |

Refilling: on finishing a food with a real `MacroProfiles` entry, each macro's reserve gains
`realFraction × (nutrition / 20.0)` — the same 0..1 normalization vanilla hunger itself uses for
`getFoodLevel()`, scaled by that macro's real share of the food (§1's table), capped at 1.0. A
food with no `MacroProfiles` entry (there are none today beyond the two real foods, but a future
vanilla or salvaged item could lack one) contributes zero to all three — real calories with no
modelled macro content, an honest simplification named in §5 rather than a guess.

## 3. Leaf breakdown (rule 10)

### 3a · `sim/physio/Macronutrition.java` (pure sim, Minecraft-free)

| | |
|---|---|
| **Does what** | Holds three 0..1 sufficiency scalars; `drained(seconds, metabolismScale)` returns the state after real time passes; `fed(macro, foodFraction, nutritionPoints)` returns the state after eating; `overallSufficiency()` returns `min` of the three (Liebig's law, §1) |
| **Real science** | The three real depletion rates (§2's table) and Liebig's Law of the Minimum |
| **Fails how** | N/A — a pure value type, nothing to fail; every input is already validated by its caller |
| **Proven how** | Unit tests: each macro drains independently at its own real rate; feeding one macro does not refill another; `overallSufficiency` is the true minimum, not an average; a full reserve never exceeds 1.0; a fully-drained reserve never goes negative |

### 3b · `sim/physio/MacroProfiles.java` (real per-food data, mirrors `Chemistry.java`'s roster)

| | |
|---|---|
| **Does what** | A `Map<String, MacroProfile>` keyed by qualified item id (the same `qualify`/`of(String)` shape `Chemistry.java` already established), giving each real food its real protein/carbohydrate/fat fractions (§1's table) |
| **Real science** | Table §1 |
| **Fails how** | An id with no entry returns `Optional.empty()` — the caller (§3d) treats that as zero contribution, not an error |
| **Proven how** | Unit test: `algae_biomass` and `lettuce` each resolve to their own real fractions that sum to ≤ 1.0; an unregistered id resolves to empty |

### 3c · `physio/CarriedMacronutrition.java` (codec record, mirrors `CarriedContamination`)

| | |
|---|---|
| **Does what** | The saved/synced shape of a player's three sufficiency values |
| **Player sees what** | Nothing directly yet (§4.6 names this) — read via `/astronima nutrition`, the same debug-command-only precedent `immunityOf` itself already has (no HUD for immunity either) |
| **Proven how** | Codec round-trip is exercised the same way every other `Carried*` record already is — no new test shape needed |

### 3d · `physio/Nutrition.java` (the façade, mirrors `Contaminations.java`)

| | |
|---|---|
| **Does what** | `tick(player, seconds)` drains all three via `Macronutrition.drained`; `consumed(player, ItemStack)` looks up `MacroProfiles.of(id)` and feeds whatever it finds; `overallSufficiency(player)` is what `immunityOf` now calls; `mostDeficient(player)` returns whichever of the three is lowest, for §3f |
| **Player does what** | Eats real food — no new verb, the same finish-eating interaction every food already uses |
| **Proven how** | Gametest: eating `algae_biomass` raises protein/carbohydrate/fat by their real, distinct fractions and eating `lettuce` raises all three by a real, much smaller amount; real time passing (via the same tick-driving pattern `anIllnessHidesThenShows` already uses) drains carbohydrate faster than protein and protein faster than fat |

### 3e · `physio/NutritionEvents.java` (the eating hook, mirrors `ContaminationEvents.java`)

| | |
|---|---|
| **Does what** | `@SubscribeEvent` on `LivingEntityUseItemEvent.Finish`, the identical guard `ContaminationEvents.onFinishUsingItem` already uses (server-side, real `Player`, `DataComponents.CONSUMABLE` present), calling `Nutrition.consumed(player, event.getItem())` |
| **Proven how** | Covered by 3d's own gametest — this class is wiring, not a new decision |

### 3f · The debuff (wired into `AtmosphereEvents.onPlayerTick`, not a new tick loop)

| | |
|---|---|
| **Does what** | `Nutrition.tick(player, Atmosphere.TICK_INTERVAL / 20.0)` called right alongside the existing `Infections.tick`/`Chronics.tick` pair (`AtmosphereEvents.java:96-102`) — the same real seconds, the same place. Each of protein and carbohydrate is checked independently, not just whichever is worst: either one crossing below 0.3 gets its own real, symptom-matched vanilla effect at amplifier 0; recovering above 0.4 stops renewing it (a small hysteresis band so it does not flicker at the boundary). A severe fat deficiency must never mask an equally-real protein or carbohydrate one, so "most deficient" is not the gate here — each reserve earns its own symptom on its own terms |
| **Real science** | Protein deficiency's real, documented symptom is muscle wasting → `MobEffects.WEAKNESS` (vanilla Weakness reduces melee damage — a real, fitting mechanical analogy). Carbohydrate deficiency's real symptom is hypoglycemic fatigue, impairing sustained physical output → `MobEffects.MINING_FATIGUE`, fitting this mod's own "a working space colonist" framing better than generic movement Slowness |
| **Fails how** | Never applies damage — deliberately, named in §5, the literal reading of `design/bioregeneration.md` §2's "imbalance debuffs, never instant death" |
| **Proven how** | Gametest: starving a player of carbohydrate only (feeding fat/protein-only food, or none) crosses the threshold and applies Mining Fatigue; starving of protein only applies Weakness; recovering above the clear threshold removes it; `immunityOf` genuinely drops when any one macro is scarce even if the other two are full (proving `min`, not an average, actually drives it) |

### 3g · `Infections.immunityOf` rewire

Replace `double fed = player.getFoodData().getFoodLevel() / 20.0;` with
`double fed = Nutrition.overallSufficiency(player);` — everything downstream of `fed` (both the
rest and nutrition arguments to `Immunity.of`, per the existing "one honest input" comment)
is unchanged. This is the one, single, honest place "how well fed" changes what it means (§0),
and the reason `design/bioregeneration.md` §2 named this call site before any code was written.

## 4. Real seed source and dead end

Nothing new is created or consumed — this part reads existing items (`algae_biomass`, `lettuce`)
being eaten, which already have real `CraftingTree` sourcing from Part A. No new item, no new
block, no new `NoDeadEndsTest` entry required.

## 5. Test plan (rule 12)

The plan, written before any code, mirroring the shape `design/hydroponics.md` §2/§5 already used:

1. **`Macronutrition.drained`**: each macro empties in its own real time at `METABOLISM_SCALE`
   1.0 — carbohydrate in ~24 h, protein in ~168 h, fat in ~720 h — and never goes negative.
2. **`Macronutrition.fed`**: feeding one macro leaves the other two exactly unchanged; a reserve
   already at 1.0 does not exceed it.
3. **`overallSufficiency` is the true minimum**, not an average — the row that matters most, since
   it is the one Liebig's-law claim (§1) the whole rewire (§3g) depends on.
4. **`MacroProfiles`**: `algae_biomass` and `lettuce` resolve to their own distinct real fractions;
   an unregistered id resolves to empty, read as zero by the caller.
5. **End to end (gametest)**: eating each real food raises the right macros by the right amount;
   real time passing drains carbohydrate measurably faster than protein and protein faster than
   fat; starving one macro alone (while the other two stay full) still drops `immunityOf`'s own
   reading and applies that macro's real symptom-matched effect; recovering clears it.

**Mutations, performed and reverted:** `overallSufficiency` changed from `Math.min` to an average
of the three — `overallSufficiencyIsTheMinimumNotTheAverage` failed exactly as expected. The three
depletion constants swapped (carbohydrate given fat's real 30-day rate and fat given carbohydrate's
real 1-day rate) — both `eachReserveDrainsAtItsOwnRealRateOverARealDay` and
`carbohydrateDrainsFasterThanProteinWhichDrainsFasterThanFat` failed exactly as expected. Both
reverted after confirming the failure.

## 6. Deliberate simplifications, named (rule 8)

- **A food with no `MacroProfiles` entry contributes zero to all three macros** — real calories,
  no modelled real macro content, rather than guessing a split for foods this design was never
  given real composition data for (§2).
- **No separate fat-deficiency debuff.** Real essential-fatty-acid deficiency's primary clinical
  effect is immune/hormonal — which `overallSufficiency`'s `min()` already carries into
  `immunityOf` (§1, §3g). A second, direct mechanical debuff for the same real fact is exactly
  the "one real fact meaning two things" rule 16 warns against, not extra rigour. Fat is not
  undebuffed — it is debuffed through the one real channel that already exists.
- **`METABOLISM_SCALE` reused rather than a new macro-specific speed dial** (§2) — same real
  physiology, same real speed, one identifier.
- **A food's macro contribution scales off its own vanilla `nutrition` value**, not a separately
  authored gram count per food — the same abstraction level `FoodProperties` itself already picks
  for "how much food is this," not a new, finer unit this design has no real per-item mass data to
  back honestly.
- **No HUD.** `immunityOf`'s own nutrition input has never had one; `/astronima nutrition`
  (mirroring the existing immunity report command) is the read-it-yourself door for now, the same
  scope call `design/bioregeneration.md` itself makes per-part rather than speculatively (§6).
