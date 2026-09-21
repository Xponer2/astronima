# System Design — Phase-Change Material Blocks (v0.6, closing the phase)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose the work into sub-parts
> and plan each before writing code (rule 10). Every test is a player scenario, never
> an assertion on a number the code just computed (rule 11).

Status: **built.** `sim/thermal/PhaseChangeMaterial` + `block/ParaffinThermalMassBlock`
+ `block/entity/ParaffinThermalMassBlockEntity`; `paraffin_wax` smelted from `sludge`;
PLAN.md's v0.6 line names this as the phase's last owed piece.

## 1. What this is, and is not

A phase-change material (PCM) stores heat the way a battery stores charge: not by
getting hotter, but by *changing state* at a fixed temperature. Real spacecraft and
electronics thermal control uses exactly this — a wax that melts absorbs a burst of
heat while barely warming, then gives that heat back over the next hour as it
re-solidifies. It is a real, cheap, passive way to flatten a temperature swing, which
is exactly PLAN.md's own line for this block: "the cheap way to survive machine heat
bursts before active cooling."

**It is not a heater and not a cooler.** Like `AmmoniaHeatPipeBlock` before it, it
moves no net energy in or out of a room over a full melt/freeze cycle — it only
changes *when* that energy arrives at the room's own instrument. A room that would
have spiked to 340 K for twenty minutes and dropped hangs at the melt point instead,
for as long as the block's own latent capacity lasts.

## 2. The real physics

Bulk paraffin wax, fully refined (the common commercial grade — candle wax, canning
wax): melts in the 46-68 °C range depending on refinement; this uses the commonly
cited figure for a fully-refined grade.

- `MELT_POINT_K = 331.15` (58 °C).
- `LATENT_HEAT_J_PER_KG = 200_000` — the standard cited figure for bulk paraffin's
  heat of fusion (constant across most engineering references; not tuned).
