# System Design — The codex calculator

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **C4a built 2026-08-21** — see
[codex-calculator-c4a.md](codex-calculator-c4a.md). **C4c under way 2026-08-21**: `ore/
separation` built and embedded in `ore/processing.md` §2, same shape as C4a (real inputs
checked against `MagneticSeparatorBlockEntity` first — §5.1's "field strength, feed grade,
particle size" also did not match the real machine; see `Calculators.SeparationCalculator`'s
own javadoc for the two departures). Five calculators remain in C4c's own roster (liberation
already folded into `ore/comminution`): winnowing, work hardening, retort, Mond,
fluidization. **C4b, C4d–C4f still design, written before code.**
Decomposed into six leaves 2026-08-21 — see the note below; three sections of this document
cannot be built as written and the leaf plan says why.

---

## Decomposition note — 2026-08-21

This document is a system design, not a leaf plan, and rule 10 wants every leaf planned in writing
before code. C4 is 21 calculators, a markup block, a panel, sparklines, world prefill and four
guards; built as one lump it is the plumbing set again — correct physics, green tests, nothing a
player can reach. So it splits six ways, and the first leaf is planned in full in
**[codex-calculator-c4a.md](codex-calculator-c4a.md)**:

| Leaf | Ships |
|---|---|
| **C4a** | the contract, the registry, **one** calculator (comminution), `{calc:}`, the panel, the truth + source guards |
| **C4b** | sparklines (§7) |
| **C4c** | the rest of the per-machine roster (§5.1) |
| **C4d** | the per-system roster (§5.2) |
| **C4e** | prefill from the world (§4) — **re-scoped, see below** |
| **C4f** | the magic roster (§5.3) |

**Checking this design against the code it names turned up three things it cannot have as
written.** All three are argued in full in the leaf plan's §1; in short:

1. **§4's prefill has no data path.** `ProcessingBlockEntity` has no `getUpdateTag`/
   `getUpdatePacket`; every machine reading reaches the client only through `ProcessingMenu`'s
   `ContainerData`, which exists only while *that machine's* screen is open — and the codex is a
   different screen. "Look at a crusher, open the codex" cannot read the crusher. Three ways out
   are written down in the leaf plan; C4a builds none of them and ships honest presets instead.
2. **§5's coverage guard fails the day it is written.** `ProcessingMenu.Kind` has sixteen
   constants; §5.1 rosters eight, and several of the missing eight have no player dial at all
   (`Drift.NONE` — the retort aims its own mirror, the refiner heats to its one setpoint), so a
   calculator for them would be rule 32's dead control one layer up. The guard is inverted for
   C4a — every registered calculator is reachable on a real page — and the `Kind` claim moves to
   C4c as *"every `Kind` whose `Drift` is not `NONE`"*.
3. **§5.1's comminution inputs are not this mod's comminution.** "Feed size, product size, work
   index, jaw gap" is a textbook Bond calculator; `sim/ore/Comminution` takes one `setting` and
   holds the rest as constants of the rock. Three of the four would be controls that change
   nothing. The real second input is **drift** — `calibratedSetting()` versus what was set — which
   §5.1 does not list and which is [calibration.md](calibration.md)'s entire mechanic.

---

## 0. The problem

The codex teaches with prose and a generated diagram. Both are *about* a machine in general, and
the player's question is never general. It is:

> *I have this rock, I want that grade, what do I set the gap to — and is this crusher even the
> right machine for it?*

Today the only ways to answer that are: guess, run the machine and watch, or read the Java. The
mod models Bond's law, a liberation curve, Ergun's correlation, view factors, tissue nitrogen
loading and conductor heating — **every one of those is a question a player has, expressed as a
function nobody can evaluate without playing it out.**

And there is a second problem underneath, which is the one that makes this structural rather than
a nicety. Rule 30 exists because *"three documents in a row disagreed with the game, silently."*
A guide that states a number is a copy of that number. Rule 46 says a **port of a model is a
second copy of it** and that reading its constants is not enough — the codex diagram generator
was caught drawing a square root as a cube root with every constant perfectly fresh.

**A calculator that calls the real model cannot drift.** It is not a second copy; it is the same
code with a face on it. That is the actual argument for building this: it is the only form of
documentation in the mod that is *incapable* of lying.

---

## 1. What it is

A **calculator** is a block you can put in any codex page:

