# System Design — Ammonia Heat Pipes (v0.6, adopted addition)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose the work into sub-parts
> and plan each before writing code (rule 10). Every test is a player scenario, never
> an assertion on a number the code just computed (rule 11).

Status: **built.** `block/AmmoniaHeatPipeBlock` + `block/entity/AmmoniaHeatPipeBlockEntity` +
`sim/thermal/HeatPipeTransfer`; PLAN.md's v0.6 line names it as shipped.

PLAN.md's own line: "high-conductance heat transfer blocks (NH3 pockets gain an
industrial use)." Two real things to get right: what a heat pipe actually is
physically (not a stronger radiator, not a second furnace — a *conduction* multiplier
between two places), and where the ammonia this mod already scatters into the world as
a rare, useless gas pocket (`GasPockets.java`) finally goes.

## 1. What a heat pipe is, and is not

A heat pipe is not powered, not a machine with a dial, and not a source of heat. It is
a **passive conductor**, sealed and charged once with a working fluid that evaporates at
the hot end and condenses at the cold end, moving far more heat per unit area than a
solid conductor of the same size. It does not care which end is which — real heat
pipes are frequently bidirectional — and it does not create or destroy heat, only
moves it from wherever is hotter to wherever is colder, faster than the bare wall
between them would.

**Real numbers, not invented ones.** A published ammonia-based flat loop heat pipe
(additively manufactured, spacecraft-representative) measures an *effective* thermal
conductivity of 6050–7730 W/(m·K) across −45 to 20 °C — one to two orders of magnitude
above solid copper (~400 W/(m·K)) and far above a bare encapsulated conduction plate
(~550 W/(m·K)). That is the real reason spacecraft use them rather than thicker metal:
mass matters, and a heat pipe moves the same heat for a fraction of the material.

## 2. The geometry: an axis, not a network

`HeatBalance`'s own room model already treats a room's shell as one lumped area with
one U-value — there is no per-wall-segment detail to hook a "which two walls does this
pipe connect" question into, and inventing one would be a much larger change than this
feature is worth. The honest fit is the same one `GasValveBlock` already uses for a
different two-sided fitting: an **axis**. A heat pipe block placed in a wall reads
whichever two rooms sit on either side of it along that axis
(`Direction.get(POSITIVE/NEGATIVE, axis)`, exactly `GasValveBlock`'s own
`axisFromNeighbours`), the same slim, pipe-shaped `VoxelShape` convention the gas
fittings already use rather than a full cube (rule: visible and slim).

**Real transport, not instant equalization.** Unlike gas, which genuinely does
equalize across a connected volume, a heat pipe moves a *rate* of heat — watts, not an
instant temperature average. Each tick it computes

```
Q (W) = k_eff * crossSectionM2 * (T_hot - T_cold) / lengthM
```

