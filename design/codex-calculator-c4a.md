# Leaf plan — C4a, the first calculator, end to end

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Every test is a player scenario (rule 11) entered through the
> door the player uses (rule 13); plan the test before writing it (rule 12) and prove it can fail.

Status: **built 2026-08-21.** `sim/codex/Calculator` + `Calculators` (the comminution
calculator), `{calc:}` markup, the panel (`CodexUi.calc`/`inputRow`/`outputRow`,
`NoWheelSlider`), both pages embedding it, and all four planned guards
(`CalculatorSourceTest`, `CalculatorCoverageTest`, `CalculatorTest`/`CalculatorsTest`,
`CalculatorTruthTest`) are in and compiling. `CalculatorTruthTest` is a gametest
(`scenario_comminution_calculator_predicts_the_crusher`) — written and wired
(`GameTestRegistrationTest` confirms it), **not yet run**: gametests need a booted
Minecraft server, which is the user's own to launch, not this session's. §1's three findings
were real; the shape they forced is what got built, not the parent's original guesses.

---

## 0. Why this leaf, and what it is

C4 as written in the parent is not a leaf. It is 21 calculators, a markup block, a panel widget,
sparklines, world prefill, and four guards. Built as one lump it would be the plumbing set again:
correct physics, 300 green tests, and nothing a player can reach.

So C4 decomposes into six, and **C4a is one calculator, end to end** — model, registry, markup,
panel, and both guards that make the claim worth anything. One vertical slice through every layer,
so the next seven calculators are a table entry each rather than a system each.

| Leaf | Ships | Depends on |
|---|---|---|
| **C4a** | `Calculator`/`Calculators`, the comminution calculator, `{calc:}` markup, the panel, `CalculatorSourceTest` + `CalculatorTruthTest` | — |
| **C4b** | sparklines under each output (parent §7) | C4a |
| **C4c** | the rest of the per-machine roster (parent §5.1) | C4a |
| **C4d** | the per-system roster (parent §5.2) | C4a |
| **C4e** | prefill from the world — **re-scoped, see §1.1** | C4a |
| **C4f** | the magic roster (parent §5.3) | C4a + the magic tier existing at all |

C4a deliberately picks **comminution** as its one calculator: the crusher is the most-used machine
in the mod, `ore/processing` and `ore/calibration` are pages that already exist to put it on, and
it is the only candidate with a gametest already standing
(`scenario_a_drifting_crusher_still_fills_a_sack`) that the truth guard can be built beside.

---

## 1. What checking the parent design against the code found

Three things in [codex-calculator.md](codex-calculator.md) cannot be built as written. Naming them
here rather than discovering them mid-build is the whole point of a leaf plan.

### 1.1 Prefill (parent §4) has no data path, and C4e is re-scoped

The parent's headline feature is *"open the codex while looking at a crusher and the inputs arrive
set to that crusher's gap."* **There is no client-side copy of that gap to read.**

`ProcessingBlockEntity` has no `getUpdateTag`, no `getUpdatePacket`, and no other sync override —
verified by reading the file. Every machine reading reaches the client exclusively through
`ProcessingMenu`'s `ContainerData` (`ProcessingMenu.dataFor`, `DATA_SETTING` etc.), which exists
only while **that machine's own screen is open**. The codex is a different screen; the two cannot
be open at once. Rule 26 is not a caution here, it is a wall: the client genuinely does not hold
the object.

Three ways out, none of them free, and this leaf picks none of them — it defers the choice to
C4e with the options written down:

1. **Prefill only from the machine screen.** A "explain this" control on `MachineFrame` opens the
   codex at the right page with the values passed across, because at that instant the menu *is*
   open and the data *is* there. Cheapest, honest, and loses the "look at it" framing.
2. **A client-side last-seen cache.** The machine screen publishes its readings into a
   client-side holder as it closes; the codex reads that. Cheap, but it is a stale reading with no
   way to know it is stale, which is the `no sun` fault wearing a new coat.
3. **A real sync path.** Give `ProcessingBlockEntity` an update tag carrying the published
   readings. Correct, and it is a change to every machine in the mod plus its save/wire format
   (rule 60), which is not a codex-sized decision.

**C4a builds no prefill at all**, and the panel's presets are honest defaults rather than a lie
about your machine. Parent §4's three constraints survive intact for whenever C4e happens.

