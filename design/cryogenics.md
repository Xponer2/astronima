# System Design — Cryogenics (v0.65)

> **Before working from this document:** re-read PLAN.md rules 1, 7, 8, 9, 12, 13, 17, 26, 46
> (rule 1: sim first; rule 7: instrument ships with hazard; rule 8: name simplifications; rule 9:
> stateful blocks are readable; rule 12: plan the test before writing it; rule 13: same door the
> player uses; rule 17: the player wires it up; rule 26: saving is not sending; rule 46: a parallel
> model needs its own tests, not borrowed constants).

Status: **built.** Sim layer, `/astronima cryo`, the real dewar/cryocooler/freeze-dryer blocks,
BLEVE, and every datagen/reachability/JEI/lang site are all in and green (`compileJava`,
`compileTestJava`, `test`, `runData`, `runGameTestServer` all pass — two new gametests, both
mutation-verified). Not yet checked in a running client (`runClient`), same honest gap every
machine phase in this mod carries until the player does that pass. PLAN's own line: *"Stirling
cryocooler (power-hungry) →
LOX/LN2/LH2 storage as liquids (dense storage, rocket-grade); silica aerogel (autoclave) as the
top insulation tier. BLEVE: an uninsulated or heat-soaked cryo tank boils and mechanically
explodes — energy from real vapor-expansion math, testable in sim. N2 liquefaction gives the
jetpack (moved here from v0.8) its propellant economy."*

## 0. Scope decision, stated up front

Three things ship this phase: **liquefaction** (a cryocooler that turns network gas into stored
liquid), **storage with a real failure mode** (a dewar that boils off, over-pressurises, and can
BLEVE if neglected), and **aerogel** (an insulation upgrade that changes how long that takes).
Two things named in the PLAN line do **not** ship, and are deferred with reasons rather than
silently dropped:

- **The jetpack.** It does not exist yet — no suit slot, no item, nothing in `sim/suit` claims it.
  "Gives the jetpack its propellant economy" presupposes a jetpack to give it to. Wiring N2 output
  to a mechanic that has no consumer would be rule 13's own failure mode (a value nothing draws).
  LN2 ships as a real, storable, plumbable substance; the jetpack is v0.8's to build and can spend
  it then.
- **The autoclave.** PLAN says aerogel comes from an autoclave — the classic Kistler supercritical-
  CO₂ process. This mod has no supercritical CO₂ vessel and building one to make one item would be
  a machine built to serve a single recipe. §5 below uses a real, published, *different* process
  that needs nothing this mod does not already have.

## 1. The real physics

### 1.1 Liquefaction — a reversed heat engine, not a switch

A cryocooler is a refrigerator: it moves heat from something already cold (the gas being
liquefied) to something warmer (the room), and moving heat backwards costs work. The absolute
floor on that cost is the Carnot coefficient of performance:

```
COP_carnot = T_cold / (T_hot - T_cold)
```

Liquefying one mole of a gas starting at room temperature costs the heat needed to cool it from
room temperature to its boiling point (**sensible heat**, `Cp_gas * ΔT`) plus the heat needed to
condense it there (**latent heat**, `L`). A real small Stirling cryocooler reaches perhaps
10–30 % of Carnot — friction, imperfect regeneration, real gas behaviour all take a cut. This mod
declares **15 %** (`Liquefaction.REAL_EFFICIENCY_FRACTION`), the low-to-middle of that published
range, because PLAN calls this machine "power-hungry" and the honest floor on refrigeration cost
earns that word better than a tuned number would.

```
electricalEnergyPerMoleJ = (Cp_gas * (T_room - T_boil) + L) / (COP_carnot * 0.15)
```

**Why this machine draws power unconditionally, breaking "faster, never better" (design/power.md
§P8's own contract).** Every other machine in this mod can be hand-cranked, slower, because a
human can supply the same *kind* of work a motor does — turning a shaft, working a bellows.
Nothing about continuous refrigeration is like that: sustaining even a small cryocooler's duty
cycle for hours needs several hundred watts running continuously, and no human sustains that for
longer than a few seconds. There is no honest "hand-cranked cryocooler" the way there is an
honest hand-cranked crusher — sustained mechanical refrigeration has never once been built by
hand in the real world, for exactly this reason. So the cryocooler is the first machine in this
mod for which power is **required**, not a speed bonus, and it is named here rather than left to
be discovered as an inconsistency.

### 1.2 Boil-off — the same heat leak that already governs a habitat

`design/thermal.md` T1 already establishes that an object in vacuum loses or gains heat by
conduction to whatever it touches, `U * A * ΔT`. A cryogenic dewar is the same law at a much
colder set point: heat leaks **in** from the room (warmer than the liquid, always, since the
liquid sits at 20–90 K and a workshop sits at 200–300 K), and every joule that arrives has
nowhere to go but into boiling some liquid, because the whole point of a liquid held below its
own boiling point is that any heat it receives goes straight into the phase change rather than
raising its temperature:

```
heatLeakWatts = U * A * (T_room - T_boil)
molesBoiledOffPerTick = heatLeakWatts * dt / L
```

The tank's own two constants: `TANK_SURFACE_AREA_M2 ≈ 7.67` — the surface area of a **sphere** of
`PressureVessel.TANK_VOLUME_M3` (2 m³), via `A = (36π V²)^(1/3)`. A sphere minimises surface area
for a given volume, so a real cylindrical dewar of the same capacity leaks *more*, never less —
this simplification errs toward the player, and says so. `DEWAR_U_VALUE = 0.30` W/m²K is a real
vacuum-multilayer-insulated dewar's effective performance (published range 0.05–1 W/m²K depending
on build quality; 0.30 is the honest middle for something built in a workshop, not a national
lab).