with `k_eff` the real ammonia figure above, `lengthM = 1` (one block, the same "1 block
= 1 m" scale `RoomState.volumeM3()` already assumes), and `crossSectionM2` a real,
modest heat-pipe bore (order 0.001 m², ~36 mm across — stated as a real assumption,
not measured from anything in-game, because nothing in-game specifies pipe diameter
anywhere else either). At a 50 K difference — a warm machine room against an exposed
cold one — that is on the order of 300 W: comparable to one worked machine
(`HeatBalance.WORKED_MACHINE_W = 250`), which is the right order of magnitude for
"worth building" without silently trivializing the whole thermal game. The heat this
tick moves comes out of the hot room's own effective heat content
(`HeatBalance.SHELL_CAPACITY_J_PER_K_PER_M2 * hullAreaM2(volume)`, exactly the
capacity `HeatBalance.step` already uses) and goes into the cold room's, so both ends
answer to the same real heat-capacity model every other thermal number in this mod
already does — no separate accounting invented for this one block.

**Two different rooms only.** If both ends resolve to the same `RoomState` (its own
`id()` — the pipe is inside one room, not bridging two), or either end has no sealed
room at all, the pipe does nothing that tick — real and named, not a special
`WorkState` (a passive block has no work bar to report a state on).

## 3. Where the ammonia comes from, and where it goes

`Gas.AMMONIA` already exists; `GasPockets.java` already scatters it into the world at
low odds as a mined hazard pocket with zero use once found. The gas-pump/tank set
(`design/plumbing.md`) is already gas-agnostic — a tank already stores whatever
`GasMixture` a pump fills it with, ammonia included, with no new plumbing code needed
for that step.

**A canister, mirroring the one portable-fill precedent this mod already has.**
`EmptyOxygenTankItem` fills from ambient room gas: right-click a sealed room, real
moles come out of the room's own mixture, refused if the room cannot spare it. An
`AmmoniaCanisterItem` (empty → filled) does the identical thing for `Gas.AMMONIA`
instead of `Gas.OXYGEN` — same mechanic, same honesty about the room actually losing
what the canister gains, no new pattern invented.

**Charged once, not consumed continuously — and that is a chemistry decision, not a
convenience.** A real heat pipe's working fluid is sealed inside it forever; it is not
a reagent a machine burns through per batch the way Sabatier's CO2 or the acid plant's
SO2 genuinely are. The filled canister is the crafting recipe's own ingredient — one
canister builds one heat pipe, "charging" it — and the block draws nothing from any
room while it operates. Giving it a per-tick ammonia cost "for consistency" with the
loop's own catalyst machines would be exactly the mistake `design/chemistry-loop.md`
§2 already refused for the water electrolyzer: inventing a consumed part a real process
does not need.

## 4. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | a pipe joining two rooms at a real temperature difference; a pipe joining a room to itself (both ends resolve to one `RoomState`); a pipe with one end open to space or unsealed; an ammonia canister filled from a real pocket vs. attempted on a room with too little ammonia to spare |
| **Player behaviours** | mine into a rare NH3 pocket, fill a canister from the room it vented into, craft a heat pipe with it, build it into the wall between a hot machine room and a cold exposed one, watch both rooms' temperatures move toward each other over real time |
| **World events** | one side's room losing its seal mid-transfer; the two rooms' temperatures crossing over (which side is "hot" changes) |
| **Expected** | heat moves from the real hotter room to the real colder room, in real watts derived from the stated formula, never invented from nothing; a same-room pipe does nothing; the canister drains real ammonia moles from the room it filled from, exactly as `EmptyOxygenTankItem` already does for oxygen |

**Mutations planned:** swap `T_hot - T_cold` for `T_hot` alone → a pipe between two
identical-temperature rooms starts moving heat where none should flow, and the
same-temperature-does-nothing row goes red; drop the same-room `id()` guard → a pipe
built inside one room (not bridging two) starts moving heat into itself, which a
conservation check catches as heat appearing from nowhere; swap the capacity source
from each room's own `hullAreaM2`-scaled heat content to a flat constant → the
transfer rate stops depending on room size, which the real-numbers test disproves
directly against `HeatBalance`'s own capacity formula.

## 5. Deliberate simplifications, named

- **A fixed real cross-section, not a player-chosen pipe size.** Real heat pipe design
  trades bore against transport capacity; this mod does not model pipe sizing anywhere
  else (`GasPipeBlock` is one fixed bore too), so one fixed, real, stated cross-section
  is the honest match for the rest of the plumbing set rather than a new lever this
  block alone would have.
- **No dry-out failure mode.** Real heat pipes have a maximum heat flux beyond which
  the working fluid cannot keep cycling and the pipe's effective conductivity
  collapses. Untracked here — the formula's own `ΔT`-proportional output already caps
  itself to reasonable numbers at the temperature differences this mod's own thermal
  model produces, and a hard failure state with no repair path would be a hazard with
  no instrument, which rule 7 refuses.

## 6. What this does not do

Phase-change material blocks (paraffin, absorbing thermal spikes by melting) are the
other named "adopted addition" for v0.6 and are not designed here — they answer a
different question (buffering a *transient* heat load) from the one this document
answers (moving *steady* heat between two places), and PLAN.md's own "machine heat
burst" they are meant to survive is not a hazard this mod's sim produces yet. Naming
that gap is what keeps this document from quietly presenting itself as the whole of
v0.6's remaining adopted-additions scope.
