# System Design — The Hostile Rock II (v0.8)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose into leaf plans before code
> (rule 10). Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Name every simplification (rule 8).

Status: **Part A (solar storm forecasting) built and gated; Parts B (micrometeorites), C
(triboelectric charging) and D (structural blowouts) surveyed at leaf-plan level and deliberately
deferred** — the same "split into real parts, build the smaller ones first" shape
`design/gravity-debt.md` §0 already used. Checked against the real source tree, not memory, on
2026-09-19.

## 0. Why split, and what the real source tree already has

PLAN.md's own v0.8 text bundles four genuinely separate real systems under one heading — a
predictive instrument, a new hazard, a new electrical mechanic, and a new structural-integrity
check — plus a fifth bullet ("EVA suit as equipment") that is not new work at all: the suit
already exists as full real equipment (`item/EvaSuitItem.java`, `sim/suit/*`), so this document
does not re-plan it.

Two real, load-bearing discoveries from surveying the source tree before writing any of this:

- **`sim/sky/FlareSchedule.java` already makes flares fully deterministic and forecastable.**
  `nextFlareStart(afterTick, seed)` already exists and is already used by the `/astronima sky`
  debug command's own live readout. Part A below is not a new prediction algorithm — it is a
  survival-obtainable instrument exposing an already-computed real fact, the same "wiring, not a
  new decision" shape `design/gravity-debt.md` §4b already used for `Chronics.tick`.
- **`sim/sky/ImpactSchedule.java` / `sky/ImpactFlashEvents.java` already implement a meteoroid
  impact event — but a deliberately distant, decorative one.** `design/sky.md` §3 is explicit that
  this event's whole point is a silent flash at the horizon (40–90 blocks away, its own
  `IMPACT_SEED = 20260812L`), teaching "no meteor streak, no air here" in a single look. It never
  lands near a player and does nothing mechanical. PLAN.md's v0.8 "micrometeorites" is a real,
  separate hazard — small impacts that can actually reach an exposed player or suit — and **must
  not reuse `IMPACT_SEED` or `ImpactFlashEvents`** for its own schedule (rule 16: one identifier,
  one real fact); it may reuse `ImpactSchedule`'s own periodic-and-jittered *shape* with a third,
  distinct seed, the same way `FlareSchedule`/`OccultationSchedule`/`ImpactSchedule` already share
  a shape without sharing a seed.
- **A real "grounding tether" would collide with an existing name.** `sim/gravity/Tether.java` /
  `TetherState.java` / `mixin/TetherMixin.java` already mean the EVA mobility grapple line
  (`design/eva-mobility.md`) — a damped-spring line a player fires and rides. PLAN.md's triboelectric
  "grounding tether" is a real, different, well-known device (an anti-static wrist strap/ground
  wire), and naming it `Tether` in code would put two unrelated real facts behind one identifier.
  Part C below is named a **grounding strap** instead.
- **"The existing overpressure rule generalizes" is a real, checkable claim, not a rhetorical
  one.** `sim/pipe/PressureVessel.java` already models exactly the working/burst/safety-factor
  shape a pressure vessel needs (`Condition.NOMINAL/OVERPRESSURE/BURST`, a 2.5 safety factor "not
  larger: a margin so wide that overpressure never happens is a mechanic that never fires") — for
  gas *tanks*. Part D below is that same real shape, generalized to a room's own walls.

## 1. Part A — Solar storm forecasting (built)

**Real science.** Real space-weather forecasting (NOAA's Space Weather Prediction Center, NASA
mission planning) exists precisely because a solar event's *visible* warning (the sky itself
brightening) arrives far too late to plan around — real EVA schedules are built around forecast
windows, not reactive ones. `design/sky.md` §S5.1 already calls the sky itself "the warning
instrument" for a flare *in progress*; forecasting's entire real value is the time *before* that
visible ramp starts, the same real gap a NOAA forecast fills.

**The real mechanism.** A new held instrument, `SolarStormForecasterItem`, right-click reports (and
a live HUD, `SolarStormHud`, continuously shows) two real facts read straight from the existing
schedule:
- **Current flare intensity** (`SkyEventOverride.resolveFlareIntensity`, 0 outside any window) —
  so a player already caught in a flare sees "FLARE IN PROGRESS," not a stale countdown.
