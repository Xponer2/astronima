# Design — A real player-progression economy model

Status: **built.** `sim/progression/Expedition.java` + `ExpeditionTest.java` (`src/test/`, not
`src/main/` — a verification tool, not a shipped mechanic), 18 scenarios, all passing. §6/§9/§10
carry their own mutation records inline rather than a separate section, following each finding as
it was made.

## 1. What this is, and why it's not another gametest

Every mechanic in this mod is already tested in isolation: `GasMixture`'s ideal-gas-law math,
`Consciousness`'s reserve/blackout curve, `OxygenTanks`' capacity, `CraftingTree`'s reachability.
None of them answer the question that actually matters to a player: **starting from the wreck,
is there a sequence of real actions — mine this, craft that, wait this long — that gets you to
[milestone] without your own air running out first?**

`BootstrapReachabilityTest` answers "does a recipe path exist" by walking `CraftingTree` as a pure
graph. It is deliberately blind to *cost* — time, oxygen, room volume — because that was never its
job. This model is the missing half: a Minecraft-free discrete-event simulation of one expedition,
built from the mod's own real constants (not reinvented ones), that can be replayed instantly and
extended with new actions as the early game grows. Same relationship `CraftingTree` has to
`BootstrapReachabilityTest` — a reusable model, then scenario tests that walk it.

## 2. The state a scenario tracks

`ExpeditionState` (immutable, `sim/progression/`):

- `elapsedSeconds`
- `roomO2Mol`, `roomN2Mol`, `roomVolumeBlocks`, `roomTemperatureK` — the sealed habitat the player
  started in. Mining that stays connected to this room grows `roomVolumeBlocks`; mining beyond a
  shut bulkhead does not touch it at all (two different actions, §3).
- `reserve` — `Consciousness`'s own 0..1 scale, starting at `FULL`.
- `tankMol` — 0 when unequipped/empty, `OxygenTanks.TANK_O2_MOL` when full.
- `suitSeals` — whether `SuitCondition.canHoldPressure` holds (drives whether the player breathes
  room air or tank air for the rest of the trace).
- `inventory` — `Map<String, Integer>`, keyed by the same ids `CraftingTree` uses, so a scenario's
  ingredient costs can be copied straight out of the real recipe table instead of re-typed.

## 3. Actions — the modular part

Each is a small pure function `ExpeditionState -> ExpeditionState`, calling straight into the
mod's real formulas rather than approximating them a second time:

| Action | What it touches | Real source |
|---|---|---|
| `Mine(blocks, secondsPerBlock, intoSealedRoom)` | time; if `intoSealedRoom`, adds to `roomVolumeBlocks` (dilutes — same math as `Atmosphere.inheritGas`); either way the player breathes for that time | `GasMixture.partialPressureKPa`, `Breathing.O2_CONSUMPTION_MOL_PER_S` |
| `SealBehindMe()` | detaches all further `Mine` calls from the room (the vestibule's inner-door move) | models `AirBlockKinds` treating a shut `BULKHEAD_DOOR` as `SEALED` |
| `Wait(seconds)` | time, breathing | same |
| `FillTank()` | `roomO2Mol -= TANK_O2_MOL`, refused below `MIN_ROOM_PPO2_AFTER_FILL` | `OxygenTanks`, `EmptyOxygenTankItem` |
| `LightCandle()` | `roomO2Mol` rises at the real rate for up to 4 minutes | `OxygenCandleBlockEntity` |
| `RepairSuit(subsystem, cost)` | consumes inventory, flips `suitSeals` when both `HELMET_SEAL`+`TANK_MOUNT` are working | `SuitCondition.canHoldPressure` |
| `Craft(recipeId, count)` | consumes/produces `inventory`, looked up from `CraftingTree` directly | `CraftingTree` |

Every step recomputes `reserve` via `Consciousness.drainPerSecond`/`recovers`, driven by whichever
ppO2 the player is actually breathing that step (tank's fixed `REGULATOR_PPO2_KPA` while sealed and
`tankMol > 0`; the room's own `partialPressureKPa(OXYGEN)` otherwise) — the same branch
`AtmosphereEvents.inspiredPpO2` already makes.

## 4. What a scenario asserts

Not a single number — the full trace. A scenario fails the moment `reserve` would cross
`UNCONSCIOUS_BELOW` (dead in every sense that matters for "is this survivable"), and reports
exactly which action index it happened on and why (ppO2 at that point, tank/room state). A passing
scenario reports its worst margin, not just pass/fail, so a change that makes something *barely*
survive is visible before it becomes a real failure.

## 5. Test plan — the variants that matter, planned before any test was written

Four scenarios, each a distinct claim about the real spawn loop, not four checks on the same one:

1. **The intended loop.** Repair `HELMET_SEAL`+`TANK_MOUNT` with the kit's own patch+latch (free,
   instant) → `startWithFullTank()` (the kit's own, not drawn from the room) → `SealBehindMe()` →
   mine a realistic tunnel length on tank air. Claim: the module's ppO2 never moves and the
   player's reserve never leaves `NORMAL`.
2. **The trap, isolated to one variable.** Identical to (1) but without `SealBehindMe()` — the
   move `SpawnHandler`'s own comment names as "digging your own grave." Claim: the module
   measurably dilutes. The *only* difference from (1) is that one call, so this is the mutation
   for (1) as much as it is its own scenario (§6).
3. **The other trap.** Sealed vestibule, full tank, but no `repairSuit()` — a suit that cannot
   hold pressure never puts the tank in the loop at all. Claim: vacuum blacks the player out well
   inside a short mine.
4. **The refill's real cost.** Claim: one `fillTank()` removes exactly `TANK_O2_MOL` from the
   room, not a fraction scaled by anything else — the room has ~1700 mol, so this should barely
   register.

Each is a player scenario in the rule-11 sense — a sequence of things a player actually does, not
a number the code happens to compute — even though the "player" here is a scripted action list
rather than a gametest actor, because the thing under test is arithmetic (does the tank outlast
the tunnel), not block/entity interaction, which is exactly the boundary `sim/` already draws.

### 5.1 Extension — the real airlock, not just the spawn loop

Once the model could `craft(...)` against real `CraftingTree` recipes and `mineForOre(...)` a
specific item rather than generic rock, the same harness answers a much bigger question: can one
trip actually gather and build `airlock_controller` + `gas_pump` + `gas_tank` + two `gas_port` +
pipe — the "real" cycling airlock the codex describes — starting from nothing but the kit. The
ingredient graph itself: 22 hull_plate (the kit's own 24 covers it), 13 iron_rod (9 short, smelted
and crafted from ore), 2 salvaged_circuit (0 in the kit, same route).

**The ore density this needs is not a guess anymore.** `AsteroidChunkGenerator.selectBlock` rolls
a flat per-block chance for each ore — `0.012f` for hematite (`y <= 60`), `0.010f` for chlorate
(`y` in `[40, surface-4]`) — independent of veins, so expected barren blocks per ore is exactly
`1 / chance`: **84 for hematite, 100 for chlorate.** `ExpeditionTest.BuildingTheRealAirlock` uses
these directly.

**Two corrections surfaced while building this, both changing the answer, both worth recording
plainly rather than folding away silently.**

First: every early scenario repaired only `HELMET_SEAL`+`TANK_MOUNT` (what `canHoldPressure`
needs) and never `REGULATOR` — but `SuitLifeSupport.drawFromTank`'s own doc comment says outright,
*"doubled when the regulator is faulty."* A tank that actually lasts 330 s, not 660 s, changes
which "fits in one tank" claims are true: **hematite alone, at the real density, does not fit one
tank without a repaired regulator** (630 s needed against a 330 s real budget). The fix a player
has is not "mine less" — it's repairing `REGULATOR` first, which the kit does not give free
(`calibrated_valve`: 2 iron_ingot + 1 mineral_salts) but costs little in materials.

Second — reported directly against the first correction's own optimism, by the player mid-build:
*"regolith spawn at surface but we spawn inside of the asteroid underground."* Correct, and this
class's first draft had assumed regolith (needed for `mineral_salts`) was free and nearby. It is
free (no ore roll at all — every block in range is regolith), but nowhere near the mining site:
`SpawnHandler.MODULE_MAX.getY()` is 27; `AsteroidChunkGenerator.SURFACE_BASE_Y` is 96, and regolith
only exists above `surface - 3`. That's a dedicated ~66-block vertical shaft, straight up, away
from the ore band entirely — not a detour on the way to it. Folding that in turns the "cheap
regulator-prep trip" into two of its own real trips.

**The real, corrected picture: the whole chain fits in four real trips through the same vestibule
door**, not one and not two:

1. Climb ~66 blocks to the surface, gather 4 regolith. Fits one tank at the still-faulty 2x drain
   rate, with real spare capacity.
2. Mine 2 hematite (for the calibrated_valve's own iron_ingot), still faulty-drain. Fits. Craft
   `mineral_salts` → `calibrated_valve` → repair the regulator. Every trip from here runs at the
   real, undamaged rate.
3. Mine the remaining 5 hematite. Now fits with a real but thin margin (the ~30 s this class
   originally — wrongly — attributed to trip 1 alone).
4. Mine the 2 chlorate. Comfortable margin.

Then every craft (smelting, rods, both circuits, pipe, pump, tank, both ports, the controller
itself) back in the sealed module, ending with the complete real airlock and a reserve
comfortably above hypoxia.

The upshot for balance: the game does not need new items or a recipe change to make the real
airlock reachable — it already is, in four trips rather than the one the codex's own phrasing
implies. What it might want is a nudge telling the player the regulator is worth fixing *before*
the main ore hunt, not after discovering the hard way that the tank halves without it — the spawn
loop already gets a hint from `SpawnHandler`'s own comment; nothing downstream of it does yet.

## 6. Guard

`sim/progression/ExpeditionTest.java` (Minecraft-free, lives in `src/test/`, not `src/main/` — this
is a verification tool a player never runs, the same shape `BootstrapReachabilityTest` already is,
not a shipped mechanic rule 13 should expect a gameplay consumer for), run under `./gradlew test`.

Mutation for the spawn-loop scenario is the trap scenario by construction: the two tests are
identical but for one call (`sealBehindMe()`), so removing it from the first reproduces the
second's own failure exactly — proving the model can tell the fix and the trap apart, not just
that some assertion somewhere is red. The real-airlock extension carries the same discipline
forward: `hematiteAloneDoesNotFitOneTankWithoutARepairedRegulator` and
`bothOreTypesInOneContinuousTripGenuinelyOverrunsOneTank` are the mutations for the four-trip
scenario that succeeds — remove `repairRegulator()` (or the surface-climb trip that earns it) from
that scenario and it reproduces one of these two failures exactly, rather than a different one or
none at all.

## 7. Extension — the CO2/scrubber half of the loop

Everything above is the oxygen half. `Breathing.breathe` has been adding CO2 to the room on every
indoor breath since the first test in this file; nothing checked it until `Expedition` gained
`preloadScrubber()`/`swapCartridge()`/`co2KPa()`, wired straight to `Scrubber`'s own real formula
(first-order absorption, `RATE_MOL_PER_S_PER_KPA = 0.05`) rather than a second approximation of it.

Hand-computed once, before any test: resting CO2 production is `O2_CONSUMPTION_MOL_PER_S *
METABOLISM_SCALE * RESPIRATORY_QUOTIENT ≈ 0.0155 mol/s`, so equilibrium ppCO2 solves `0.05 * x =
0.0155`, i.e. `x ≈ 0.31 kPa` — comfortably under `HabitatStandard.MAX_PPCO2_KPA`'s 1.0 kPa.
Cartridge life itself was deliberately **not** hand-derived the same way: capacity depletes by
cumulative moles actually absorbed, and early on — before the room's own CO2 has climbed to its
~25 mol equilibrium headspace — absorption runs below the equilibrium rate, so a naive "capacity ÷
equilibrium rate" estimate undercounts real life. `TheCo2Scrubber`'s swap test runs long enough to
observe the real depletion rather than asserting a second hand-derived duration.

Three findings: the preloaded scrubber genuinely settles under the safe threshold over an extended
session, not just an instant; a spent cartridge swaps cleanly from the kit's own two spares without
CO2 ever crossing the threshold in between; and — the edge this model exists to find, not just the
middle it reassures about — running out of every spare genuinely lets CO2 climb past safe, proving
there is no hidden floor quietly protecting the player once the real consumable runs out.

## 8. Extension — hypothermia, a third hazard sharing nothing with the first two

`THERMAL_LAYER` is unrepaired in every scenario in this file — the kit gives no
`insulation_weave` — so a real player doing any of this would be running
`AtmosphereEvents.applyHypothermia`'s bare-skin conductance the whole time, independent of whether
they were breathing fine. Nothing above touched it until `Expedition` gained a `coreTemperatureK`
tracked every tick via `Hypothermia.step` directly (not a second approximation of the curve).

**A caught-by-execution bug in this extension's own first draft, worth naming:** the first two
hypothermia tests forgot `repairRegulator()`, so the 2x tank-drain penalty blacked the player out
on *oxygen* partway through the scenario — and `Expedition.tick()`'s loop condition is `failure ==
null`, so once that fired, every later call (including the "recovery" phase) silently did nothing
at all. Both assertions "passed" by coincidence on the first run's specific numbers and failed once
the scenario was extended; running them is what caught it, not inspection.

**The actual finding, once the tests exercised the real formula rather than an aborted trip:**
mild hypothermia takes roughly 940-1530 s depending on exertion (`Hypothermia.step` computed
directly against `AMBIENT_ROCK_TEMP_K`); even the faulty (2x-drain) tank runs dry at ~330 s and the
regulator-fixed one at ~660 s — both comfortably shorter. **Within this game's own numbers, a
player using a tank at all is always forced back by oxygen before the cold ever becomes the
reason** — confirmed by running an expedition all the way to its own oxygen blackout and checking
hypothermia severity was still `NONE` at that moment, not asserted from the arithmetic alone. The
underlying formula's own ability to cross into real hypothermia is checked separately, directly
against `Hypothermia.step` over a duration no tank-based scenario could reach — the edge exists and
the model can find it, it is just not the edge this game's own numbers walk a player into.

## 9. Extension — does the four-trip plan quietly wear out its own repairs?

Every scenario so far treats `repairSuit()`/`repairRegulator()` as permanent — a boolean flipped
once and never cleared. The real suit does not work that way: `EvaSuitItem.repair`'s own doc
comment says a repair's quality "becomes the subsystem's starting life," spent by real seconds of
the stress that wears it (`SuitLifeSupport.tickWear`) — `HELMET_SEAL`, `TANK_MOUNT` and
`REGULATOR` all stress together whenever the suit is actually sealed. If the four-trip plan's own
total sealed time burned through a full-quality repair's life partway through, every earlier
scenario would be quietly wrong the same way the missing 2x multiplier was.

Checked directly against `SuitWear.applyStress` (not hand-derived, on principle at this point):
`Expedition` gained `sealedSeconds()`, accumulated whenever the suit is actually sealed exactly the
way `tickWear` gates it. Replaying the same four trips totals a few hundred seconds of real sealed
time — comfortably inside all three subsystems' own multi-hour lifetimes (`HELMET_SEAL` 14,400 s,
`TANK_MOUNT` 15,000 s, `REGULATOR` 10,800 s), using roughly a tenth of a full-quality repair's life
on the most-stressed of the three. A genuinely reassuring finding this time, not a correction — but
worth having run rather than assumed, given the last two "obviously fine" assumptions in this same
file both turned out not to be.

**§9.1 Second audit — the number a single replay could not give: how many real cycles does that
tenth actually buy?** `TheSuitWearBudget.findsHowManyRealCyclesOneFullQualityRepairActuallyLasts`
replays the same real four-trip cycle (each of the four sub-trips its own real seal/mine/return,
refilling the tank between them — merging them into one continuous stretch reproduces
`bothOreTypesInOneContinuousTripGenuinelyOverrunsOneTank`'s own trap, confirmed by accident while
building this) against one continuous `sealedSeconds()` total, checking after every cycle whether
any subsystem has actually worn out yet. **The real number: 9 cycles (11,583 s of real sealed
time, about 3.2 hours) before the regulator — the shortest-lived of the three — wears out first.**
Not a hard wall: a worn regulator does not brick anything by itself (`Expedition` does not model
wear feeding back into the tank-drain multiplier — a real gap in this model, not a claim that the
game does the same), but it does mean a player who never revisits the regulator across a long
session is, at some point past cycle 9, back on the 2x-drain penalty `hematiteAloneDoesNotFitOneTa
nkWithoutARepairedRegulator` already proved is a real trap — silently, since nothing in this model
or (as far as this leaf checked) the real game surfaces "your regulator is due" before the fact.
Worth a look: whether `SuitCondition`/the biomonitor gives any warning before a subsystem's quality
actually crosses into worn-out, the same rule-7 question §1a of the wider cross-system audit this
extension came out of asked about a different subsystem entirely.

**Answered (PLAN.md rule 126, game-design audit #2, finding D):** it did not, and now does. The
biomonitor gained a proactive worst-subsystem readout (`BiomonitorBody.drawSuitWear`,
`SuitWear.worstSubsystem`, `HudScale.suitWearColor`) — a player wearing the biomonitor now sees
the regulator (or whichever subsystem is closest to failing) turn amber, then red, well before
cycle 9 actually arrives, rather than discovering it only by opening the repair screen or by
falling back onto the 2×-drain penalty mid-EVA.

## 10. Extension — the candle's own job, closing the loop this model was built to close

Everything above answers "can the player survive an EVA" using the *tank*. It was never actually
the candle's job — the report that started this whole model, word for word: *"свечка даёт
кислорода как в реальной жизни, но его не достаточно чтобы копать"* (the candle gives oxygen like
in real life, but it's not enough to dig with). True, and beside the point: the candle's real job
is keeping the *room* breathable, not powering an EVA, and nothing above ever actually tested that
job — every scenario used `sealBehindMe()` specifically so mining would never touch the room at
all, which meant the room's own oxygen story was never exercised end to end.

`Expedition` gained `lightCandle()`, wired to `OxygenCandleBlockEntity`'s own real output (100 mol
over 240 s). **A real correction to this model's own earlier code surfaced building this
extension:** the scrubber's CO2 absorption had been gated by `!detachedFromRoom`, as if it stopped
working whenever the player stepped out — but `ScrubberBlockEntity.serverTick` (and
`OxygenCandleBlockEntity`'s own tick) run off the world clock with no player-presence check at all.
Fixed to be unconditional, matching both real block entities; the fix changed nothing about any
earlier scenario's outcome (none of them had the player detached during a CO2-relevant wait), but
it was wrong on its own terms until this extension needed it to be right.

Two scenarios, and a caught-by-execution correction to this extension's own first draft too: the
first version of the idle-session test only preloaded the scrubber's own cartridge and never gave
or swapped in the kit's two spares — which just reproduced §7's own already-proven finding (one
cartridge cannot cover a session this long) under a different name, CO2 crossing 1.0 kPa right on
schedule. Fixed to actually carry and swap the real spares, the way a player would.

**With the real kit — four candles, the preloaded cartridge, and its two spares swapped in as
needed** — the room reads `NORMAL` (never hypoxic, never anywhere near oxygen toxicity) and CO2
stays under the safe threshold across a full ~2.8-hour idle session, and across the complete real
four-trip ore run played on top of it, candles and scrubber running throughout exactly as the real
block entities would. The candle was never the problem; the kit's tank was always the answer for
mining, and the kit's candles were always enough for the room — the two answers to two different
questions, both now actually verified rather than assumed.
