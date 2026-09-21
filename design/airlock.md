# Plan — The Airlock

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–12 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **The airlock works end to end.** L2, L3, L5, L4 and the core of L7 built and
mutation-verified; `scenario_airlock_full_cycle` drives the real controller through a
complete out-and-back against real blocks. Decisions taken (from the player): approach B,
one button, pump until it stalls, no hard size cap with a timeout backstop; and (my call,
offered for review): **no LOCKED blockstate on the door** — the controller force-shuts the
locked door every tick instead. No door datagen surgery, and breaking the controller
softlock-frees both doors by construction; the cost is a one-tick window if a player
hand-opens a "locked" door mid-cycle, accepted for now and revisitable as L1 proper.

Built beyond the original list:
- **L4 — controller block + BE.** `AirlockControllerBlock` (FACING, one-button
  `useWithoutItem`) + `AirlockControllerBlockEntity`: resolves (L2) → senses → steps the
  cycle (L3) → holds the pump gate (L5), force-shuts locked doors, dumps the residue in
  VENTING, refills from the tank in REPRESSURIZING. Phase persisted; status synced to the
  client via `getUpdateTag`/`getUpdatePacket` on change + a 10-tick heartbeat while working
  (the indicator is client-side, and unsynced BE status is exactly why the older indicators
  were never seen to draw). Pump claims are a 60-tick renewable **lease**, so a broken
  controller frees its pump within 3 s.
- **Cycle fix forced by arithmetic:** venting discards ~5 % of the air, so the old 95 %
  repressurise target was unreachable from a chamber that started at habitat pressure — the
  cycle would asymptote forever. Target lowered to 90 % **and** REPRESSURIZING now also
  completes when the tank runs dry (`moverCanHelp`, the renamed Sense field), with unit
  tests pinning both, including one asserting `REPRESSURIZE_FRACTION < 1 − threshold/habitat`.
- **Indicator (rule 9):** `PlumbingReadings.airlock` — build fault ▸ pump-in-use ▸ cycle
  fault ▸ phase+pressure bar, unit-tested and mutation-checked; drawn by the existing
  `FieldIndicator` grammar. **Render itself unverified, as everywhere — runClient.**
- **Debug command (project rule):** `/astronima airlock` reads phase, faults, and the
  resolved doors/pump/tank of the nearest controller.
- Craftable (`PPP/PCP/PRP` — plate, circuit, rod), in the tab, JEI usage text written;
  reachability / no-dead-ends / tab / texture gates green. 376 unit tests, 38 gametests.

**L6 advancements — done** (2026-07): a custom `AirlockTrigger` fires from the controller
when a leg completes (reaching VACUUM → `Depressurise`; REPRESSURIZING→SEALED →
`Come Home on Stored Air`), awarded to players within 6 blocks since there is no "presser"
on the tick a physical condition trips the transition. Both hang off the habitat branch's
`Airtight`. **L7 save/reload — done**: `scenario_airlock_phase_survives_a_reload` round-trips
a controller at VACUUM through the world save and asserts it does not reload into SEALED
(which would unlock the inner door onto the habitat); mutation-checked.

**`Come Home on Stored Air` fixed to mean what it says.** It used to fire on every
REPRESSURIZING → SEALED transition, full stop — but `AirlockCycle` completes that phase two
real ways, the chamber reaching its target *or the tank running dry*, and the second is
checked from the leg's very first tick. A tank already empty when the return was commanded
(drained by something else on the line, or a second trip without refilling) earned "came
home on stored air" having drawn on none. The controller now tracks whether `mediateGas`
actually moved a nonzero fraction out of the tank during the leg and gates the award on it;
`lastLegMoment()` exposes the decision for gametests, since the harness has no player the
award's own AABB scan can find. `scenario_airlock_does_not_claim_stored_air_it_never_used`
proves a real trip still earns it and a dry one does not.