- **Real ticks until the next flare's own scheduled start** (`FlareSchedule.nextFlareStart`) — a
  real countdown, converted to a real mm:ss clock at vanilla's real 20 ticks/second.

Wired exactly like every other dual-mode instrument this mod already has (`GeigerCounterItem` +
`RadiationHud`, `AstraFieldMeterItem` + `AstraFieldHud`): a server tick subscriber
(`AtmosphereEvents.onSolarStormHudSync`) streams a `SolarStormStatusPayload` on the shared
atmosphere cadence while the item is held; a right-click prints the identical reading to chat as a
fallback for a player without the HUD open.

**Proven how.** `FlareSchedule`'s own determinism and "always strictly after the asked tick"
guarantee are already proven by `FlareScheduleTest`'s thirteen tests (design/sky.md §S5.1) — this
part adds no new real decision to test, only wiring over an already-tested model, the same
reasoning `design/gravity-debt.md` §4b gave for `Chronics.tick`'s own wiring. Verified by a full
`compileJava`/`test`/`runGameTestServer` pass with the new item held and reporting.

## 2. Part B — Micrometeorites (survey only, not built now)

**Real science.** A real, well-documented spaceflight hazard: micrometeoroid and orbital debris
(MMOD) impacts are a real design constraint on every real spacesuit and station hull (Apollo/Skylab
whipple-bumper shielding; the real ISS MMOD risk that drives crew shelter timing). A real airless
surface, unlike orbit, adds no atmosphere to burn small bodies up first — every micrometeoroid that
would burn up in Earth's sky here reaches the ground, which is `design/sky.md` §3's own point about
the *decorative* impact event and would be equally true of a *mechanical* one.

**Real open questions this document leaves to its own leaf plan, not guessed here:**
- **A third, distinct schedule or a spatial roll on an existing one?** `ImpactSchedule`'s own shape
  (periodic, jittered, "never two back to back by construction") is real and reusable, but its
  real *rate* was tuned for a decorative, always-visible event; a mechanical hazard's real rate is
  a separate balance question this document does not invent a number for.
  design/gravity-debt.md §7's own "no neutral balance number claimed" precedent applies here too.
- **What real consequence, and gated on what.** A real MMOD strike threatens an exposed body or an
  unshielded suit, not someone indoors — so this needs a real "is this player actually exposed"
  check (open sky, no roof; c.f. `SkyExposure` already used for sunlight/solar retort gating), and
  a real, named consequence (a small suit-integrity hit, mirroring `SuitSubsystem`'s own damage
  shape, rather than direct HP damage that bypasses the suit entirely).
- **Instrumentability (rule 7).** A hazard with genuinely no warning at all (unlike a flare, which
  Part A above now forecasts) needs its own real "how does a player see this coming" answer before
  it ships, or it is a punishment rather than a system — real MMOD risk is why real EVA suits
  carry redundant layers rather than relying on advance warning at all, which is itself a real,
  legitimate design answer this leaf plan should consider rather than inventing a detector.

## 3. Part C — Triboelectric charging (survey only, not built now)