- `SPECIFIC_HEAT_J_PER_KG_K = 2100` — one blended figure for solid and liquid rather
  than two (paraffin's real solid/liquid Cp differ by under 10%, and nothing here
  would read differently at 10% either way — the same style of cut this mod already
  makes for Sabatier's token nickel, named rather than silently assumed).
- `DENSITY_KG_PER_M3 = 900` — stated for scale, not load-bearing on any formula below.

**Mass per block: 2.0 kg, a stated assumption.** The same honesty
`HeatPipeTransfer.CROSS_SECTION_M2` already uses for its own bore — nothing in-game
measures how much wax a placed block holds, so this names a real, physically modest
figure (2 kg of paraffin is a small sealed cartridge, about 2.2 litres at the density
above) rather than pretending a precise number was derived. It is chosen for the
*timescale* it produces (§5), and more blocks placed in one room simply add more of
it — a real, extensible answer to "I need more buffering," not a hidden cap.

## 3. Where the wax comes from

**Not the cracking tower.** `design/petrochemicals.md` §2 already argues, by name,
that the tower converts its whole charge to gas and tracks no solid residue — "a
byproduct item that then also needs its own consuming recipe is exactly the scope the
ordering principle already argues against." Reopening that call just to unlock this
block would be quietly overturning an argued decision, not building on it.

**A different, equally real process on the same raw feed.** Cracking needs enough
heat to break carbon-carbon bonds. Well below that temperature, gently heating the
same kerogen-bearing `sludge` renders out its lighter, waxy fraction without cracking
anything — real oil-shale retorting does exactly this at moderate heat, well short of
the temperatures full pyrolytic cracking needs. So `sludge` gets a second, ordinary
vanilla **smelting** (and blasting) recipe to `paraffin_wax`, the same
`CraftingTree.Cooking` shape already used for ore-to-ingot — not a new machine, not a
new mechanic, and not a claim about the cracking tower's own reaction, which is left
exactly as it was designed.

`sludge`, not `tholin_clump`: sludge is this mod's own "used, dirty, needs
reprocessing" organic stock, and rendering wax out of the used byproduct while the
clean clump still feeds the cracking tower is the more legible split of the two
existing feeds.

## 4. The block: a real thermal mass, not a gauge

`ParaffinThermalMassBlock` / `BlockEntity`, one real cube (unlike the heat pipe, this
is furniture, not plumbing — no axis, no "visible and slim" pipe shape needed, the
same call `AcousticFoam` and `PackedTailings` already made for their own equipment
blocks). Crafted from `paraffin_wax` at a crafting table, no third machine.

**State: one number, `meltFraction` (0..1), persisted on the block entity.** Ticks on
the same `Atmosphere.TICK_INTERVAL` cadence the heat pipe uses, reading whichever
room it touches via `Atmosphere.roomTouching(pos)` — the real API "how full-block
machines find their air" (`Atmosphere`'s own doc), checking all six neighbouring
faces for the one bordering a real room, because a full, solid cube (unlike the heat
pipe's own two-sided axis lookup, and unlike any open-air cell) is never itself part
of a scanned room. Nothing if none of the six borders one, the same shape
`Atmosphere.addHeatJoules` already falls back to for the same reason. Neither block
checks sealing explicitly; the room `roomTouching` lands on tracks a `RoomState` for
unsealed volumes too (relaxed by `ThermalRelaxation`, not `HeatBalance`), so a block
placed in one would compute its correction against a capacity figure that is not
really how that volume's own temperature moves. The heat pipe already carries this
same gap without a guard — named here rather than quietly fixed in one place and left
in the other.

> **A real bug this caught.** The first version called `roomAt(pos)` directly on the
> block's own position, the same mistake `roomTouching`'s own doc comment exists to
> prevent. It compiled, every unit test on the pure physics passed, and the block did
> nothing at all in the world: `roomAt` on a solid cell returns null, so every tick
> silently returned early. `scenario_paraffin_thermal_mass_holds_the_room_at_its_melt_point`
> (§6) caught it immediately — a hot room with the block ticking cooled by the exact
> same amount, to the tenth of a decimal place, as the same room with nobody ticking
> it at all. Exactly the failure rule 11 exists to catch: no unit test on
> `PhaseChangeMaterial` alone could have found this, because the bug was entirely in
> the one line connecting the model to the world.

**The correction, once a tick — read after `Atmosphere` has already stepped the
room's own temperature this tick:**

- If the room is now *above* the melt point and the block has not fully melted,
  clamp the room back to the melt point and convert the joules that overshoot into
  `meltFraction`, using the room's own real capacity
  (`HeatBalance.SHELL_CAPACITY_J_PER_K_PER_M2 * HeatBalance.hullAreaM2(volume)`) to
  translate "how far past the melt point" into "how many joules that was." If melting
  fully consumes less than the overshoot, the leftover joules are allowed through —
  the block is spent, and the room keeps rising.
- Symmetric on the way down: below the melt point with the block not fully frozen,
  clamp to the melt point and release stored latent heat as falling `meltFraction`,
  with the same leftover-passes-through rule once fully frozen.
- Otherwise (already on the correct side, or the block has no capacity left in that
  direction) — do nothing. This is the whole mechanism; there is no third case.

This is read from the room's *already-stepped* current temperature rather than
recomputed independently, the same acceptable one-tick approximation the heat pipe's
own reads already accept — `AmmoniaHeatPipeBlockEntity` does not attempt to run
before or after `Atmosphere`'s own per-room step either, and this project has already
decided that is close enough for a passive, periodic correction (§6).

**A real gauge, through the mechanism every other readable block already uses — not a
new one, and not skipped.** The first draft of this design argued the room's own gas
analyzer already covers it, the same way `AmmoniaHeatPipeBlock` gets away with no
gauge of its own. Rule 9 (`ArchitectureRulesTest`) said otherwise the moment this had
real persisted state: the heat pipe has none of its own to report — both its
"state" is really the two rooms' own temperatures — while `meltFraction` is this
block's own, and a player deciding whether to place a second one needs to know it
without a debug command. So `ParaffinThermalMassBlockEntity` extends
`ReadableBlockEntity` like every other gauge in the mod, publishing a `Reading`
whose fraction is **headroom, not fullness** — `1 - meltFraction`, the amount of
melting capacity still unspent — through `PlumbingReadings.paraffinThermalMass`.
Nominal while there is room left to melt, warning past three-quarters spent,
critical at fully melted with nothing left to absorb the next spike. No new block
model or texture-per-state was needed for this: the lamp-and-crosshair readout is
data-driven, the same one every machine in the mod already carries.

## 5. Why 2 kg — the timescale this produces

One worked machine (`HeatBalance.WORKED_MACHINE_W` = 250 W) run continuously, taken
as the whole net surplus for a worst-case estimate:

```
latent capacity = 2.0 kg * 200,000 J/kg = 400,000 J
melt time       = 400,000 J / 250 W ≈ 1,600 s ≈ 27 minutes
```

Long enough that a burst of work (finishing a batch, a few machines run together)
visibly buys real time before the room moves, short enough that leaving machines
running for a real session eventually spends it — matching the roadmap's own framing
of "the cheap way... before active cooling," not a permanent fix. A player who needs
more simply places more blocks: each one ticks independently and, in a shared room,
naturally serves as a relay — whichever block's own capacity is not yet exhausted
absorbs whatever the previous one this tick could not (§6).

## 6. Test plan (rule 12 — written before the tests)

Pure physics only — `PhaseChangeMaterial` is Minecraft-free (rule 1), so this is
directly unit-testable; the block entity's glue is not, the same gap
`AmmoniaHeatPipeBlockEntity` already has no dedicated test for.

1. **Below the melt point, nothing happens to `meltFraction`.** A temperature well
   under 331 K, any starting fraction, must return that same fraction unchanged and
   must not clamp the temperature to anything.
2. **Warming through the melt point banks the overshoot as latent heat, exactly.**
   Given a real capacity and a temperature above the melt point, the returned
   temperature must be exactly the melt point (while unmelted capacity remains) and
   the fraction delta must equal `(observedT - meltK) * capacity / (mass *
   latentHeat)` — an exact energy-conservation check, not just "some fraction moved."
3. **A block that is already fully melted lets the temperature straight through.**
   `meltFraction == 1.0` and a temperature above the melt point must return that
   temperature unchanged and the fraction unchanged — full latent capacity spent, no
   further clamping.
4. **Cooling is the exact mirror of warming** — same exactness check as #2, released
   rather than banked, symmetric around the melt point.
5. **A block that is already fully frozen lets cooling straight through**, the mirror
   of #3.
6. **Overshoot larger than the remaining capacity spends it all and lets the rest
   through** — `meltFraction` lands exactly at 1.0 (or 0.0 cooling), and the returned
   temperature is the melt point plus (or minus) exactly the leftover joules divided
   by the room's capacity, not silently clamped at the melt point forever.
7. **Mutation, performed and reverted:** flipping the overshoot condition from `>` to
   `>=` at the melt point itself turned out to change nothing at all — at exactly the
   melt point the implied overshoot is zero joules either way, so the two branches
   compute an identical result and no test (nor any real behavior) can tell them
   apart; kept as `>` since there is no reason to prefer either, and this is recorded
   here rather than left as an untested, silently-assumed boundary. The mutation that
   *is* real — flipping warming's own sign so an overshoot lowered `meltFraction`
   instead of raising it — was caught immediately by
   `warmingThroughTheMeltPointBanksTheOvershootAsLatentHeatExactly`'s own exact-delta
   assertion.

## 7. Deliberate simplifications, named

- **The block's own sensible heat (mass × specific heat ≈ 4,200 J/K) is not modelled
  separately.** Against a real room's hull capacity (hundreds of thousands of J/K,
  `HeatBalance.SHELL_CAPACITY_J_PER_K_PER_M2` over any room-sized hull area), 4.2 kJ/K
  is noise — the entire point of a PCM is that its *latent* capacity dwarfs its
  sensible one, and modelling both would add a term nothing would ever visibly move.
- **Order among multiple PCM blocks in one room is tick-order, not fair-share.**
  Whichever block entity happens to tick first this game tick gets first claim on
  the room's overshoot; a second block only sees leftover the first could not
  absorb. Over many ticks this behaves like a shared pool regardless (§5), and a
  fairness split would need every PCM block in a room to coordinate before any one
  of them could act — real coupling this mechanic does not need.
- **Read after `Atmosphere`'s own step, not before or synchronized with it** — the
  same one-tick-late acceptance `AmmoniaHeatPipeBlockEntity` already lives with.

## 8. What this does not do

No player-facing "too hot" penalty exists yet to survive — `ThermalVerdict` today
only ever names cold as worth flagging. This block's honest value right now is
narrower than the roadmap line's own drama suggests: it flattens what the gas
analyzer reads during a busy session, real and visible, but not yet a rescue from a
danger the game does not model. That danger — and "active cooling" — is a later
phase's to build; naming the gap here is what keeps this one honest rather than
presenting itself as more finished than it is.