**The redstone `CYCLE` input's edge detection did not survive a reload.** `signalWasLive` (in
`AirlockControllerBlockEntity`, tracking the rising edge a held-high wire must fire only
once) was a plain, unsaved field. A wire left high across a world save, chunk unload, or
restart reloaded it to `false` while the wire itself stayed live — the first tick after
reload read "was not live, now is" and fired an unrequested cycle command. Now saved
alongside phase and the bindings.

**A door had no claim to fight over, and two controllers could share one anyway** — see
[door-interlock.md](door-interlock.md) §K2.1 and [commissioning.md](commissioning.md) §C4.
The pump already refuses a second claimant; the door's lease tracked only "is this held", not
"by whom", so nothing stopped the same physical door being bound into two airlocks and locked
and unlocked by whichever one ticked last. Closed the same way the pump already is.

**`scenario_airlock_is_safer_than_the_door` used to prove nothing about the real airlock —
and, once fixed, found two real bugs rather than confirming the mechanic; both are now
closed (PLAN.md rule 103).** It fed the damage curve a synthetic, invented pressure ramp
rather than driving the real controller, pump and chamber — so it never touched
`mediateGas`'s VENTING dump or the pump's own once-per-`INTERVAL_TICKS` stroke. Rewritten to
drive the real machinery tick-by-tick and ask the real per-tick question, it failed twice in
a row for two independent reasons: the pump's swept-volume law moves its largest fractional
bite at the *fullest* chamber pressure — backwards from the "it gets dangerous once nearly
empty" intuition — and VENTING's residual dump ignored its own `VENT_TICKS` doc comment ("a
brief hiss, not instantaneous") and removed everything in one tick. `GasTransfer.pump` now
governs its own intake against `Barotrauma.SAFE_FALL_KPA_PER_S` with a real margin, and
VENTING now ramps its residual removal linearly to zero across `VENT_TICKS`. The scenario now
passes: the airlock is provably the safe route this document's whole argument (§0) rests on,
not merely asserted to be.