```
{calc:ore/comminution}
```

It draws as a small instrument panel inside the page: a few inputs the player can set, and one or
more outputs that update as they move. Nothing is submitted; there is no button. You drag a value
and the answer moves with it, which is what makes the *shape* of the function visible — that
grinding to half the size costs four times the work is something you feel with a finger, and no
paragraph has ever taught it.

**Colour carries the judgement, numbers are secondary** (§0.5.0 of PLAN.md). Every output can
declare bands, so a setting that is merely legal and a setting that is right look different.

---

## 2. The three rules this system exists under

### 2.1 A calculator calls the model. It never reimplements it.

`Comminution.workIndexEnergy(...)` is what the crusher runs. The calculator calls **that**. A
calculator containing arithmetic literals is a port, and rule 46 already has the scar tissue to
prove ports go stale silently.

**Guard:** `CalculatorSourceTest` — the compute path of every calculator must reach a class under
`sim/`, and the calculator's own body may not contain a floating-point literal outside the input
declarations (defaults, ranges and steps are allowed and are UI, not physics). The scan strips
comments and string literals and matches whole identifiers, per rule 33.

### 2.2 A calculator decides; the screen paints.

Clamping, snapping to steps, choosing which band an output is in, deciding an input combination is
impossible — all of it is a decision, and decisions live in a Minecraft-free class (rule 25). The
screen receives rows and draws them.

This is not extra work. It is what makes the calculator testable at all, and it is why the
calculator can be held against the machine (§2.3) rather than eyeballed.

### 2.3 The calculator is held against the machine, in a scenario.

The guard that matters is not "the calculator computes what the calculator computes". It is:

> Build the machine. Set it to X. Run it. Read what came out. **Assert the calculator predicted
> that**, from the same X, within the band it claims.

That is rule 13's *same door* applied to documentation, and it is the whole reason to trust a
number in the book. If the machine's physics changes, this goes red — not the diagram freshness
check, not a constant comparison: the actual claim.

**Guard:** `CalculatorTruthTest`, one scenario per calculator that has a machine behind it.

---

## 3. Shape

### 3.1 The markup

One new `CodexMarkup.Block`:

```java
record Calc(String id) implements Block { }
```

Parsed from `{calc:<id>}` on a line of its own — deliberately the same brace syntax as
`{item:...}`, so there is one spelling to learn. An unknown id is a **loud** failure: the page
draws a red "no such calculator: x" bar rather than nothing, because rule 18 says the error path
is the loudest path and a silently-skipped calculator is a page that quietly lost a third of its
content.

### 3.2 The model

Minecraft-free, in `sim/` or beside the model it fronts:

```java
public interface Calculator {
    String id();
    List<Input> inputs();
    List<Output> compute(Inputs values);

    record Input(String id, String labelKey, String unit,
                 double min, double max, double step, double preset) { }

    record Output(String id, String labelKey, String unit,
                  double value, Band band, String noteKey) { }

    enum Band { GOOD, MARGINAL, BAD, IMPOSSIBLE }
}
```

`IMPOSSIBLE` is separate from `BAD` on purpose: *"this crusher cannot reach that product size at
all"* is a different sentence from *"it can, badly"*, and collapsing them is how a player concludes
the machine is broken.

### 3.3 The registry

`Calculators.all()` publishes the set once and every consumer walks it — registration, the
coverage guard, the truth guard, the language provider (rule 20). A hand-written list in three
places is how the winnowing table shipped with no JEI page at all.

---

## 4. Prefill from the world

The feature that turns this from a reference table into a tool: **the calculator can be filled
from the machine in front of you.**

Open the codex while looking at a crusher, and the comminution calculator's inputs arrive already
set to *that crusher's* gap, its current calibration drift, and the feed in its input slot. The
page stops being about crushers and becomes about yours.

Three constraints, each from an existing scar:

1. **It reads the published reading, not the block entity's fields.** Rule 26 — a field on a block
   entity is server state and the client holds a different object. The prefill uses the same
   `Reading` the gauge draws.
2. **A machine that publishes nothing says so.** The panel shows *"no reading"* on that input and
   leaves the preset in place. It never shows a zero, because a zero is a measurement and the
   absence of one is not (this is the `no sun` fault, arriving through a new door).
3. **Prefill is a starting point, not a lock.** The player can drag from there. A calculator whose
   inputs cannot be moved is a readout, and there is already a system for those.

