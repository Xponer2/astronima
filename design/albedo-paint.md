# System Design — Albedo Paint (v0.62, first half)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose the work into sub-parts
> and plan each before writing code (rule 10). Every test is a player scenario, never
> an assertion on a number the code just computed (rule 11).

Status: **built.**

PLAN.md's own line: "Albedo paint (TiO2): painted exterior blocks absorb far less
solar heat — surface bases stop cooking at noon. Visible white hull = progress you
can *see*."

## 1. The gap this closes

`HeatBalance` already models a room's heat *loss* in full: radiating to a 2.7 K sky
(quartic in temperature) and conducting into cold rock. What it has never modelled is
heat *gain from the sun* — a real, sizeable term for anything with a wall facing open
space. `PowerBalance.SOLAR_FLUX_W_PER_M2` (real: 1361 W/m² at Earth, inverse-square to
this belt's own 2.7 AU) already exists for the solar array; a bare hull sitting in
that same sunlight absorbs a real fraction of it too; nothing before this made that
fraction do anything to the room's own temperature.

## 2. The real physics

**Solar absorptivity, not emissivity.** A surface's response to sunlight and its
response to its own thermal infrared are two different material properties. Bare,
oxidized aluminum plate is a fair absorber of visible sunlight (real cited range
0.3-0.9 depending on treatment; this uses **0.5**, a defensible mid-figure for a
"machined, somewhat oxidized" hull) while radiating IR poorly (`HeatBalance`'s
existing `HULL_EMISSIVITY = 0.35`). White TiO2-pigmented paint is the opposite in the
visible band — real spacecraft white thermal-control paints commonly cite solar
absorptance around **0.12-0.25**; this uses **0.2** — precisely why it is painted
*white*, not because white "looks cooler."

**Deliberately not modelling the emissivity half.** A real TiO2 paint also raises IR
emissivity (commonly 0.85-0.92 against bare metal's ~0.35), which would mean painted
hull also *sheds* heat faster once inside `radiatedWatts`. Threading a second,
independent reason to touch `radiatedWatts`'s signature — already called from `step`,
`equilibriumK` and `Atmosphere.heatLossWatts`, and asserted against directly by a
dozen existing `HeatBalanceTest` cases — for a benefit PLAN.md's own line never asks
for ("absorb far less solar heat", not "shed heat faster") is exactly the scope this
mod's own ordering principle argues against. Named here rather than silently doubled.

**One representative sun reading per room, not per face.** `Shell.skyFraction()`
already treats every exposed face as an undifferentiated lump — no face is asked
which direction it points, so a wall facing away from the sun already reads as
"exposed" identically to one facing it. Solar gain keeps that same simplification:
one `SkyExposure.sunlightAt` reading, multiplied by the exposed shell's own area,
stands in for the messier truth that only the sun-facing faces are actually lit. A
per-face figure would need `RoomScanner`/`Shell` to retain real positions, which
their own docs already argue against keeping ("this is the geometry the thermal
balance needs and nothing else").

**Read from directly above the room, not a fixed world point.** The obvious-looking
shortcut — one fixed reference position, read once for every room on the asteroid —
was tried first and is wrong: `SkyExposure.hasClearSky` treats an *unloaded* chunk no
differently from a covered one, so a fixed point (world origin, say) would silently
read as unlit for every room built anywhere else on the body, while only rooms built
near that one point ever saw real sun. **An absolute height derived from
`AsteroidBody`'s own coordinates was tried second and is also wrong**, for a related
reason: it is meaningless the instant a room exists anywhere that is not that one
specific asteroid — the gametest suite's own dimension is not it, and this mod's
other sky code already names a vanilla-overworld placement as a real case to survive.
Chunks load as full vertical columns, so a point at the room's own (x, z), simply far
enough above the room's own cell to clear `AsteroidBody`'s full 160-block span
regardless of where inside it the room sits, is guaranteed already loaded (the room
itself, right below it, is being actively simulated) and is never blocked by the
room's own roof, which `SkyExposure.sunlightAt`'s existing occlusion check would
otherwise treat exactly
like a real ceiling.

## 3. What's independent of what

Wall composition is now a **2×2 matrix**, matching how `Shell` already keeps sealing
and insulation independent rather than folding them into one enum
(`BlockAccess.insulatedAt`'s own doc: "every future combination... needing its own
enum constant" is exactly the trap avoided here too):

|                | Bare              | Insulated                  |
|----------------|-------------------|-----------------------------|
| Unpainted      | `HULL_PLATE`      | `INSULATED_HULL_PLATE`      |
| Painted        | `PAINTED_HULL_PLATE` | `PAINTED_INSULATED_HULL_PLATE` |

Two new blocks, not a blockstate property on the existing two: this mod already
represents "insulated" as a *separate block* from "bare" rather than a property of
one block, so painted following the same shape is consistency, not a new pattern.
Retrofitting a blockstate property onto `HULL_PLATE`/`INSULATED_HULL_PLATE` would
touch two already-shipped, heavily-referenced blocks (existing recipes, tags, every
test and gametest that places them) for a benefit two new, purely-additive blocks get
for free.

**Crafted as an ordinary shapeless recipe off `titania`** — no new item, no new
machine. `titania` is already real, real-reachable (off the ilmenite chain), and
already has exactly one consumer (the polymerizer's catalyst); this is its second,
matching how `polyethylene` already stands in for a whole family of downstream
plastics rather than each earning its own precursor chain.

## 4. The threading

`Shell` gains a third, independent face count — `paintedFaces` — alongside
`exposedFaces`/`buriedFaces`/`insulatedFaces`, with `paintedFraction()` and an updated
`plusFace(buried, insulated, painted)`. `BlockAccess` gains `paintedAt(pos)`,
defaulted `false` for the same reason `insulatedAt` already is (existing map-backed
sealing tests are about enclosure, not heat, and must keep compiling unchanged).
`RoomScanner.scan` reads it at the same point it already reads `insulatedAt`.
`AirBlockKinds.paints(state)` is the real check (`PAINTED_HULL_PLATE` or
`PAINTED_INSULATED_HULL_PLATE`); `AirBlockKinds.insulates(state)` gains the second
block too, since `PAINTED_INSULATED_HULL_PLATE` is still insulated.

`HeatBalance` gains `BARE_SOLAR_ABSORPTIVITY`, `PAINTED_SOLAR_ABSORPTIVITY`,
`solarAbsorptivity(paintedFraction)` (an area-weighted blend, the exact shape
`uValue(insulatedFraction)` already uses for the identical reason: two wall kinds in
parallel, not averaged in series), and `solarWatts(areaM2, skyFraction,
solarAbsorptivity, sunFraction)`.

**No signature changed on any existing `HeatBalance` public method.** `step`,
`radiatedWatts` and `equilibriumK` are untouched — a dozen existing `HeatBalanceTest`
cases keep asserting exactly what they always did. `Atmosphere.relaxTemperature`
computes `solarWatts` itself and folds it into the *same* `heaterWatts` figure it
already builds from `pendingHeatJ`, before that combined number reaches `step` — solar
gain arrives at the model exactly the way a worked machine's heat already does,
through the one input channel `step` has always had. `room.lastSupplyWatts` is set
*after* folding solar in, so the instrument a player reads (`ThermalVerdict`, the gas
analyzer) reports the real total driving the room, not just the machine half of it.

`SkyExposure` is untouched — `sunlightAt(level, pos)` is called exactly as it already
was, just from a new caller, at the per-room position §2 derives. Still exactly one
place that answers "how much sun, right now" — the question turned out to be about
*where* to ask it, not about needing a second way to ask.

## 5. Test plan (rule 12 — written before the tests)

1. **A bare and a painted absorptivity blend to the real, cited constants at their
   extremes, and linearly between.** `solarAbsorptivity(0.0) == BARE_SOLAR_ABSORPTIVITY`,
   `solarAbsorptivity(1.0) == PAINTED_SOLAR_ABSORPTIVITY`, and a value at 0.5 is their
   exact mean — the same three-point shape `HeatBalanceTest` already checks `uValue`
   with.
2. **Solar watts scale with every real input it should, and vanish when any one of
   them is zero.** Doubling area doubles the watts; zero sky fraction, zero sun
   fraction, or zero absorptivity each zero it out on their own — a room fully buried
   at local midnight gains nothing, which is the whole point of it being a *solar*
   term and not a second, disguised heater.
3. **A painted room's own real heat balance settles cooler in full sun than the
   identical bare one, and identically to it at night.** Not a unit check on
   `solarWatts` alone — a real `HeatBalance.step` loop, bare vs. painted `Shell`,
   otherwise identical, run to equilibrium in daylight; the painted one must settle
   at a real, lower steady temperature. At `sunFraction = 0` the two must settle
   identically, because paint that still mattered with no sun up would be modelling
   something else by accident.
4. **`RoomScanner` actually tells a painted neighbour apart from a bare one**, the
   same shape `ShellTest` already proves for `insulatedAt` — a map-backed
   `BlockAccess` reporting `paintedAt` true for some boundary cells must produce a
   `Shell` whose `paintedFraction()` reflects exactly those faces, independently of
   whichever other faces are separately insulated.
5. **A real gametest**: two identical sealed rooms, one built of `PAINTED_HULL_PLATE`
   and one of plain `HULL_PLATE`, both exposed and both fed the same steady heat with
   the asteroid's own sun forced up — the painted room's real, in-world temperature
   must end up measurably lower. Player-observable (rule 11), not a second copy of
   test #3's own arithmetic.

## 6. Two design mistakes, caught before and after it shipped

**The first: one fixed world position for every room.** It compiled, and it would
have worked flawlessly in exactly one place: near that fixed point. Everywhere else,
`SkyExposure.hasClearSky` would have read the unloaded chunk at that fixed position
as covered — the same as a real roof — silently zeroing solar gain for every room a
player actually builds, since almost none of them sit at world origin. Caught by
re-reading the design's own reasoning before wiring it, rather than by a test — a
gametest fixed at one position could easily have passed by accident the same way the
bug would have.

**The second: an absolute height derived from `AsteroidBody`'s own coordinates,
in its place.** Real for the asteroid itself, and wrong the moment the reading is
taken anywhere else — which turned out to be immediately, in this mod's own gametest
suite, which does not run in `ModDimensions.ASTEROID_LEVEL` at all. This one *was*
caught by a test, just not the one built for it:
`scenario_burying_a_habitat_keeps_it_warm` — an existing, unrelated, foundational
test with no idea albedo paint exists — started failing, because its own "exposed"
room was quietly gaining real solar watts in the gametest's own dimension while its
"buried" room could not. Chasing why turned up that the reference height was
computing a position with no relationship to where the room the gametest actually
built was, in a dimension where `AsteroidBody`'s own numbers describe nothing real.
Fixed by making the reference height relative to the room's own cell (§4) instead of
to a specific body's coordinates — correct in the asteroid, correct in a gametest,
and correct in whatever other dimension a sealed room ever turns up in.

**Getting `coolOneHabitat`'s own gametest back to "pure loss" took two more tries.**
Forcing real midnight looked like the obvious fix until MC 1.26 turned out to have
replaced the classic day-time API with a new `world.clock` package this mod does not
otherwise touch — a real API surprise, not a design question. `SkyEventOverride`'s
occultation control was tried next and is the same shape as the bug itself: it only
applies inside `ModDimensions.ASTEROID_LEVEL`, and a gametest's own dimension is not
it. What actually worked needed neither: a real, solid roof, placed high above the
test habitat and wide enough to cover every cell the room's own iterator could ever
pick, sitting inside the reference height's own 64-block occlusion scan — physically
blocking the one query the mechanic makes, which no dimension, clock API, or override
system can get in the way of.

## 7. Mutation, performed and reverted

Two real mutations, each caught and then undone:

- **Swapped `solarAbsorptivity`'s blend** (`BARE * painted + PAINTED * (1 - painted)`,
  the two terms' own fractions exchanged). Caught immediately by both
  `solarAbsorptivityBlendsTheTwoRealFiguresLinearly` (the two end-point assertions
  flip) and `aPaintedRoomSettlesCoolerThanABareOneInFullSunAndIdenticallyAtNight`
  (the painted room settled *hotter* than the bare one in full sun).
- **`Shell.plusFace` counted a painted face's contribution from `insulated` instead
  of `painted`.** The first version of `paintingPartOfAShellCountsInProportion...`
  used one painted wall and one insulated wall and still passed under this mutation
  — a real, right-number-for-the-wrong-reason miss, because both fractions still
  came out as 1/6 regardless of which flag actually drove which count. Rewritten to
  use two painted walls against one insulated wall (§5.4) specifically so the two
  counts are numerically distinguishable; the same mutation then failed immediately,
  reporting `1/6` where `2/6` was expected. Recorded here because the near-miss is
  the more useful fact than the eventual pass: a mutation test that cannot tell two
  properties apart is not really testing that they are independent.

## 8. Deliberate simplifications, named

- **No per-face sun direction** (§2) — the whole exposed shell is treated as equally
  lit, the same simplification `skyFraction` itself already makes for radiative loss.
- **No emissivity change from paint** (§2) — solar absorptivity only; a real second
  effect this mod chooses not to model, named rather than silently doubled.
- **No binder chemistry for the paint itself** — `titania` (the pigment) stands in for
  the whole coating, the same cut `polyethylene` already makes for mylar/kapton/foam:
  a family of real, different materials sharing one crafting stock because the
  difference is not one a player can act on.
- **Two new blocks, not a blockstate property** (§3) — additive, zero risk to the two
  already-shipped hull blocks and everything that already references them by identity.