**Suit-off warning — done** (question 5): pressing the control at SEALED without a
pressure-holding suit prints a red action-bar warning ("No pressure suit — depressurising
will kill you. Cycling anyway.") and proceeds. A real airlock refuses; this one warns,
because killing yourself is your decision but never a silent one. Chat/action-bar rather
than the indicator, since it is a one-off event tied to the press.

**L1 is now built properly — see [design/door-interlock.md](door-interlock.md).** The
paragraph above describes what this was until v0.33.6 and is kept because the reasoning for
accepting it, and the cost of that acceptance, are both worth having on the record: the
"one-tick window" turned out to be three separate holes (gas moved through the gap, redstone
bypassed the repair entirely, and the player experienced a machine fighting them rather than
a hatch that would not turn). The door now carries a real `LOCKED` state and refuses every
route in; the softlock escape hatch survives as a lease rather than as a destructor.

Still open: the remaining L7 rows (valve shut mid-pump-down as a gametest — *done*, see
`scenario_airlock_shut_valve_stalls_not_hangs`; door broken mid-cycle — *done*, see
`scenario_airlock_broken_door_mid_cycle`).

- **L3 — the cycle machine.** `sim/airlock/AirlockCycle`, 20 unit tests, all five planned
  mutations seen red (one, a working phase acting on the command, initially survived and
  exposed a missing test — the check working).
- **L5 — the pump enable gate.** `GasPumpBlockEntity` gains `claim`/`release`/`setGate`: a
  controller holds a claimed pump shut except while pumping down, and a standalone pump is
  unchanged (gate open by default). Transient, so a lost controller never leaves a pump
  stuck off. Gametest `scenario_held_pump_does_not_drain` (held → does not fill; gate opened
  → does, the self-check), mutation-verified.
- **L2 — chamber resolution.** `airlock/AirlockResolver` finds, from the controller's front:
  the chamber (`Atmosphere.readingAt`), its two doors (new `Atmosphere.boundaryMatching`
  walks the room's own cells), the pump drawing from the chamber's port run, and the tank on
  that pump's outlet — following the plumbing the player built, not proximity. Six gametests:
  the happy path (asserts the exact pump and tank found) plus every fault reachable
  (`NO_CHAMBER · NOT_SEALED · NEEDS_TWO_DOORS · NO_PUMP · NO_TANK`), three mutation-checked.
  Note: `NOT_SEALED` here means the room reads unsealed (open to space / over the volume
  cap); a merely *leaky* boundary keeps `sealed=true`, so a leaky chamber is left to surface
  as the cycle's `PUMP_TOO_SLOW` rather than a resolution fault.

---

## 0. Why this is the important one

> *"без шлюза баллон бесполезен, и вся цепочка порт → насос → баллон не имеет смысла"*

That is the whole argument and it is right. The plumbing tier currently terminates in a
tank full of air and **no reason to have filled it**. A player can store a room's
atmosphere, and then… store it. The gametest that proves the tier works is literally named
`storeARoomsAir`, and its docstring says *"I am about to open this room to vacuum. I want
its air in a tank first"* — but the mod never asks anyone to open a room to vacuum.

The airlock is what converts the tank from a trophy into infrastructure. **Every trip
outside spends stored air and time**, so the size of your tank and the speed of your pump
become things you care about rather than numbers on a gauge.

### The design decision this turns on

There are two ways to build it and they are not close in quality:

| | Approach | Verdict |
|---|---|---|
| **A** | One self-contained airlock block that has its own internal pump and its own internal tank, and does the whole cycle by itself | **Rejected** |
| **B** | A **controller** that sequences the doors and drives *the plumbing the player already built* — port, pipe, pump, tank | **Chosen** |

A is less code and it is the lazy mechanic rule 8 forbids: it would make the port, the
pipe, the pump, the valve and the tank *optional decoration*, which is the exact opposite
of the stated problem. B makes the chain the player already learned into the thing that
makes the airlock work. **The pump you built is the pump that pumps you down**, and if it
is a slow pump you stand there longer.

---

## 1. The real mechanism

A crewed airlock (Quest on ISS, the Apollo LM cabin, any lunar-surface concept) is a small
chamber with two doors that are **interlocked** — it is not possible to have both open
across a pressure differential. Going out:

1. Both doors shut, interlock engaged.
2. **Pump-down.** A vacuum pump recovers the chamber's air into storage. Air is mass that
   was carried up at enormous cost; venting it overboard is throwing away consumables.
3. **Residual vent.** Recovery is never complete. A positive-displacement pump moves a
   fixed *volume* per stroke, so as inlet pressure falls it moves fewer and fewer moles —
   pumping the last of it down takes disproportionately long. Real procedures pump to a
   threshold and dump the remainder.
4. Outer door releases.

Coming back is **not** the reverse, and this is the good part:

5. Outer door shuts.
6. **Repressurize by opening a valve.** Gas at 4000 kPa in a tank flows into a chamber at
   0 kPa entirely on its own. No pump, no power, and it is fast.
7. Inner door releases.

### Why this is worth building rather than describing

**The asymmetry falls out of physics this mod has already implemented.** `GasTransfer.pump`
already computes swept moles from inlet pressure, so throughput already collapses as the
chamber empties — nobody has to add a "diminishing returns" constant. `GasFlow` already
equalises down a pressure gradient, so repressurization is already free and fast. The
lesson **going out is slow and costs air; coming in is quick and costs nothing** is
therefore a *consequence* rather than a rule, and that is the standard this project holds
itself to.

It also produces the correct feeling: leaving the habitat is a small operation you plan,
and coming home is a relief.

---

## 2. Decomposition

```
L1  Door interlock          bulkhead doors can be locked; the safety property lives here
L2  Chamber resolution      what counts as an airlock chamber, and how it is found
L3  The cycle               the phase machine — Minecraft-free, therefore provable
L4  Controller block        the player-facing block, its indicator, its failures
L5  Driving the plumbing    how a phase starts and stops the player's own pump
L6  Teaching                JEI as procedure, advancement, the debug command
L7  Verification            the scenarios, planned before written
```

**L3 first and standalone.** The phase machine is where the safety property lives and it
is the one part that can be tested without a world — same reasoning as `sim/` in rule 1
and `HudScale` in §0.5.0. If the sequence is written inside a block entity it becomes
untestable and the interlock becomes a thing we assert by reading the code.

---

## L1 · Door interlock

| | |
|---|---|
| **Does what** | A bulkhead door gains `LOCKED`. Locked, it refuses to open by hand, redstone or piston |
| **Player does** | Nothing directly — the controller locks and unlocks. They try the door and it does not move |
| **Player sees** | The latch on the door reads engaged: a distinct model, not a message. Trying a locked door gives the heavy clunk of a door that will not open |
| **Learns it how** | A door that will not open, with a visibly thrown latch, explains itself. This is the one place a real airlock is *actively hostile* to you and it should feel like it |
| **Fails how** | If a locked door could be opened, the interlock is decoration. If a lock could be left behind after the controller is gone, the player is sealed in — **both are covered below** |
| **Proven how** | `BlockStateVisibilityTest` (LOCKED × OPEN distinct). Gametest: a locked door does not open when used |

**The safety property, stated once so it can be tested:**

> **The inner door never unlocks while the outer door is open, and vice versa.**

Not "usually", and not "unless the player does something odd". This is the invariant the
whole block exists to provide, and L7 tests it directly.

**The escape hatch, which matters more than it looks:** breaking the controller unlocks
both doors. A player sealed in a two-block chamber by a bug, or by their own decision to
mine the controller, must not be trapped. A locked door with nothing left to unlock it is
a softlock, and this project already has a softlock invariant it cares about.

---

## L2 · Chamber resolution

| | |
|---|---|
| **Does what** | Finds the small sealed volume the controller is mounted on, using the existing room scan — a chamber is just a room, and the mod already knows what a room is |
| **Player does** | Builds a small sealed box with two bulkhead doors in it, exactly the tambour they build by hand today |
| **Player sees** | The controller's indicator names what it found: chamber volume, or which piece is missing |
| **Learns it how** | It is the same room the analyzer already reads. Nothing new to understand |
| **Fails how** | Chamber not sealed → it never pumps down; indicator says **not sealed**, not "error". Chamber has one door → **needs two doors**. Chamber is the whole habitat → **too large**, with the volume shown, because a player who mounts this on their base should be told why it refuses rather than watch it try |
| **Proven how** | Gametest per failure: unsealed chamber, one door, oversized chamber — each reaches its named reason |

**Size limit, and it is not arbitrary.** An airlock is small *because* pumping it down
costs time proportional to its volume. Rather than invent a block limit, the honest rule
is: there is no hard cap, but the cycle has a **timeout**, and a chamber too big for the
player's pump to evacuate within it fails with **pump too small for this chamber**, naming
both numbers. That teaches the actual engineering relationship — chamber volume against
pump displacement — instead of enforcing a magic number. A player who wants a huge airlock
can have one if they build a pump chain that can service it.

---

## L3 · The cycle

Minecraft-free phase machine. Phases:

```
SEALED ──► PUMPING ──► VENTING ──► VACUUM ──► [outer unlocked]
   ▲                                   │
   └──── REPRESSURIZING ◄──────────────┘  [outer shut]
```

| | |
|---|---|
| **Does what** | Owns which phase we are in, what unlocks in it, and what the transition condition is. Knows nothing about blocks |
| **Player does** | Presses the control once and watches; the cycle runs to completion by itself |
| **Player sees** | The phase on the controller's indicator, with the chamber pressure — a gauge falling toward zero, which is the readout a real panel gives |
| **Learns it how** | The pump is audibly running and the number is falling. When it stops falling and the pump stalls, the residue vents and the door opens — the whole lesson in one watched cycle |
| **Fails how** | Every phase has a timeout and a reason. A cycle that cannot progress says which condition it is waiting on and what is missing |
| **Proven how** | Unit tests, mutation-checked — the interlock invariant, the transition conditions, and the timeouts. **No world needed** |

Transition conditions, each a real one rather than a timer:

| From | To | When |
|---|---|---|
| SEALED | PUMPING | player commands a cycle, both doors shut |
| PUMPING | VENTING | pump stalls — inlet so low it moves nothing — **or** chamber ≤ recovery threshold |
| VENTING | VACUUM | residue discarded |
| VACUUM | REPRESSURIZING | outer door shut again and player commands return |
| REPRESSURIZING | SEALED | chamber back to habitat pressure |

**PUMPING → VENTING deserves a note.** The condition is *the pump stopped being able to
help*, which `GasTransfer.pump` already reports by returning zero moles moved. The
threshold is a backstop, not the mechanism. This is why the cycle gets faster with a better
pump and slower with a shut valve in the line, without any of that being special-cased.

### L3, made precise — `sim/airlock/AirlockCycle` (built)

Minecraft-free. `step(Phase, Sense) → (Phase, Fault)`, plus three pure lookups the
controller reads: `innerLocked(phase)`, `outerLocked(phase)`, `pumpEnabled(phase)`.

**The door table — and the one invariant the whole block exists to provide.**

| Phase | inner | outer |
|---|---|---|
| SEALED | unlocked | locked |
| PUMPING | locked | locked |
| VENTING | locked | locked |
| VACUUM | locked | unlocked |
| REPRESSURIZING | locked | locked |

> **The inner door is unlocked only in SEALED; the outer only in VACUUM; so the two are
> never unlocked at once.** Not "usually" — by construction, and tested directly across
> every phase.

**The `Sense` carries physical quantities, not decisions** — L3 owns every decision, so a
test exercises the logic rather than relaying a boolean the caller computed (rule 11):
`commanded`, `innerDoorShut`, `outerDoorShut`, `chamberPressureKPa`, `habitatPressureKPa`,
`pumpMovedGas`, `ticksInPhase`.

**Transitions.** `commanded` is read only in the two resting phases (SEALED, VACUUM); the
three working phases ignore it, which is what makes *pressing the button again mid-cycle*
do nothing rather than skip a phase.

| Phase | → | Condition | Fault if held |
|---|---|---|---|
| SEALED | PUMPING | commanded ∧ both doors shut | commanded ∧ a door open → `DOORS_OPEN` |
| PUMPING | VENTING | chamber ≤ `RECOVERY_THRESHOLD_KPA` | pump moved nothing (tank full) → `TANK_FULL`; `ticksInPhase ≥ MAX_PUMP_TICKS` → `PUMP_TOO_SLOW` |
| VENTING | VACUUM | `ticksInPhase ≥ VENT_TICKS` | — |
| VACUUM | REPRESSURIZING | commanded ∧ outer shut | commanded ∧ outer open → `DOORS_OPEN` |
| REPRESSURIZING | SEALED | chamber ≥ habitat × `REPRESSURIZE_FRACTION` | — |

A held fault never advances the phase and never unlocks a door — a faulted pump-down stays
in PUMPING, both doors locked, until the player fixes what it names. The *build* faults
(no chamber, not sealed, no pump, no tank) are L2/L4's, detected before the cycle runs;
L3's faults are the runtime ones only. Every `Fault` value is reachable and asserted so, so
none is dead — the same rule as `plumbing-rebuild.md` PART C.

### L3 test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | each of 5 phases; PUMPING with pressure above/at/below threshold, pump moving/stalled, ticks under/over the backstop; VENTING under/over its duration; VACUUM outer shut/open; REPRESSURIZING under/over target |
| **Player behaviours** | commands with doors shut / with a door open; presses again mid-cycle (must be ignored in the three working phases); commands the return with the outer still open to space |
| **World events** | pump stalls because the tank filled; chamber so large the backstop trips |
| **Expected** | per the transition table, and the door invariant at *every* phase |

The one integration test is a player scenario: drive a full out-and-back cycle through a
sequence of senses and assert **at every step** that not both doors are unlocked — the
safety property, watched the way a player's life depends on it.

**Mutation checks, planned in advance:** unlock the inner door in VACUUM → invariant red;
let PUMPING advance regardless of pressure → threshold test red; make REPRESSURIZE target 0
→ repress test red; enable the pump outside PUMPING → pump-enable test red; let a working
phase act on `commanded` → the press-twice test red. Each seen failing before done.

---

## L4 · Controller block

| | |
|---|---|
| **Does what** | The panel. Holds the phase, drives the doors, commands the pump, shows the state |
| **Player does** | Places it on the chamber wall; right-clicks to cycle |
| **Player sees** | Field indicator (rule 9): phase name and chamber pressure as a falling bar, in the existing `FieldIndicator` / `Reading` grammar the tank and pump already use |
| **Learns it how** | It is the only thing in the room with a button. JEI entry in the M5 "TO USE" shape |
| **Fails how** | Named reasons on the indicator, at the controller — per `plumbing-rebuild.md` PART C: **no chamber · not sealed · needs two doors · no pump · no tank · tank full · pump too small** |
| **Proven how** | Gametest per reason (L7), plus a test that every reason is reachable by some buildable arrangement and every one has a label — a reason nothing can trigger is dead code |

That last clause is `plumbing-rebuild.md` PART C's rule and it is worth keeping: it is the
test that catches a failure mode being written and then never wired up.

---

## L5 · Driving the plumbing

The mechanical question: **how does a phase start and stop the player's pump?**

The pump currently runs whenever it is routed. That cannot stand — a pump plumbed to the
airlock chamber would drain it continuously, and the chamber has to be breathable when the
inner door is open.

**Chosen:** the pump gains an *enable gate* that defaults to **on**, so a standalone pump
behaves exactly as it does today and no existing test changes. A controller that has
claimed a pump holds that gate, releasing it except during PUMPING. The controller finds
its pump by resolving the pipe run from its own back face — the same `PipeNetworks` walk a
port does — and looking for a pump whose inlet side sits on that run.

**Why the gate rather than the alternatives:** driving it through a motorised valve would
need a whole new block; making the airlock own an internal pump is rejected approach A.
The gate is the smallest change that keeps the player's own plumbing in the loop, and
"a sequencer starts and stops pumps" is what real plant does.

**Risk, named:** two controllers claiming one pump. Resolution: a pump reports which
controller holds it, and a second controller finding it already claimed fails with
**pump in use** rather than fighting over it. This is exactly the ambiguity the pump
already refuses to guess at when it finds two volumes on a face, and it should refuse the
same way here.

---

## L8 · The panel — a schematic, not a guess ✅ built

> *"вообще ничего не понятно… нужен интерфейс с показателями, нужна строгая привязка…
> а то сейчас работает тупо наугад"*

The controller finds its chamber, pump, tank and doors by walking the plumbing (L2). That
is the right *mechanism* — it drives the chain the player already built — but on its own it
is invisible: the only evidence of what it bound to is a one-word fault, so a player with a
wrong build cannot tell which piece is wrong, and a player with a right build cannot tell it
is right. That is the "works blindly" complaint, and it is a real design hole rather than a
missing convenience.

**The panel is where the binding becomes visible.** Per PLAN §0.5.1 a machine with internal
process state gets a **schematic interface**, not a slot grid: the chamber, the port, the
pump and the tank drawn as a process diagram in the order gas actually moves through them,
each lit by what the resolver found.

| | |
|---|---|
| **Does what** | Shows the airlock the controller resolved: every stage of the chain, whether it was found, and the live pressures — plus the one control |
| **Player does** | Right-clicks the controller; reads the diagram; presses Cycle |
| **Player sees** | A left-to-right process line — **CHAMBER → PORT → PUMP → TANK** — with each stage green when bound and red when missing, the offending stage named underneath; chamber and tank pressure as gauges; the phase; the two doors with which is shut |
| **Learns it how** | The diagram *is* the wiring rule. A missing pump is a red gap in the middle of a line that is otherwise green, which says "the break is here" far better than the words "no pump" |
| **Fails how** | Every resolver fault has a stage it belongs to, so a wrong build lights the stage that is wrong. Nothing is left to be inferred from a cycle that silently does not start |
| **Proven how** | The status a panel draws is encoded to the synced int array and back; a unit test round-trips every field, because a panel that disagrees with the machine is worse than no panel — it is trusted. Plus a gametest that a wrong build reports the stage the player must fix |

**Why a menu at all**, given rule 9 prefers indicators: the block keeps its field gauge for
the at-a-glance phase and pressure. The panel exists because the airlock has something to
*set* (the cycle) and, more importantly, something no gauge can carry — the **binding**, the
list of what it found and where. Rule 9's order is indicator first, menu when there is
something to set; both apply here, so it has both.

**Strictness, honestly stated.** The player asked for "strict wiring" rather than
discovery. Discovery is kept — being able to put the pump anywhere on the run is the reason
the plumbing tier is worth building — but it stops being *blind*: the panel names every
bound block's position, so the binding is inspectable even though it is automatic. Ambiguity
still refuses rather than guesses (`too many pumps`, `pump in use`).

---

## L6 · Teaching

- **JEI**, in the M5 shape from [machine-io.md](machine-io.md) — steps first, physics as a
  marked footnote:

  ```
  AIRLOCK CONTROLLER
  Cycles a two-door chamber without losing the habitat's air.

  TO BUILD
    1. A small sealed chamber with a bulkhead door at each end
    2. A gas port in the chamber  →  pipe  →  pump  →  tank
    3. This block on the chamber wall

  TO USE
    Press it. It shuts both doors, pumps the chamber into your tank,
    vents what the pump cannot reach, and opens the outer door.
    Coming back, it refills the chamber from the tank — that part is free.

  WHEN IT WON'T CYCLE
    "no pump"          nothing plumbed to the chamber
    "tank full"        nowhere to put the air
    "pump too small"   this chamber needs a bigger pump or longer to wait
    "not sealed"       the chamber leaks; find the gap

  WHY (background)
    A positive-displacement pump sweeps a fixed volume, so the moles it
    moves fall as the chamber empties...
  ```

- **Advancement chain**, extending `plumbing-rebuild.md` D2: `Fill a tank` → **`Cycle an
  airlock`** → **`Come home on stored air`**. The last one fires on a repressurization that
  used tank gas, because that is the moment the whole tier pays off.

- **Debug command** (project rule): `/astronima airlock` — reads phase, chamber volume,
  resolved pump and tank, and the current fault reason; and sets the phase for testing.
  Per the rule, this is *in addition to* the indicator, never instead of it.

---

## L7 · Verification — planned before written (rule 12)

### Enumeration

| Enumerate | Rows |
|---|---|
| **Variants** | chamber sealed / leaking / one door / two doors / enormous; tank empty / part full / full; pump present / absent / too small / behind a shut valve; phase at each of the five |
| **Player behaviours** | follows the guide; **presses the button twice mid-cycle**; stands in the chamber the whole time; stands outside and cycles it; walks out and breaks the controller from outside; opens the outer door by hand while inner is open; builds it with **no tank at all**; puts the pump in backwards; shuts the valve mid-pump-down |
| **World events** | door broken mid-cycle; controller broken mid-cycle; chamber wall mined mid-cycle; save/reload mid-cycle; chunk reload; two controllers on one pump; pump breaks mid-cycle |
| **Expected outcome** | per row below |

### The scenarios that get written, in order — cheap and dangerous first

1. **The habitat keeps its air.** Build habitat + airlock, cycle it, assert the habitat
   room's pressure is unchanged within the vented residue. *This is the player's actual
   goal and the reason the block exists.* Everything else is secondary to it.
2. **Both doors are never open together across a differential.** Drive the cycle through
   every phase and assert the invariant at each step. The safety property, tested directly.
3. **The air went to the tank, not nowhere.** Chamber loses moles, tank gains them,
   difference equals the vented residue and no more. Conservation, in the shape the
   existing `pumpsInSeries` scenario uses — *and with the same self-check*, because that
   test taught us conservation holds trivially when nothing moved: **assert the tank
   actually gained** before asserting conservation.
4. **Breaking the controller does not seal you in.** Both doors unlock. Softlock rule.
5. **No tank → it refuses and says so**, rather than cycling and losing the air.
6. **Pressing twice mid-cycle** does not double-run, skip a phase, or unlock both doors.
7. **Save/reload mid-cycle** resumes in the same phase with the doors still locked
   correctly — a phase is state, so unlike the valve it *does* need persisting.
8. **Shutting the valve mid-pump-down** stalls the cycle into "pump too small" rather than
   hanging forever. Ties the airlock to the valve, which is the thing that shipped
   decorative once already.

### Mutation checks, planned in advance

Each of these must be seen to turn a test red before the work is called done:

| Mutation | Should break |
|---|---|
| Let the inner door unlock during VACUUM | scenario 2 |
| Vent the whole chamber instead of pumping it | scenarios 1 and 3 |
| Skip the residual vent, pump to a perfect zero | scenario 3's residue accounting |
| Leave doors locked when the controller is broken | scenario 4 |
| Ignore the enable gate so the pump free-runs | scenario 1 — the chamber drains when it should not |

### ⛔ Deliberately not covered

- **Chunk unload mid-cycle.** Same honest gap already recorded in
  [test-plan-gas.md](test-plan-gas.md) §4 row 6: gametests run in loaded chunks and there
  is no truthful way to exercise an unload from inside one. Not silently skipped —
  inherited, and it needs the same harness decision.
- **The controller's indicator actually rendering.** Per [animation.md](animation.md) A5,
  nothing in the build draws a frame. `runClient` and eyes.

---

## 3. Order

| # | Part | Depends on |
|---|---|---|
| 1 | **L3** cycle machine + its unit tests | — |
| 2 | **L1** door lock + model + visibility test | — |
| 3 | **L2** chamber resolution | L3 |
| 4 | **L5** pump enable gate | L3 |
| 5 | **L4** controller block + indicator | L1–L3, L5 |
| 6 | **L7** scenarios 1–8, each mutation-checked | all |
| 7 | **L6** JEI, advancements, debug command | L4 |

Gates before commit: `build`, `runData`, `runGameTestServer`, **`runClient`** — the last
one not optional, and this slice adds a model, a block entity and an indicator, so it is
exactly the shape of change rule 4 was written about.

## 4. Open questions

1. **Approach B** — the controller drives the player's own pump rather than owning one.
   Agreed? It is the decision everything else hangs off.
2. **The recovery threshold.** Pump until the pump itself gives up (purest, and the
   duration then depends entirely on the player's pump), or until a stated pressure with
   the stall as a backstop? I lean on the former, and it is a slightly longer cycle.
3. **One button, or two?** One control that knows whether you are going out or coming in
   from which door is shut, versus explicit "evacuate" / "repressurize". One is smoother;
   two is unambiguous and easier to recover from when a cycle half-fails.
4. **Does the chamber need to be small?** Proposed above: no hard cap, but a timeout that
   fails with "pump too small for this chamber". Agreed, or a hard block limit?
5. **The suit.** Cycling to vacuum with no suit on should presumably still work — it is
   the player's decision to kill themselves — but should the controller *warn*? A real one
   would refuse.