**And the heat has to come from somewhere.** `CryoTankBlockEntity` removes the same joules from
its own room's heat balance that it adds to the boil-off — an open dewar is a real, if expensive,
air conditioner. This is not a bonus feature bolted on; it is what conservation of energy already
requires once `design/thermal.md`'s heat balance and this tank's boil-off both exist in the same
room.

### 1.3 Vessel failure — a dewar is not a gas cylinder, and needs its own numbers

`sim/pipe/PressureVessel` already has a working-pressure/burst-pressure/`Condition` model — but
its constants (3000 kPa working, 7500 kPa burst) describe a compressed-gas cylinder built to take
that load. A cryogenic dewar is built light for insulation and weight, not pressure: real LN2/LOX
dewars carry a spring relief valve around 150–250 kPa gauge and a burst disc well under a
megapascal. Reusing the gas-cylinder numbers here would also be **physically wrong** in a way that
breaks the BLEVE model below: nitrogen's real critical pressure is 3396 kPa, and once total
pressure exceeds a species' critical pressure there is no liquid/vapor boundary left to flash —
the compressed-gas burst threshold sits *above* the point where "liquid nitrogen" stops meaning
anything. So this phase declares its own thresholds (`sim/cryo/CryoVessel`), independent of
`PressureVessel`, and rule 46 applies: same shape, own constants, own tests.

```
CRYO_BURST_KPA    = 600.0   (absolute)
CRYO_WORKING_KPA  = 240.0   (burst / 2.5, the same safety factor PressureVessel already uses)
```

600 kPa sits safely under every relevant critical pressure (N₂ 3396, O₂ 5043, H₂ 1296 kPa) with
margin to spare, which the mutation-tested guard in §7 checks directly rather than trusting the
arithmetic once.

### 1.4 BLEVE — the flash fraction is a real, published formula

A Boiling Liquid Expanding Vapor Explosion happens when a vessel holding liquid **above** its
normal (1 atm) boiling point ruptures: pressure collapses to ambient instantly, the liquid is now
superheated relative to the new, lower boiling point, and the only way it can shed that excess
heat is to flash some of itself to vapor immediately. The fraction that flashes is standard
industrial hazard-analysis arithmetic, not invented for this mod:

```
flashFraction = clamp(Cp_liquid * superheatK / L, 0, 1)
explosionEnergyJ = liquidMoles * flashFraction * L
```

`superheatK` — how far above 1-atm boiling point the liquid's saturation temperature has climbed
at the failure pressure — comes from the **Clausius–Clapeyron relation**, the real thermodynamic
law connecting a substance's boiling point to pressure, rather than a per-species magic number:

```
T_sat(P) = 1 / (1/T_boil - (R / L) * ln(P / P_atm))
superheatK = T_sat(P_failure) - T_boil
```

At `CRYO_BURST_KPA`, this gives real, checkable superheats: **≈20 K** for LN₂, **≈22 K** for LOX,
**≈10 K** for LH₂ — all comfortably below each species' critical temperature (§7 guards this).
Converting the released energy to an in-world explosion uses the real TNT-equivalence constant
(`4.184 MJ/kg`) and a cube-root blast-scaling law (real explosions scale with the cube root of
energy, not linearly), capped so a full tank cannot exceed a bounded, tested maximum — dangerous,
never world-ending.

## 2. What is simplified, and said so (rule 8)

