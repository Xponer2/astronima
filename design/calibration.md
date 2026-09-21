# System Design — Calibration, drift, and the end of the slider

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them.

Status: **built.** `sim/machine/Calibration.java` (Minecraft-free) is wired into all five
processing machines (`CarbonylRefinerBlockEntity`, `ColdForgeBlockEntity`,
`FluidizedBedBlockEntity`, `MagneticSeparatorBlockEntity`, `OreCrusherBlockEntity`),
`ProcessingScreen`/`ProcessingMenu`, and the debug command. This doc never had a status line at
all; added while auditing design docs for `design/progression-economy.md`. No "mutations run"
section exists here (unlike `bus.md`/`display.md`/`processor.md`) — worth adding if this doc is
revisited, but not filled in retroactively without re-deriving the actual mutation table.
**Update:** all three machines that once kept a live dial have since lost it entirely —
*"убери крутилки у машин сделай просто автоматически... крутилки тупо бесполезны"* —
`SolarRetortBlockEntity#focus()` now computes its own aim every tick from
`RetortProcess#targetK()`; `CarbonylRefinerBlockEntity#setpointK()` now runs the vessel
continuously at `Carbonyl.DECOMPOSING_COMPLETE_K` whenever there is a charge or held gas;
`FluidizedBedBlockEntity#setting()` now brackets the boiling band for whatever grind is in the
feed (`FluidizedBedControl#matchedDialFor`) and sits in the middle of it. No player input for any
of the three, any more. §0's table, §1.2's table and §5's "kept" line below are updated to say
so — every remaining machine with a live handle (crusher, forge, separator) is set with a wrench,
not a dial.

## 0. The complaint, and it is correct

> *"I still don't get the point of the sliders. You can literally leave them on one value and
> everything is fine. Rethink the interaction — the player is an engineer."*

That is not a UI complaint. It is a **mechanics** complaint, and the mechanic is guilty. Walk the
seven machines and ask what the dial is actually for:

| Machine | Is there one right value? |
|---|---|
| Carbonyl refiner | **Yes.** Sit in the decomposing band. There is nothing else to want. *(No longer the player's problem either: the vessel now heats straight there and stays, every batch — see the update above.)* |
| Cold forge | **Yes.** One blow strength works for everything. |
| Magnetic separator | Effectively yes — you have a preference for grade or recovery, and it does not change. |
| Ore crusher | Effectively yes — if you always feed the same next machine. |
| Fluidized bed | Only changes when the *feed* changes, which is rare. *(No longer the player's problem: the drum now brackets and centres itself in the boiling band for whatever it was fed — see the update above.)* |
| Solar retort | **No** — the sun moves, so the focus that was right is wrong an hour later. *(No longer the player's problem: the mirror now computes that right answer itself, every tick — see the update above.)* |
| Winnowing table | It has no dial at all, and is none the worse for it. |

Six sliders out of seven are a setup step wearing the costume of an ongoing decision. A control
that is correct to ignore is worse than no control: it takes panel space, it takes a player's
attention once, and it teaches them that panels are decoration.

**And a slider is the wrong verb anyway.** This mod's premise is a person doing engineering with
their hands in a suit. A continuous 0..1 handle in a floating window is the idiom of a control
room, and the control room is exactly what the player has not built yet.

## 1. The rethink: a setting is a calibration, and calibrations drift

Replace *adjust it whenever you like, for free, from a menu* with:

1. **You set it on the machine, with a tool, and it takes time.** No GUI handle. A wrench on the
   block, held, while the machine is stopped. That is the early-tier verb: manual work.
2. **It drifts.** Use moves the setting away from where you put it, at a rate the machine decides.
   So "set and forget" becomes *set, and come back* — which is maintenance, and maintenance is
   what an engineer's day is actually made of.
3. **The panel shows the gap.** What you set, what it is now, and what that is costing you. The
   panel stops being a control and becomes an **instrument**, which is what it was always better
   at.
4. **Automation removes the drift, later.** A servo on the wire layer holds the setting against it,
   for power. That is the reward for the electrical tier, and it is a reward you can *feel*,
   because you spent hours re-setting the thing by hand first.

### 1.1 Why drift is not a chore tax

A chore is a timer that asks for a click. This is not one, because **the drift is legible and its
consequence is legible**: the crusher's jaws open up, the grind gets coarser, liberation falls, and
the panel says all three. A player who ignores it is not punished by a hidden number — they watch
their yield fall and choose whether the walk is worth it.

It is also true. Jaw crusher liners wear, the closed side setting opens as they do, and plants
measure it on a schedule with a lead ball crushed between the jaws. Operators re-shim it. That is a
real job, and it is a better one than dragging a handle.

### 1.2 What each machine's drift actually is

| Machine | What drifts | Why, really | Set by | Service every |
|---|---|---|---|---|
| Ore crusher | jaw gap opens | liner wear — the textbook case | wrench | 900 work (~6 batches) |
| Cold forge | blow strength falls | the ram's spring takes a set | wrench | 800 work (~30 blows) |
| Magnetic separator | field weakens | the magnet warms with use | wrench | 1300 work (~10 drums) |
| Carbonyl refiner | — | it heats straight to the point where both halves of the process run at once | **auto** — no handle at all | never |
| Fluidized bed | — | it brackets and centres itself in the boiling band for whatever it was fed | **auto** — no handle at all | never |
| Solar retort | — | the sun moves the answer already | **auto** — no handle at all | never |
| Winnowing table | — | it has no setting at all | — | never |

### The split that decides whether a machine keeps its handle

Not every setting is the same kind of thing, and the first version of this design got that wrong by
taking the slider off everything that drifted.

* **Set once, then left** → wrench, no handle in the window. The jaw gap you chose for this ore,
  the blow for this billet, the field for this feed. These are the settings the complaint was
  about: you pick one and never touch it again, so a slider was decoration.
* **Moved while it runs** → the dial stays, and the wrench only re-zeroes the instrument. Nothing
  in the game is in this category any more — see the next bullet.
* **Moved while it runs, but not by the player** → no handle at all, not even a wrench. Three
  machines, all of which used to be in the bullet above and turned out to have an actual formula
  for the "right value that keeps changing":
  - The retort's setting has to track something that changes *continuously* (the sun), so
    neither a one-time wrench setting nor an occasional dial drag is the right verb — the only
    honest interface is the machine computing its own answer every tick.
    `RetortProcess#targetK()` + `SolarConcentrator#focusFor` do exactly what a player used to do
    by eye, with the process's own safe window as the target instead of a guess
    (`RetortAutoFocusTest`, Minecraft-free, proves it never overcooks across every sunlight
    level for both processes).
  - The refiner's "journey" turned out not to need two stops at all: `Carbonyl.formingFraction`
    never falls away above its own threshold, so a vessel held continuously at
    `Carbonyl.DECOMPOSING_COMPLETE_K` forms and decomposes at once, the whole batch, with
    nothing left to accumulate. `CarbonylRefinerBlockEntity#setpointK()` picks that one target
    whenever there is a charge or held gas — the underlying chemistry it never lets the vessel
    reach is proven directly, Minecraft-free, by
    `CarbonylTest#theGapBetweenTheTwoTemperaturesFormsPoisonAndNeverDestroysIt`.
  - The bed's "trim against the grind it was fed" turned out to be exactly what a player already
    did by bracketing the two failures and sitting between them —
    `FluidizedBedControl#matchedDialFor` does that same bisection itself, against the same
    `CentrifugalBed.regimeAt` the player used to read by eye, and centres in the band rather than
    pinning to either edge (`FluidizedBedTest#matchedDialAlwaysLandsInTheBoilingBand` and
    `#matchedDialSitsAwayFromBothEdgesOfItsOwnBand`, both Minecraft-free).

  None of the three is the servo from §6 — no electrical tier, no wire, no power draw — it is
  that "operator skill" here was never a skill at all, just watching a number and matching it,
  which is exactly the job a formula does better.

A dial on a setting nobody moves is the decoration this design deletes. A wrench on a setting the
operation requires moving is much worse than the decoration was.

### The rate is stated as work-to-service, not as a slope

The first cut carried per-work figures like `0.00055`, and nobody — including the person who wrote
them — could say from the number whether a crusher wanted a wrench twice an hour or twice a week.
They were wrong by about two orders of magnitude: a cranked machine does four work a tick, so a
crusher went a whole range out of true in under a minute of grinding. That is not maintenance, it
is a machine that eats itself.

`Drift` now states **how much work a machine gets through before the panel says it is worth the
walk**, and the slope is derived from it. `CalibrationTest` holds every interval against the rate
the game actually charges work at, and requires each to land between six seconds and five minutes
of *solid cranking* — the worst case, since nothing consumes work faster than a player standing
there turning the handle.

## 2. What the player does

* **Wrench on a machine** → the calibration procedure. Three seconds, machine stopped. The same
  verb on every machine (rule 8), because it is the same job. On a wrench-set machine a click also
  moves the setting one notch — sneak to go the other way — because adjusting and re-shimming are
  one job on a real machine. Ten notches cross the range.
* **The wrench has to act before the block does.** Every one of these machines opens its panel on
  right-click and *consumes* the interaction doing it, so an ordinary item hook never runs on them:
  the panel opened and the tool in the player's hand did nothing at all. `onItemUseFirst` is the
  phase for a tool whose business is with the block rather than with its menu.
* **The panel** shows `set 120 µm · now 165 µm · liberation 41 %`, with the drift drawn as a
  distance rather than a number, and the good band marked. Read-only.
* **A servo part**, wired and powered, holds one machine's calibration. Cheap in power, expensive
  in that it needs the electrical tier and a run to the machine.

## 3. Model (Minecraft-free, rule 1)

`Calibration`:

* `set` — where the player put it, 0..1.
* `drifted(work)` — where it is now, after that much use.
* `driftRate(kind)` — per machine, from the table above.
* `isWorthResetting(set, now)` — the judgement the panel prints, so the screen decides nothing
  (rule 25).
* `held(...)` — what a servo does: drift cancelled while it is powered.

## 4. Test plan (rule 12, before the code)

1. **A machine you never touch gets worse, visibly.** Run it for an hour of work and the setting
   has moved, the yield has fallen, and the panel says both.
2. **Re-calibrating puts it back exactly.** No slow loss that cannot be undone — that would be a
   chore tax with extra steps.
3. **Drift is proportional to use, not to time.** A machine standing idle stays where it was; the
   suit's wear model already draws this distinction and it is the right one.
4. **A powered servo holds it.** The same hour with a servo wired in leaves the setting where it
   was, and the servo costs power for the whole hour.
5. **An unpowered servo is not a servo.** Cut the run and drift resumes — the part is not a
   permanent upgrade, it is a machine that needs feeding.
6. **The retort, the refiner and the bed are exempt from drift, and none has a control any
   more.** There is nothing to wear or drag on any of the three; `RetortAutoFocusTest`,
   `CarbonylTest#theGapBetweenTheTwoTemperaturesFormsPoisonAndNeverDestroysIt` and
   `FluidizedBedTest#matchedDialAlwaysLandsInTheBoilingBand` (all Minecraft-free) are where each
   one's own invariant is actually proven now.
7. **The player is never stuck.** However far a machine has drifted, one calibration fixes it, and
   calibrating never costs a resource — only minutes.

Each gets a mutation that must fail it.

### 4.1 What the first build got wrong, and what guards it now

| Bug | Guard |
|---|---|
| The wrench could not reach any machine — the panel ate the click | `scenario_wrench_sets_a_machine_with_no_dial` |
| Calibrating cost nothing, because the machine kept working | `scenario_calibrating_stops_the_machine` |
| Rates tuned against a guess, so a crusher ruined itself in 50 seconds | `everyMachineAsksForAWrenchOnASchedulePeopleWouldAccept` |
| A drifting crusher jammed its own output slot after one batch | `aSizeBandIsWiderThanTheDriftAMachineIsAllowedToKeep` |
| The wrench moved the bed's dial instead of re-zeroing it *(the bed has no dial left to move — this guard, `scenario_wrench_rezeroes_without_moving_a_dial`, was removed along with the mechanic it guarded; see the update note at the top)* | — |
| A wrench-set machine kept a draggable bar the server ignored | `aWrenchSetMachineHasNoDialAtEitherEnd` |
| Drift charged against the clock rather than against use | `scenario_only_work_drifts_a_setting` |

### 4.2 Where drift meets the product

A crusher stamps its output with the gap it was ground at. Once the jaws drift, every batch comes
out a hair different — and an exactly-stamped product refuses to stack with the batch before it, so
the machine jams its own output slot after one batch. Nothing failed; both halves were correct.

The fix is the one the industry already uses: material is graded into **size bands**, not stamped
with a reading. `Comminution.GRADES` sets the band count, and a band must be at least as wide as
the drift the panel tolerates before it asks for a wrench — otherwise a machine nobody has
neglected still changes grade mid-run.

Re-setting the jaws *does* change the band, so a machine wrenched to a new gap stops until the
player takes the old grade out. The panel says so, which makes it a machine waiting rather than a
machine broken.

## 5. What this replaces and what it deletes

**Deleted:** three GUI sliders — crusher, separator, forge — and with each the whole class of bug
that came with it: the mouse mapping, the hit box, the knob position, and the three literals that
have to agree. `MachineSettingPayload` now refuses a value for any wrench-set machine outright,
rather than relying on its switch having no arm, because "no arm" is indistinguishable from the
hole that made the refiner's dial do nothing for its whole life (rule 39).

**Also since deleted:** the dials on all three remaining machines — the retort's, the refiner's,
and the bed's. Unlike the first three, none of these was decoration — §0's own table is right
that each tracked a genuinely moving target (the sun; the journey between two temperatures; the
grind actually fed in) — but a correct-and-changing answer is still not a *decision*, and
computing each one turned out to be strictly a formula (`SolarConcentrator#focusFor` already
existed to draw the retort's panel marker; the only change was letting it drive the machine
instead of only the ghost). See the update note at the top.

**Lifted, not copied:** the whole mechanic lives in `ProcessingBlockEntity`. A machine joins in by
naming a `Drift` and nothing else — the wear, the wrench, the settling, the save, the panel and the
debug command all follow from that one declaration. Five copies of one mechanic would have been
five places to fix it and four of them missed (rule 20).

**Was not in the first slice:** the servo. Calibration and drift shipped with the wrench alone,
because automation is only a reward if the manual version shipped first and was felt. It has been
felt; §6 is the reward.

## 6. The servo — automation removes the walk, not the physics

### 6.1 What it is

**A fourth stud on the machine's terminal strip, labelled `servo`.** No new block, no new slot, no
new panel: a machine already publishes a terminal strip that a wire can land on, and a closed-loop
positioner is exactly the sort of thing you wire to a machine.

It holds while **both** are true:

* a live signal is landed on the `servo` stud, and
* the machine is actually **drawing power** this tick.

Crank a servoed machine by hand and the servo is dead — nothing is drawing, so nothing is holding.
That is the tier explaining itself: the servo is what electricity buys, and a machine turned by
somebody's arm is not on the tier yet.

### 6.2 It holds to a deadband, not to a point

The obvious version — a powered servo cancels drift entirely — is the wrong one. It turns the
mechanic **off** for anybody past the electrical tier, so the whole of §1 becomes an early-game
inconvenience that automation deletes, and the machines stop being machines again.

A real positioner does not hold a point either. It holds a **band**: it corrects when the error
grows past what it can see, so the setting wanders inside its own resolution and never leaves it.
So:

* Drift accumulates as normal until the error reaches `Calibration.SERVO_DEADBAND`.
* From there the servo keeps it, and the error stops growing.
* The deadband is comfortably under `WORTH_RESETTING`, so a servoed machine **never asks for a
  wrench** — that is the reward — but it is not at zero either, and the panel shows the small
  standing error honestly.

The player who wants a machine dead-on still walks over with a wrench. They will not need to.

### 6.3 A servo does not calibrate

Powering a servo on a machine that has already drifted 0.1 out of true must **not** snap it back.
A servo holds where it finds things; putting a machine right is a person with a tool. The rule is
"the error stops growing", never "the error is zero" — an implementation that read the held state
at display time rather than charging it against the wear would have given the player free instant
recalibration for the price of one wire, which is a much bigger reward than the tier is selling.

### 6.4 Two signal inputs on one block make "any input live" an unsound question

The strip's enable stud already exists, and the enable is read as *"is any signal input of this
block live"*. That was sound while a machine had exactly one kind of input. It stops being sound
the moment there are two: **wiring a servo would switch on a machine whose enable line is dead**,
which is the sort of interaction bug that reads as the machine ignoring its own controls.

So signal reads become label-scoped — `anyInputLive(level, block, "enable")` — and the enable asks
only about enable studs. This is the same lesson as rule 39 in a different coat: a question that
cannot distinguish between two answers will eventually be asked when it matters.

### 6.5 Test plan (rule 12, before the code)

1. **A powered, wired servo stops the drift growing.** Run a machine well past its service
   interval with the servo live: the error sits at the deadband and the panel never asks for a
   wrench.
2. **And it does not put the machine right.** Drift a machine first, *then* power the servo: the
   error it already had is still there.
3. **An unpowered servo is not a servo.** Cut the run and the drift resumes from where it was — the
   part is not a permanent upgrade, it is a machine that needs feeding.
4. **An unwired stud does nothing.** A machine with no wire on the servo stud drifts exactly as it
   did before the feature existed; nobody's base changes because a feature shipped.
5. **A servo wire does not enable a disabled machine.** Wire the servo, leave the enable line dead,
   and the machine stays off.
6. **The deadband is under the service threshold.** Otherwise the reward is a machine that still
   asks for a wrench, and the wire bought nothing.
