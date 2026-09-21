# System Design — Machines

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **design, written after a justified rejection of the first attempt.**

## 0. What was wrong with the first version

The crusher shipped as: hold ore, right-click, get crushed ore. One click, one item.
The jaw setting was changed by right-clicking with an empty hand and reported **in
chat**. There was no inventory, no processing time, no screen, and no JEI entry.

That is not a machine. It is a crafting recipe with a physics model behind it that the
player can neither see nor operate. It violated four standing rules at once — visual UI
over text, JEI as the wiki, design before code, and no lazy code — and the comparison
to a 2014 mod was fair. GregTech and IC2 were doing better than this fifteen years ago,
and the thing they were doing better is not graphics. It is that **their machines are
objects with state you can inspect and inputs you can control**, rather than verbs you
perform on a block.

This document defines what a machine in Astronima actually is.

---

## 1. What makes something a machine rather than a recipe

| Property | Recipe | Machine |
|---|---|---|
| Holds items | no | **input, output, and reject buffers** |
| Takes time | instant | **runs over ticks, visibly** |
| Has settings | none | **operating parameters that change the result** |
| Reports itself | nothing | **live readouts of what it is doing and how well** |
| Can be automated | no | **hoppers in, hoppers out** |
| Is documented | in the recipe list | **its own JEI category, showing the trade** |

Astronima's machines must satisfy every row. The last one is not decoration: the whole
processing chain is a set of trade-offs, and a trade-off nobody can read about is a
trap rather than a decision.

---

## 2. The two tier-1 machines

### 2.1 Jaw crusher

**Job:** reduce ore to a chosen particle size, freeing mineral grains.

| | |
|---|---|
| Slots | 1 input (ore), 1 output (crushed) |
| Control | **jaw gap**, continuous, 2000 µm → 20 µm |
| Time | scales with fineness, per Bond's law — the finest grind takes ~2× the coarsest |
| Readouts | particle size, liberation %, work remaining, jaw-gap dial |
| Automation | hopper in the top, hopper out the bottom; the gap persists |

The gap is the entire tier. It must be a **dragged control with live consequence
displayed next to it**, not a number in chat: the player has to see liberation rise as
they close the jaws, and see the work-per-batch rise with it, and make the call.

### 2.2 Magnetic separator

**Job:** split crushed ore into concentrate and tailings.

| | |
|---|---|
| Slots | 1 input (crushed), 1 output (grains), 1 reject (tailings) |
| Control | **field strength**, which trades throughput against selectivity |
| Time | fixed per batch; a stronger field runs slower |
| Readouts | recovery %, grade %, and a live split bar showing where the mass went |
| Automation | in the top, concentrate out the bottom, tailings out the side |

Two output streams is the point. A machine with one output is a furnace; a machine that
divides a stream into a good half and a bad half is beneficiation, and seeing the split
is what teaches the recovery-versus-grade curve.

---

## 3. The screen

One shared layout, because both machines are doing the same kind of work and a player
should not have to relearn the panel:

```
┌────────────────────────────────────┐
│  JAW CRUSHER                       │
│  ┌────┐                            │
│  │ IN │   ══════▓▓▓▓░░░░  62%      │   process bar
│  └────┘                            │
│  ┌──────────────────────────────┐  │
│  │ JAW GAP    ●──────────────   │  │   the control
│  │ 200 µm · liberation 37%      │  │   live consequence
│  │ 10 turns per batch           │  │
│  └──────────────────────────────┘  │
│  ┌────┐                            │
│  │OUT │   [player inventory]       │
│  └────┘                            │
└────────────────────────────────────┘
```

**No machine ever reports through chat.**

### 3.1 Two interfaces, not one

An early version drew this with the suit-HUD kit — dark navy body, cyan accent,
gradients — on the reasoning that one visual language across the mod would feel
coherent. That was wrong, and an outside reader called the result generated-looking,
which was fair.

The two surfaces are not the same kind of thing:

| | Suit HUD | Container screen |
|---|---|---|
| Whose interface is it | the **suit's** — diegetic | **the game's** — non-diegetic |
| Sits beside | nothing; it floats over the world | the player's own inventory |
| Should look like | an instrument in the fiction | Minecraft |

A dark dashboard next to vanilla's beige inventory reads as though it came from another
program. Worse, vanilla draws container titles in a fixed dark grey (`0xFF404040`), so
the panel was actively fighting the game: the title and "Inventory" label were nearly
invisible on it.

Machine screens therefore use `MachineFrame`: vanilla's **construction** — flat body,
two-pixel bevel light on the top-left and dark on the bottom-right, slots as inset
wells with that bevel reversed, flat fills rather than gradients — in the mod's own
steel palette. Borrow the grammar, keep your own materials, which is what the
established tech mods do. The HUD keeps its instrument look, because there it is
correct.