- **Fixed headspace, not a shrinking one.** A real dewar's vapor space grows as liquid is drawn
  down. Tracking that would need the vessel's `RoomState` volume to change every tick, and
  `RoomState.setVolumeBlocks` takes an integer block count — a fractional true ullage (a few tenths
  of a cubic metre) rounds to zero and produces a divide-by-zero pressure. So the vapor headspace
  is modelled as the **full 2 m³ vessel volume**, unconditionally. This is not free of consequence:
  it makes pressure rise *slower* than the true physics (more volume to expand into than a real
  part-full dewar has), which is the safe direction to be wrong in, and it means a freshly-filled
  tank and a nearly-empty one pressurise at the same rate rather than the freshly-filled one being
  the most dangerous point, which real cryogenic practice would predict. Named rather than hidden.
- **Freeze-drying, not supercritical extraction, for aerogel** — see §5, and §0 above.
- **One dewar, one cryogen.** A tank commits to whatever species it is first filled with (`Cryogen`
  field, null until first fill) and a cooler refuses to liquefy a different species into an
  already-committed tank, naming the mismatch rather than silently mixing phases that do not mix
  in reality either.
- **Constant-pressure specific heat for the vapor**, not a real equation of state near the
  triple point. This mod's whole atmosphere model already assumes ideal-gas behaviour
  (`GasMixture`/`RoomState`); cryogenic vapor at these temperatures deviates from ideal-gas more
  than room-temperature air does, and this phase inherits that existing simplification rather than
  fixing it just here.

## 3. What is not simplified

The Carnot floor, the Clausius–Clapeyron relation, the flash-fraction formula, and the real
per-species constants (boiling point, latent heat, liquid density, liquid and gas specific heats,
critical temperature and pressure) are the genuine published values for N₂/O₂/H₂, not
tuned-to-feel-right numbers. `Cryogen`, `Liquefaction`, `BoilOff`, `CryoVessel` and `Bleve` are all
Minecraft-free (rule 1) so every one of these can be checked against a hand-worked value in a unit
test, the same way `HeavyWaterCascade`'s isotope ratio was.

## 4. Threading

```
sim/cryo/Cryogen.java       — LN2/LOX/LH2: real constants, no logic
sim/cryo/Liquefaction.java  — Carnot COP, energy-per-mole, moles-liquefied-for-available-watts
sim/cryo/BoilOff.java       — heat leak, moles boiled off per tick
sim/cryo/CryoVessel.java    — this phase's own Condition/classify (rule 46 — not PressureVessel)
sim/cryo/Bleve.java         — Clausius-Clapeyron superheat, flash fraction, explosion energy/TNT-eq
```

`CryoTankBlockEntity extends GasTankBlockEntity` — its headspace (vapor, pressure, network
plumbing, client sync, fill port) is a `GasTankBlockEntity` for free; this phase adds `liquidMoles`,
a nullable `Cryogen`, an `aerogelWrapped` flag, and a real ticker (the base class has none) that
runs `BoilOff` and `CryoVessel.classify` every `Atmosphere.TICK_INTERVAL` and detonates on
`CryoVessel.Condition.BURST`. Extending rather than re-implementing means `PipeNetworks`' existing
`instanceof GasTankBlockEntity` flood-fill picks up a cryo tank automatically — a player plumbs a
valve to vent boil-off exactly the way they already plumb any other vessel, and that plumbing *is*
the counter to the hazard (rule 7): nothing new to teach, the airlock/tank/valve grammar this mod
already has is the whole answer to "how do I not BLEVE".

`CryoCoolerBlockEntity` — a bespoke continuous-process block entity mirroring
`CombustionGeneratorBlockEntity`'s shape (self-owned tick counter at `Atmosphere.TICK_INTERVAL`,
not `getGameTime() % interval`, for gametest drivability) but inverted: it is a power **consumer**
(draws watts via `CableNetworks`/`PowerRun`, like `ProcessingBlockEntity`'s low-level draw, but at
its own physically-computed wattage rather than the fixed `WORKED_MACHINE_W`), draws gas from the
room it stands in, and requires a `CryoTankBlockEntity` bolted to one of its faces — the same
"vessels touching it" convention `design/power.md` §P9 already uses for the fuel cell, not a new
commissioning/binding step (rule 17 governs *ambiguous intent*; a single-tank adjacency has none).

`FreezeDryerBlockEntity` — a `ProcessingMenu.Kind` machine, one feed slot (`baked_silicate`) and one
product slot (`silica_aerogel`), unpowered (freeze-drying is passive once cold and evacuated) —
mirrors `HeavyWaterCellBlockEntity`'s single-feed/single-product shape almost exactly. `canRun()`
requires both an adjacent `CryoTankBlockEntity` holding LN2 and `Atmosphere.readingAt(pos)` showing
real exterior vacuum (`reading == null || reading.openToSpace()`, gated by
`atmosphere.outsideIsVacuum()` — the same pair every existing vacuum check in this codebase
inlines).

## 5. Aerogel — the real alternative to supercritical drying