**Real science.** Real, extensively documented: real lunar/regolith dust is charged by solar UV
photoemission and the solar wind plasma sheath (measured on every real Apollo mission), and
astronauts moving across it accumulate real static charge on suits and equipment. Real electronics
are genuinely vulnerable to electrostatic discharge (ESD) — real cleanroom and spacecraft
procedures require real grounding straps for exactly this reason, which is the real device PLAN.md
names (kept as **grounding strap** in this mod's own vocabulary, never `Tether` — §0 above).

**Real open questions:**
- **Where the accumulated charge lives.** A new small float, most likely a per-player attachment
  in the same `ModAttachments` shape `LAST_EXERCISE_GAME_TIME`/`RADIATION_DOSE` already use — not
  a `Chronic` condition, since triboelectric charge is not lasting bodily damage, it is a real,
  fully-reversible electrical state.
- **The real accrual signal.** PLAN.md's own wording ("walking on regolith charges the suit") ties
  this to real distance travelled over a real regolith surface outdoors, not simple elapsed time —
  a genuinely different accrual shape from every `Chronic`-style condition this mod has built so
  far, and worth its own leaf plan rather than forcing it through that shape by habit.
  “Touching machinery without a grounding strap discharges” names the release condition already:
  contact with a machine block while carrying charge above some real threshold.
  discharges must degrade a real machine board and cost the player a real jolt, not overlap
  wildly with an already-existing damage source lest it become invisible in the diagnosis feed
  the same way an uninstrumented cause always does (rule 7).
- **The strap itself: worn, held, or placed?** A real anti-static strap is worn and connected to a
  real ground point; this mod has no "worn accessory beyond the suit" slot system surveyed yet, so
  whether this is a Curios-slot item (Curios is already a dependency — `curios.mixins.json` appears
  in this session's own mixin logs), a held item, or a placed block near machinery is a real
  decision for the leaf plan, not this survey.

## 4. Part D — Structural blowouts (survey only, not built now)

**Real science.** Real pressure-vessel engineering: a habitat wall is a pressure vessel exactly
like a gas tank is, just a different shape, and the same working/burst/safety-factor relationship
governs both (real submarine hull and spacecraft module design both size wall thickness against
internal overpressure the identical way `PressureVessel` already models for tanks — §0 above).

**Real open questions:**
- **What a wall's own "thickness" fact actually is.** The room system (`RoomState`/`Atmosphere`)
  already knows internal pressure; it does not yet track a per-block-type burst rating. PLAN.md's
  own text says thin rock cracks and "titanium struts (v0.55) reinforce," which reads as a real,
  per-material or per-reinforcement-state burst pressure — closer to `PressureVessel`'s own
  `BURST_PRESSURE_KPA` than to a single mod-wide constant, and deciding which blocks carry which
  real rating is real leaf-plan work, not a one-line default.
- **Generalizing `PressureVessel` vs. a sibling class.** `PressureVessel` is written in terms of a
  tank's own working pressure and volume; a room wall has neither in the same sense. The honest
  question for the leaf plan is whether this is really the *same* class parameterized differently,
  or a real sibling that shares only the `NOMINAL`/`OVERPRESSURE`/`BURST` vocabulary — guessing
  wrong here bakes in a false generalization rather than a real, checked one.
- **The failure mode itself.** "Thin rock walls crack → breach" is real content (a wall block
  actually breaking, not just a warning), which needs a real trigger point in the tick loop that
  already computes room pressure, and a real test proving an identical room with titanium struts
  survives the same pressure a plain rock wall would not — the exact "test the player, not the
  number" shape (rule 11) every other hazard in this mod already gets.

## 5. Test plan (rule 12)

1. **`FlareSchedule.nextFlareStart`'s own correctness** is already proven by `FlareScheduleTest`'s
   thirteen tests (design/sky.md §S5.1) — always strictly after the tick it is asked about, and
   correctly finds a flare one tick before that flare's own start. Part A introduces no new
   sim-level decision on top of it, only a new consumer, so there is no new number here to hold a
   unit test to.
2. **End to end:** with `SolarStormForecasterItem` held, a right-click prints the current
   intensity (or its absence) and a real mm:ss countdown to the next scheduled flare; the same two
   real facts stream to `SolarStormHud` on the shared atmosphere cadence and render live.
   Verified by a full `compileJava`/`compileTestJava`/`test` pass (2130 tests) and a full
   `runGameTestServer` pass (627 tests, the only two failures the pre-existing, unrelated
   `kilagraph:convert_number_format`/`kilagraph:string_format` locale issues) with the new item
   registered, craftable, held, and reporting through both paths.

**Mutations:** none performed. Rule 12 exists to catch a *new* real decision shipping unguarded;
this phase's only real decision (the flare schedule itself) already has its own thirteen mutation-
tested cases from `design/sky.md` §S5.1, and inventing a second mutation against code that only
calls that schedule and formats its result would test the formatting, not a decision — named here
rather than manufactured for the rule's own sake.

## 6. Deliberate simplifications, named (rule 8)

- **Parts B, C and D are surveyed, not built, this pass.** Each raises a real, load-bearing
  question (a rate to balance, a state to place, a class to generalize correctly) that this
  document deliberately does not guess an answer to, the same restraint `design/gravity-debt.md`
  §5 already used for its own Part C.
- **Micrometeorites deliberately do not reuse `ImpactSchedule`'s existing seed or event class**
  (§0) — a decorative, always-distant event and a mechanical, potentially-damaging one are two
  real, different facts, and sharing an identifier between them would make forcing a debug test of
  one silently also fire the other.
- **The triboelectric mechanic is named "grounding strap," never "tether,"** to avoid a real
  identifier collision with the already-shipped EVA mobility tether (§0).