---

## 4. JEI is the wiki

Both machines get a **custom recipe category**, not a bare item entry:

- **Crushing** — ore in, crushed ore out, annotated with the range of the jaw gap and
  what it costs. The category page states the trade in one line.
- **Magnetic separation** — crushed ore in, grains *and* tailings out, with the
  recovery and grade at three settings shown as a small table. This is the only place
  the curve is written down, and it is where a player will go to understand why their
  concentrate is dirty.

The existing `CraftingTree` already feeds JEI item descriptions. Machine processing is
not a crafting recipe, so it needs categories of its own — that is the gap that made
the first version invisible to the wiki.

---

## 5. Power, deliberately absent

No energy system in tier 1. Both machines are hand-cranked, and "work" is player time
rather than a resource. This is not a simplification to be removed later — a castaway
in the first hour has no power source, and a machine that needed one would be
unreachable. The chemical and electrolytic tiers introduce heat and power respectively,
and they are the reason those tiers are *later*.

Automation via hoppers still works: the crank advances on a tick when a hopper feeds it,
at a lower rate than a player cranking. Idle machines cost nothing.

---

## 6. Definition of done

1. Both machines have inventories, run over time, and can be automated with hoppers.
2. Both have a screen built from `Instruments`; neither ever writes to chat.
3. The crusher's jaw gap is a dragged control with live liberation and cost shown.
4. The separator shows recovery, grade, and the mass split, per batch.
5. Both have a JEI category that states their trade-off explicitly.
6. `/astronima ore` still inspects and sweeps the model (debug-command rule).
7. Menu state syncs correctly — settings survive closing the screen and reloading.

## 7. Known shortcuts to remove later

- No upgrade or module system. Deliberate for now: the tier has one meaningful
  parameter and adding sockets before there is anything to socket is cargo cult.
- Hopper automation runs the same model as hand-cranking, just slower. When power
  exists, powered crushers should be *faster*, not *better* — the physics must not
  change with the energy source.


---

## Every machine draws itself

**Reported as** *"the processing machines are literally all the same"*, and they were. One panel —
slot, bar, dial, rows — worn by seven machines. It read as one machine with seven skins, and worse,
it hid what each one *is*.

**The decision: a bespoke picture per machine**, inside the shared frame. Not a different frame —
the frame is what makes them recognisably one mod's equipment — but the middle of the panel becomes
a drawing of the process rather than a table about it.

### The retort, first, as the pattern

A mirror, a beam, a vessel and a thermometer. Four rows of text became one picture, and the picture
carries something the rows could not:

**The beam's brightness is the sun and its width is the focus.** Those are two different inputs with
two completely different fixes, and a single combined number merged them. A dark beam at full focus
is *night*. A wide pale beam at noon is *a dish pointing nowhere*. You can now tell those apart
without reading anything.

The vessel glows with what is actually in it. The thermometer is marked with the two lines that
matter — onset and spoil — and reads against that window rather than against a maximum, because
past the window hotter is actively worse and a scale that kept filling would be praising the
mistake.

### What this costs, and the guard that pays for it

A picture is more pixels in more places, which is exactly the class rule 27 exists for. So each
machine's picture declares its boxes (`RetortView`), a guard proves they do not overlap, and the
panel's height comes from a table the guard holds the screen to — because the last time a panel was
sized by assumption, the retort's bottom two gauges were drawn through the inventory label for
months.

### Still to draw

The separator's drum with its two streams, the winnower's column with particles in flight, the
crusher's jaws at their gap, the forge's press, the refiner's column, the fluidized bed. Each is an
evening; the pattern and the guard are now in place for all of them.

---

## Update — the room-reagent machines had nothing at all, not even a picture in progress

**Reported again**, 2026-09-10, screenshots of `water_electrolyzer`, `sabatier_reactor` and
`polymerizer` side by side: bar, "Cranking", nothing else, indistinguishable from each other. This
is a different gap than the one above — those seven machines were *named* and simply hadn't been
drawn yet; five others were never named at all, because their own state genuinely has nothing more
to show than "fed, working" — **except one thing every one of them hides**: the room gas they
depend on to actually finish a batch.

`SabatierReactorBlockEntity`/`BoschReactorBlockEntity` (CO2 + H2), `TroiliteRoasterBlockEntity`
(O2, dynamic per the ore's own sulfide content), `SulfuricAcidPlantBlockEntity` (SO2, O2, water
vapor — three at once), `PolymerizerBlockEntity` (ethylene) all read a `RoomState`'s own gas levels
every batch and silently hold if the room is short. A player staring at "Cranking" that never
finishes has no way to tell "the room ran out of CO2" from "no power" from "output slot full" —
the exact machine-io.md class of failure `SulfuricAcidPlantBlockEntity` already names its own
`WorkState.NO_ACID_FEEDSTOCK` for internally, without ever surfacing the number that explains it.