### 1.2 The coverage guard (parent §5) cannot be written as stated

Parent §5: *"Every machine with a screen gets one — that is a coverage guard... against
`ProcessingMenu.Kind`."* `ProcessingMenu.Kind` has **sixteen** constants (`CRUSHER`, `SEPARATOR`,
`FORGE`, `RETORT`, `WINNOWER`, `REFINER`, `FLUIDBED`, `ELECTROLYSIS`, `SLS`, `CRACKING_TOWER`,
`POLYMERIZER`, `WATER_ELECTROLYZER`, `SABATIER_REACTOR`, `BOSCH_REACTOR`, `TROILITE_ROASTER`,
`SULFURIC_ACID_PLANT`). Parent §5.1 rosters **eight**. A guard demanding one per `Kind` fails on
the day it is written and stays failing for seven more leaves.

Worse, the eight missing ones are missing for a reason, not by oversight: several have no player
dial at all (`Drift.NONE`'s own javadoc names retort, refiner and fluid bed as machines that
compute their own setting — the retort aims its own mirror, the refiner heats to its one
setpoint). A calculator for a machine with nothing to set is rule 32's dead control, one layer up.

**So the guard C4a writes is the opposite direction:** every calculator in `Calculators.all()` is
embedded in a page that exists, and every `{calc:}` id in every page resolves to a registered
calculator. That is checkable today and catches the real failure (a calculator nobody can reach,
a page pointing at nothing). The `Kind`-coverage claim is deferred to C4c, which is the leaf that
would actually satisfy it, and it lands there as *"every `Kind` whose `Drift` is not `NONE` has a
calculator"* — a claim that can be true.

### 1.3 Comminution's inputs in parent §5.1 are not this mod's comminution

Parent §5.1 lists the comminution inputs as *"feed size, product size, work index, jaw gap"* —
that is a textbook Bond calculator. `sim/ore/Comminution` has no feed size, no product size and no
work index: it has **one** input, a `setting` 0..1, and `COARSEST_MICRONS`/`FINEST_MICRONS`/
`GRAIN_SIZE_MICRONS` are constants of the rock, not of the player. Three of the four listed inputs
would be controls that change nothing, which rule 32 says are worse than no control.

The second real input is not in the parent's list at all: **drift**. `OreCrusherBlockEntity.setting()`
is `calibratedSetting()`, i.e. `Calibration.after(calibratedTo(), Drift.CRUSHER, workSinceCalibration)`
— where you set the dial is not where the jaws are, and that gap *is*
[calibration.md](calibration.md)'s whole mechanic and `ore/calibration`'s whole page. So the
calculator's two inputs are **where you set it** and **how much work since you last calibrated**,
and its most valuable output is the difference between the two.

---

## 2. What C4a builds

### 2.1 `sim/codex/Calculator.java` — the contract

Minecraft-free (rule 25: the deciding lives where a unit test reaches it). Parent §3.2's shape,
with two changes, each argued:

```java
public interface Calculator {
    String id();
    List<Input> inputs();
    List<Output> compute(List<Double> values);

    record Input(String id, String labelKey, String unit,
                 double min, double max, double step, double preset) { }

    record Output(String id, String labelKey, String unit,
                  double value, String shown, Verdict verdict, String noteKey) { }

    enum Verdict { GOOD, MARGINAL, BAD, IMPOSSIBLE }
}
```