---

## 5. The roster

Every machine with a screen gets one — that is a coverage guard, not an aspiration (rule 20 +
rule 29: a scan that names its subjects is checked for what it did not name, against
`ProcessingMenu.Kind`, which is the same enum that decides a machine *has* a screen).

### 5.1 Per machine

| Calculator | Inputs | Outputs | The model it calls | What it teaches |
|---|---|---|---|---|
| **Comminution** (crusher) | feed size, product size, work index, jaw gap | energy per tonne, throughput, whether the gap can reach that size | `sim/ore` Bond's law | halving the size costs four times the work |
| **Liberation** (crusher) | grind size, mineral grain size | liberated fraction | the liberation curve | grinding past liberation is pure waste |
| **Separation** (separator) | field strength, feed grade, particle size | recovery %, product grade | `sim/ore` | **the trade-off is a curve, and both ends are bad** |
| **Winnowing** (winnower) | gas velocity, size spread | cut point, misplaced fraction | `sim/ore` | where you put it decides everything |
| **Work hardening** (forge) | passes, reduction per pass | hardness, remaining ductility, crack risk | `sim/metal` | there is an optimum and it is not the last pass |
| **Retort** (retort) | solar flux, aperture, vessel mass, target temp | time to temperature, water yield per charge | `sim/thermal` + `sim/chem` | the sun moves, so this is the one live dial |
| **Mond** (refiner) | vessel temperature, CO partial pressure | carbonyl formation vs decomposition rate, purity | `sim/chem` | two temperatures, and the gap between them *is* the process |
| **Fluidization** (fluid bed) | grain size, gas density, velocity | minimum fluidization velocity, terminal velocity, the operating window | `sim/chem` Ergun | too slow is a heap, too fast is a chimney |

### 5.2 Per system — the ones players will actually open every session

| Calculator | Question it answers |
|---|---|
| **Air budget** | this room, this pressure — how many moles, how many candles, how many hours for two people |
| **Scrubber life** | this cartridge, this crew, this room — when does CO₂ get away from me |
| **Airlock cycle** | this chamber, this pump — how long a cycle, how much gas per cycle, what it costs a day |
| **Conductor sizing** | this current, this length — voltage drop, heating, which fuse (the `electrical/sizing` page finally computes what it explains) |
| **Solar autonomy** | this array, this battery, this load — do I survive the night, and by what margin |
| **Radiator** | this heat load, this view factor — what area, what equilibrium temperature |
| **Decompression** | this pressure schedule — tissue N₂ load and a safe ascent, before the bends rather than during |
| **Pre-breathe** | this suit pressure — how long before I can go out |

### 5.3 Magic (phases A2+)

**This table is the roster of record** (rule 20 — it used to exist here and in
[astra-incognita.md](astra-incognita.md) §9.4 at once, which meant a sixth calculator needed two
edits and would have got one). The tier's argument for them is in
[astra-incognita.md](astra-incognita.md) §9.4; the calculators themselves live here, under this
system's guards.

| Calculator | Question |
|---|---|
| **Coherence budget** | my site: temperature, dB, dose, pressure, field — what τ, **which term dominates**, and what one more stage would buy |
| **Hold time** | this τ, this run — success probability, expected attempts, expected time |
| **Fringe** | path difference, wavelength — fringe spacing, and it matches what is drawn in the world |
| **Exposure** | this target, this plate — exposure time, and the window between under and over |
| **Flare window** | forecast, hold time — is there room before the next one |

The coherence budget calculator is the flagship of the whole feature: it is the isolation stack's
planning tool, it makes an entire tier learnable at a desk, and it is the clearest possible
demonstration that the book computes with the game's own physics.

---

## 6. Rule-10 plan