Silica aerogel's textbook process (Kistler, 1931) dries a silica gel under supercritical CO₂ so the
gel's pores never cross a liquid–vapor interface, which is what collapses them under ordinary
evaporation. **Freeze-drying is the real, published, industrially-used alternative** specifically
because it avoids the same collapse a different way: freeze the pore liquid solid, then let it
**sublime** directly from solid to vapor under hard vacuum — no liquid phase, no surface tension,
no collapse. The product (sometimes called a "cryogel") is chemically the same low-density silica
network, with somewhat higher shrinkage than the supercritical route — a real, documented
trade-off, not a fabricated one.

This mod already has both ingredients this route needs and nothing the supercritical route would:
**LN2** to freeze the gel's water, and **real hard vacuum**, free, the instant a block sits outside
a sealed room. `BAKED_SILICATE` (anhydrous SiO₂ tailings, already a v0.33 by-product) is rehydrated
into a gel with water, frozen against an adjacent cryo tank's LN2, and left in vacuum for the
sublimation timer. `AEROGEL_WRAPPED_U_VALUE = 0.05` W/m²K reflects a real high-performance
vacuum-jacket-plus-aerogel dewar (aerogel's own conductivity is ≈0.013–0.02 W/m·K; a hand-wrapped
layer does not reach a full second vacuum jacket's performance, so this is the honest middle rather
than aerogel's own best-case number).

## 6. Test plan (rule 12 — written before the tests)

| Variant | Covered |
|---|---|
| Room hotter than boiling point (normal case) | heat leak positive, boil-off proceeds |
| Room at or below boiling point | heat leak clamped to zero, no boil-off, no negative moles |
| Empty tank (`liquidMoles == 0`) | boil-off is a no-op, no divide/negative |
| Full tank left unvented | pressure climbs monotonically toward `CRYO_BURST_KPA` |
| Tank vented (a valve on its network) | pressure held below working, matching how a real relief
  valve is the whole answer |
| `CryoVessel.classify` at exactly working / exactly burst | boundary values land in the right band |
| BLEVE at `CRYO_BURST_KPA` for all three species | superheat and flash fraction both real,
  positive, and each species' saturation temperature at burst stays below its own critical
  temperature (the guard for §1.3's whole argument) |
| Zero liquid at burst (a burst headspace with no liquid left) | explosion energy is zero — a
  vented-empty tank does not explode just because its gauge is red |
| Cooler with no power / no gas / no bound tank / wrong-species tank | each names its own fault,
  none silently do nothing (rule 18) |
| Cooler COP as room temperature varies | monotonic — a colder room liquefies faster per watt,
  never the reverse |
| Aerogel-wrapped vs bare tank, same room, same fill | aerogel boils off strictly slower — the
  purchasable claim, checked end to end |
| Freeze dryer indoors (sealed room) vs in real vacuum | only progresses in vacuum; a sealed,
  breathable room — even a cold one — never finishes it |
| Player-scenario (rule 11): plumb a cooler to a tank, run it, watch liquid accumulate and the
  room's own temperature fall as the cooler works | the end-to-end claim, entered through the same
  tick the game actually drives |

**Deliberately left uncovered:** real player death from a BLEVE explosion's damage — the harness
limits in `reference-gametest-harness-limits` (no gametest player takes real damage) apply here
exactly as they do to barotrauma; the explosion's *energy* and *trigger condition* are unit-tested,
and that `level.explode` is actually called is asserted structurally, per rule 14.

## 7. Mutations to prove (rule 12)

- Change `REAL_EFFICIENCY_FRACTION` from 0.15 to 1.0 (impossible, but plausible-looking) — the
  cooler's rated wattage should then finish a batch far faster than the real-efficiency test
  asserts; confirms the efficiency haircut is load-bearing, not decorative.
- Change `CRYO_BURST_KPA` from 600 to 4000 (above nitrogen's real critical pressure) — the
  below-critical-temperature guard must fail, proving that guard is actually reading the burst
  constant rather than a hardcoded number.
- Delete the room heat-balance subtraction in boil-off — the "a boiling dewar cools its room"
  scenario must fail, proving conservation of energy is wired, not just computed and discarded
  (rule 11's own check).
- Restore each mutation after confirming red.

## 8. Phasing

Sim layer (`Cryogen`, `Liquefaction`, `BoilOff`, `CryoVessel`, `Bleve`) and `/astronima cryo`
first — rule 13's honest first consumer, same role `/astronima heavywater` played before the real
cell existed. Then `CryoTankBlockEntity`/`Block`, then `CryoCoolerBlockEntity`/`Block`, then the
freeze dryer and aerogel chain, then every datagen/reachability/JEI site, then gametests. Verified
by `./gradlew compileJava compileTestJava test`; `runClient` remains the player's own check per
rule 4, recorded in `PLAYTEST.md`.