**`Verdict`, not `Band`.** `client/indicator/Reading.Band` already exists and means something
else — `NOMINAL`/`IDLE`/`WARNING`/`CRITICAL`, the severity of a machine's own state. Two enums
called `Band` meaning different things in the same UI layer is rule 16 exactly ("an identifier
names one thing, and the code must enforce it"), and the enforcement here is not naming the second
one `Band` in the first place.

**`shown` beside `value`.** The formatted string is a decision — how many digits, which unit
prefix, whether 0.0004 reads as `0.4 mm` — and rule 25 puts decisions in the model, not the
painter. It also makes §5's locale row testable without a screen.

### 2.2 `sim/codex/Calculators.java` — the registry, with the calculators nested inside it

Parent §3.3 wants one published set every consumer walks (rule 20). C4a adds a constraint the
parent could not know about: **`rule13_everySimModelHasAConsumerOutsideItsPackage` scans per file**,
and its `world` is main-minus-sim. A `ComminutionCalculator.java` sitting in `sim/codex/` and
referenced only by `Calculators.java` (also in `sim/`) is flagged as unconsulted the moment it is
written, and the fix would be to name it pointlessly in a screen.

So the calculators are **nested types inside `Calculators`**, not files beside it. Two file names
in `sim/codex/` — `Calculator` and `Calculators` — both genuinely named by `CodexUi`, and the
registry stays the one place a new calculator is added.

### 2.3 The comminution calculator

Id `ore/comminution`. Everything below is a call into `sim/`; there is no arithmetic of its own.

| | id | range | step | preset | reads |
|---|---|---|---|---|---|
| **Input 1** | `dial` | 0 → 1 | `Comminution.gradeWidth()` | 0.5 | where the wrench set the jaws |
| **Input 2** | `work` | 0 → `Drift.CRUSHER.workToService() * 2` | one batch | 0 | work done since the last calibration |

Step 1 is `gradeWidth()` (= 1/8) rather than a chosen number, because that is the band the product
is actually stamped with (`Comminution.GRADES`) — a finer step would let the player set a value the
game cannot represent.

| Output | Computed by | Verdict from |
|---|---|---|
| `actual` — where the jaws really are | `Calibration.after(dial, Drift.CRUSHER, work)` | `GOOD` while `!Calibration.isWorthResetting(dial, actual)`, else `MARGINAL` |
| `size` — product size, µm | `Comminution.particleSizeMicrons(actual)` | plain |
| `liberation` — grains freed, % | `Comminution.liberation(size)` | `GOOD` ≥ 0.5, `MARGINAL` ≥ 0.3, else `BAD` |
| `work_per_kg` — effort per kg | `Comminution.workPerKilogram(size)` | `GOOD` under the preset's cost, `MARGINAL` under twice it, else `BAD` |
| `stamped` — the band the sack gets | `Comminution.graded(actual)` | plain |

The band thresholds are the one place C4a chooses numbers, and they are **UI, not physics** —
which is exactly the distinction `CalculatorSourceTest` has to be able to make (§2.5).

**IMPOSSIBLE has no case here**, and that is worth stating rather than leaving as an absence: a
jaw crusher has no unreachable setting — every dial position produces *some* grind. The enum
constant still exists for the separator and the retort in C4c, and the panel's note line is built
for it now so the first calculator that needs it does not also need new painting.

### 2.4 `workRequired()` moves into `sim/` — a small refactor C4a must do

Input 2 is in *batches* (a player counts batches, not abstract work units), and turning batches
into work needs the crusher's `workRequired()`:
`BASE_WORK + workPerKilogram(size) * 45`. That formula lives in `OreCrusherBlockEntity` today.

A calculator that copies it is a port, and rule 46 has the scar tissue. `Calibration.Drift`'s own
javadoc has already half-noticed this — *"Compare against `workRequired()` to read it in batches: a
crusher batch is about 150"* — a conversion that exists as a comment with a rounded number in it is
a conversion nobody can call.

So: `Comminution.workPerBatch(double particleSizeMicrons)` gains `BASE_WORK` and the `45`, the
block entity's `workRequired()` becomes a call to it, and the calculator calls the same method.
One implementation, two callers, and the truth guard in §3 is then comparing the crusher against
the thing the crusher runs.

### 2.5 `CalculatorSourceTest` — and the shape that makes it writable

Parent §2.1 wants: the compute path reaches `sim/`, and holds no floating-point literal outside
the input declarations. As stated that is not mechanically decidable — `inputs()` and `compute()`
sit in one file and a text scan cannot tell whose literal is whose.

The shape that makes it decidable, and which `Calculators` therefore has to follow: **every
calculator's `compute` is one method, and the scan reads from its signature to its closing brace.**
Ranges, steps and presets are in `inputs()`; verdict thresholds are `private static final`
constants above it, named and therefore reachable by a test (rule 38). Inside `compute` the only
things allowed are calls, comparisons against those named constants, and the `Output` records it
returns.

The scan strips comments and string literals first (rule 33 — a guard that greps text is satisfied
by prose, and this file is full of prose about physics).

---

## 3. Rule-10 plan

| | |
|---|---|
| **Does what** | Puts the mod's real comminution and calibration models into the codex as an instrument: two inputs the player drags, five outputs that move with them, colour carrying the verdict. It calls `Comminution` and `Calibration` — the same code the crusher runs — so it is incapable of disagreeing with the machine |
| **Player does what** | Opens the codex (K), goes to `ore/processing` or `ore/calibration`, drags the jaw-gap input and watches liberation rise while the work per kilogram rises faster; drags the work-since-calibration input and watches the jaws walk away from where they were set until the panel says it is worth the wrench |
| **Player sees what** | A framed panel inside the page: two labelled rows with a real handle, five output rows whose numbers are secondary to their colour, and a note line under any output that is `IMPOSSIBLE`. It is drawn with the codex's own LSS kit, so it reads as part of the book rather than a machine screen pasted in |
| **Learns it how** | It is in the teaching layer already. `ore/processing`'s prose says what liberation is and `ore/calibration`'s says what drift is; the calculator is where the player pushes on both. The two pages get one `{calc:ore/comminution}` line each |
| **Fails how** | An out-of-range input is clamped by the model and the panel shows it clamped, at the end of its travel, rather than accepting a value it did not use. An unknown `{calc:whatever}` draws a loud red bar naming the id (rule 18), never nothing. There is no prefill in this leaf, so there is no silent zero to show — §1.1 |
| **Proven how** | `CalculatorTruthTest` — the gametest builds a crusher, sets it, cranks it through real batches, reads the stamped band off the item that came out, and asserts the calculator predicted that from the same inputs. `CalculatorSourceTest` — `compute` reaches `sim/` and holds no unnamed literal. `CalculatorCoverageTest` — every registered calculator is on a page and every page's id resolves. `GuiTextTest`/`GuiLayoutTest` already cover that the panel's strings are drawn through a width-taking helper (rule 31) |

---

## 4. The panel, and the two interaction traps

Rule 23 in full: a control the player must operate has to read as operable. The existing recipe
for that is in memory and in `MachineFrame` — knob plinth, hover outline, one declared box driving
draw/hover/tooltip/click. On the LDLib2 stack the equivalents are `Slider.Horizontal` (verified:
`setRange`, `setValue`, `setOnValueChanged`, `sliderStyle(style -> style.sliderStep(...))`) inside
the same LSS panel classes the recipe grid already uses.

**Trap 1 — the wheel is claimed twice.** `Slider.Horizontal.onScrollWheel` changes the value and
**does not call `event.stopPropagation()`** (verified in LDLib2 source). The calculator sits inside
`contentScroll`, a `ScrollerView` that scrolls on the same wheel. Unhandled, rolling the wheel to
read further down a page would silently move a slider the cursor happened to be over — a control
the player did not touch changing the answer they are reading. This is the same class of conflict
that ruled `GraphView` out of the recipe diagram.

C4a's answer: the calculator's sliders **do not take the wheel at all.** A `MOUSE_WHEEL` listener
on each slider consumes nothing and lets the page scroll; value changes come from dragging the
handle, from the two step buttons at the ends of the track, and from typing. That is parent §7's
"three ways in" with the fourth, ambiguous one removed on purpose.

**Trap 2 — the decimal comma.** Parent §8 lists *"types a value with a comma (Russian locale)"* as
a behaviour, and the codex ships every page in `ru_ru`. `Double.parseDouble("0,5")` throws. Parsing
the typed field is a decision, so it lives in the model beside `shown` (§2.1) and gets a unit test
per locale rather than a screen test.

The panel remembers its inputs per page for the session (parent §7), client-side, in the existing
`Session` object in `CodexUi` — not persisted, because a value remembered across restarts with no
visible reason for being what it is, is the same fault as a stale prefill.

---

## 5. Test plan (rule 12)

**Variants.** Each input at min, max, preset, one step below min, one step above max, and
non-finite (`NaN`, `±Infinity`). `work` = 0 (nothing since calibration), = `workToService` (exactly
the nag threshold), = twice it (clamped by `Calibration.after`'s own `Math.clamp`). Dial at 0 and
at 1, where `after()` clamps and the drift has nowhere left to go. Every `Verdict` the roster can
produce (`IMPOSSIBLE` is unreachable for this calculator — stated, not silently missing). A page
with zero, one and two `{calc:}` blocks. An unknown id. `{calc:}` with an empty id. Locale `en_us`
and `ru_ru`.

**Player behaviours.** Drags a handle past the end of the track. Types `0,5` and `0.5` and `-1`
and `abc`. Sets the dial, then drags `work` up until the panel says the wrench is worth it, then
walks to a real crusher and finds it agrees. Rolls the mouse wheel over a slider expecting the page
to scroll (trap 1). Opens the calculator on a page for a machine they have never built. Leaves the
page and comes back within one session, expecting their inputs. Follows a link out and back.

**World events.** Resource reload while a page holding a calculator is open — `CodexLoader`
rebuilds and the id may no longer resolve. Locale switch with a calculator open. Window resize and
GUI-scale change mid-drag. The truth gametest's own crusher drifting *while* the batch it is
comparing runs.

**Expected outcome.** Per row at the test. The headline claims:

- An out-of-range or non-finite input is clamped by the model, and the value the panel shows is
  the value the model used — never one the player typed and the model ignored.
- An unknown `{calc:}` id draws a loud red bar naming the id, and the rest of the page still
  renders — a page does not lose its remaining blocks to one bad line.
- **The calculator's predicted stamped band equals the band a real crusher actually stamps**, from
  the same dial and the same work, in a real world, through the item that came out of the slot.
- Rolling the wheel over a calculator scrolls the page and leaves every input where it was.

**Deliberately uncovered.** Whether the panel *looks* right — rule 4's `runClient` and a
PLAYTEST.md section, because no gate draws a frame (rule 15). The sparkline, which is C4b. Prefill,
which is C4e and does not exist here. Whether the band thresholds in §2.3 are *good* thresholds;
they are UI judgement and a playtest question, not an arithmetic one.

---

## 6. The mutations, run before this is called done (rule 12's second half)

Parent §8 names the order, and it is right — the truth guard's own mutation goes first, because it
is the one thing this whole system exists to prove.

1. **Change a constant in `sim/ore/Comminution`** (e.g. `GRAIN_SIZE_MICRONS` 120 → 200) and
   confirm `CalculatorTruthTest` goes red **without anyone touching the calculator.** If it stays
   green, the test is comparing the calculator to itself rather than to the machine — rule 13's
   exact trap, and the scenario is worthless until it fails here.
2. **Plant one floating-point literal inside a `compute` body** and confirm `CalculatorSourceTest`
   catches it. A source scan never seen failing against a planted literal is a scan satisfied by
   absence (rule 33).
3. **Remove the `{calc:ore/comminution}` line from both pages** and confirm
   `CalculatorCoverageTest` catches the now-unreachable calculator.
4. **Make `compute` return the raw double for `shown`** and confirm the `ru_ru` formatting test
   goes red — the locale row is the one most likely to be written as a test that cannot fail.

---

## 7. What C4a is not

- **Not the roster.** Seven more machine calculators and eight system ones are C4c and C4d. C4a
  ships one, and ships the shape they slot into.
- **Not prefill.** §1.1 — there is no data path, and inventing a stale one is worse than the
  honest preset.
- **Not a sparkline.** C4b. The panel leaves the room for it rather than being rebuilt around it.
- **Not a solver.** Parent §9 stands: it answers what happens if, never what to set.

---

## 8. Open questions

1. **Should `work` be labelled in batches or in work units?** Batches are what a player counts;
   work units are what the model takes. §2.4's `workPerBatch` makes either possible. Batches are
   the better label and the conversion is exact — but a batch is only a fixed amount of work at a
   fixed grind, and the grind is input 1. So "batches" is itself a function of the other input,
   which is either a nice touch or a confusing one. Wants a playtest.
2. **Does the panel belong inline in the prose column, or pulled out?** The parent's C0 design had
   an "aside-eligible" concept for exactly this; the LDLib2 rebuild does not have it (see
   [codex-rework.md](codex-rework.md)'s implementation note). Inline is what C4a builds, because
   it is what the current page column supports without inventing a second layout mode.
3. **Do the two pages get the same calculator, or two views of it?** `ore/processing` cares about
   liberation and `ore/calibration` cares about drift. One calculator on both pages is simplest and
   is what C4a does; whether a per-page "which outputs to show" filter is worth having is a
   question for when a third page wants it, not before (rule 20's own warning about lists).