| | |
|---|---|
| **Does what** | Embeds the mod's real physics models in the guide as interactive instruments, so a player can evaluate the function instead of reading a description of it |
| **Player does what** | Opens a codex page, drags an input (or prefills from the machine they are looking at), watches the outputs and their colours move, then goes and sets the machine |
| **Player sees what** | A small panel inside the page: labelled input rows with a visible handle, output rows whose colour carries the verdict, and a note line for `IMPOSSIBLE` |
| **Learns it how** | It is *in* the teaching layer. The page's prose says what the mechanism is; the calculator lets them push on it. JEI's machine note points at the page (the existing pointer guard covers this) |
| **Fails how** | An input combination that cannot work reports `IMPOSSIBLE` **and says which constraint bound it**, never a silent zero. A machine that publishes no reading refuses to prefill and says so |
| **Proven how** | `CalculatorTruthTest` — run the machine, compare (§2.3). `CalculatorCoverageTest` — every `Kind` has one, every calculator is embedded in a page that exists, every page's calculator id resolves. `CalculatorSourceTest` — the compute path reaches `sim/` and holds no physics literals. `GuiLayoutTest` — the calculator's boxes are reserved and do not overlap (rule 27), and every string is drawn through a width-taking helper (rule 31) |

---

## 7. Interaction and looks

The calculator is a **control**, and rule 23 applies in full: a control the player must operate has
to read as operable. The airlock terminals were a P&ID diagram that nobody could tell was a button,
and the whole commissioning loop sat behind that.

- **A raised input row with a visible handle**, a hover state, and a tooltip naming the unit and
  range. Drag, or click the ends to step, or type — three ways in, because a slider alone is
  imprecise and a text field alone is tedious.
- **One region drives everything**: draw, hover, tooltip and hit-test all read the same declared
  box (rule 20). A row cannot be made draggable without also being drawn and tooltipped.
- **Output colour is the verdict**, on the mod's existing band palette, with the number secondary.
- **A sparkline under the output** showing the curve across the input's range, with the current
  point marked. This is the part that teaches the *shape*, and it is free — the function is right
  there and can be sampled. It is also the thing no wiki can do.
- **The panel remembers its last inputs** per page, client-side, so returning to a page returns to
  the question you were asking.
- **Rule 32 applies to inputs**: an input whose value never changes the verdict is a control the
  player is right to ignore, and it comes out. Every input must matter somewhere in its range, and
  the review question for each one is *"show me two settings that give different advice."*

Sound: a soft detent tick on step, nothing on drag. A calculator that beeps is a calculator people
turn the volume down for.

---

## 8. Test plan (rule 12)

**Variants** — each input at min, max, preset, below min, above max, and non-finite. Every output
band including `IMPOSSIBLE`. A calculator with one input and one with five. Prefill from: a machine
that publishes, a machine that does not, no machine, a machine of the wrong kind. Page with zero,
one and several calculators. An unknown calculator id.

**Player behaviours** — drags past the end of the track. Types a value with a comma (Russian
locale) and with a minus sign. Prefills, then drags, then reopens the page. Uses the calculator to
plan, then builds it wrong anyway. Opens a magic calculator before owning any magic block.

**World events** — the machine being prefilled from is broken while the page is open. The player
walks out of range. Resource reload while a page with a calculator is open. Locale switch.

**Expected outcome** — per row, at each leaf's own plan. The headline claims: an out-of-range
input is clamped and *shown* clamped rather than silently accepted; an unknown id draws a loud
error; and every calculator's answer matches its machine's actual behaviour within the band it
declares.

**Deliberately uncovered** — the visual reading of the panel (rule 4, `runClient`, and PLAYTEST.md
gets a section). Everything numeric behind it — box positions, sparkline point placement, band
thresholds — is arithmetic held against the model (rules 25, 27, 38).

**Then prove each test can fail (rule 12's second half).** `CalculatorTruthTest` must be run once
with the machine's own model swapped for a wrong constant — if the scenario stays green, it is
comparing the calculator to itself rather than to the machine, which is rule 13's exact trap
(§26 in PLAN.md: a scenario that reads the server's own field rather than what shipped). The
mutation to run first, because it is the one this whole system exists to catch: change the
constant in `sim/ore/Comminution` and confirm `CalculatorTruthTest.comminution` goes red without
anyone touching the calculator. `CalculatorSourceTest` gets the inverse mutation — plant one
floating-point literal in a calculator's compute path and confirm the scan catches it; a source
scan that never fails against a planted literal is a scan satisfied by absence (rule 33).

---

## 9. What this is not

- **Not a crafting planner.** "How many plates for a habitat" is a different tool and JEI has it.
- **Not a replacement for the diagram.** The generated figure shows the shape of the physics in
  general; the calculator answers about your numbers. Both stay.
- **Not a solver.** It never tells the player what to set. It answers what happens if. The
  difference is the entire pedagogy of the mod.