**Water electrolyzer and the cracking tower are correctly excluded.** Both machines' entire real
state is already visible: a water bottle (or tholin/sludge) sitting in the feed slot, which the
slot itself already shows. Inventing a gauge for a machine with nothing further to report would be
exactly the decorative dial rule 8/the decorative-controls discipline already refuses — the point
is never "every machine gets a gauge," it is "every machine's *real, invisible* state gets one."

**The fix: one shared mechanism, not five bespoke ones.** A "reagent stock" bar — label, a
`MachineFrame.bar`, and a percentage, the exact shape `drawIronSmelterReadouts`'s own flux-ratio
row already uses — reused across all five kinds via three generic synced channels
(`DATA_REAGENT_A/B/C`, the same "one channel, several machines" reuse `DATA_RECOVERY`/`DATA_GRADE`
already establish) rather than growing `ProcessingMenu`'s synced-data array once per machine.
Each block entity exposes its own `xFraction()` reads (current room mol ÷ what one batch actually
needs, clamped to 1.0) — for the roaster this is genuinely dynamic (the currently-loaded ore's own
grade decides how much O2 one batch needs), for the rest a fixed per-batch constant already named
on the class.

**Guard:** the existing player-scenario gametest for each of the five machines
(`sabatierReactorClosesTheLoop`, `boschReactorKeepsTheCarbonSolid`,
`troiliteRoasterSpendsRealOxygen`, `acidPlantNeedsAllThreeReagents`,
`polymerizerStringsEthyleneIntoPolyethylene`) gained an assertion that the new fraction reading
matches a hand-computed value at a known room gas level, rather than a new scenario file per
machine — the scenario already stages the exact room state the reading needs to be checked
against.

**Mutation proven:** swapped `SabatierReactorBlockEntity.co2Fraction()`'s divisor from
`CO2_PER_BATCH_MOL` to `H2_PER_BATCH_MOL`. Confirmed against the real registry via
`runGameTestServer`: `scenario_sabatier_reactor_closes_the_loop` failed with exactly
`co2Fraction=0.75 (expected ~1.0)` — the real 6 mol CO2 staged over the wrong 8 mol divisor.
Reverted.

**Also fixed while wiring this:** `ArchitectureRulesTest.rule27_everyMachinePanelIsTallEnoughForItsOwnReadout`
and `ReadoutWiringTest` both scrape *source text* rather than running the drawing code, so a single
shared method drawing a variable number of rows across five kinds (the first draft of this change)
is invisible to both — the row count they scrape is always the one literal `layout.row()` call in
the method body, never the real per-kind count a loop would produce at runtime. Five separately
named methods (`drawSabatierReadouts`, `drawBoschReadouts`, `drawTroiliteRoasterReadouts`,
`drawSulfuricAcidReadouts`, `drawPolymerizerReadouts`), each with its own real fixed row count and
its own `ReadoutWiringTest` entry, calling one shared private `drawReagentBar` helper for the
actual drawing — satisfies both guards while still keeping the drawing logic itself in one place
(rule 20).

## The centrifugal bed: a window that moves

The last of the seven to lose its shared rows, and the one that most needed to. Its panel used to
end with the sentence "match the spin to the grind", which is the weakest possible way to teach a
mechanic: it tells the player a relationship exists without showing them either end of it.

The bed is now drawn as what it is — a drum seen down its axis with the solids somewhere inside
it — beside a spin bar with the good band painted **on** it. Two failures bracket that band: spun
too slow, the fixed hydrogen flow carries the charge out of the exhaust; spun too fast, the
artificial gravity pins it to the wall and the gas channels past a dead bed. Both threshold
velocities scale with grain size, so the band's *position* depends on the feed. Swap a coarse feed
for a fine one and the target visibly slides out from under the dial. That is the whole lesson of
the machine — there is no better grind here, only a match — and it is shown rather than asserted.

The window edges are found by bisecting the model itself rather than by inverting Wen & Yu and
Haider & Levenspiel, which do not invert in closed form. A picture that asks the model cannot
drift away from it; a hand-derived inverse eventually would. A grind too coarse to fluidize at any
reachable speed returns an empty window rather than a default band, because the honest instruction
there is "regrind", not "keep turning the knob".

The drum says which side of the band you are on without reading a word: a packed bed is a still
thin ring against the wall, a boiling one stands off it and churns, an entrained one streams up
the middle with a plume out of the axis taken straight from the machine's own entrainment term, so
the picture cannot disagree with the losses actually being taken. **A packed bed is drawn dead
still on purpose** — every other state moves, and animating the one failure that stops the machine
would hide it behind a lively picture.

All seven machines now draw themselves.
