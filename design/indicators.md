# System Design — Field Indicators

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **reworked after play — see §6; the sync fault is §7.** Implements PLAN.md rules 9 and 26.

## 0. The problem

> *"ui interfaces for blocks that suppose to use it, and a possibility to see info in
> block that doesn't support ui — using Jade, or better, our own real time/world
> interface like a window on block that will tell info"*

Right now a gas tank knows its pressure, a pump knows whether it has stalled, and a
valve knows its setting — and none of them show it. `/astronima pipe` reads them out,
which is a developer tool. Jade would read them out too, which requires pointing at the
block, having Jade installed, and reading a tooltip that vanishes.

None of that is how you read a plant.

---

## 1. What real plant does

Process equipment carries **local indicators**: gauges mounted on the vessel itself. In
P&ID notation these are field-mounted instruments — a bare circle, as opposed to the
lined circle of a control-room reading. They exist because an operator walking a line
must be able to read it *without* going back to a panel, and because the reading has to
survive the panel being dead.

That is exactly the right model here, and it is better than a tooltip for the same
reason it is better in a real plant: **you can read the whole system by looking at it.**
Stand in a machine room and see six gauges at once. A tooltip shows you one thing, and
only while you point at it.

So: a gauge on the block, live, always on, readable at a glance and at a distance.

---

## 2. What an indicator shows

One primary value per block, chosen as the thing you would act on:

| Block | Indicator | Bands |
|---|---|---|
| Gas tank | Fill against **working** pressure | nominal / overpressure / burst |
| Gas pump | Running or stalled | running / stalled / no route |
| Gas valve | Setting, as a bore | shut / part / open |

**A number is a last resort.** A bar that is nearly full says "nearly full" faster than
"2740 kPa" does, and it says it from across the room. Numbers appear only when close
enough to read them, which is also when you are close enough to care about the exact
figure.

### 2.1 Distance is the level of detail

Three ranges, because an indicator that renders full detail at forty blocks is noise and
one that renders nothing at four is useless:

| Range | Shows |
|---|---|
| Far (> 16 m) | Nothing. A machine room should not glow from outside |
| Mid (4–16 m) | The bar and its colour — the state, not the value |
| Near (< 4 m) | Bar, colour, and the exact figure |

This is the same reason road signs get bigger as you approach the junction.

### 2.2 Colour carries the state, shape carries the value

Colour is read faster than length, so colour carries *is this a problem* and the bar
carries *how much*. That keeps a red indicator legible to someone who cannot easily
distinguish the bar's length — the two channels say different things rather than
duplicating each other.

---

## 3. Where a menu belongs instead

An indicator is **output**. A menu is for **input** — for a block with something to set
that cannot be expressed as clicking the block itself.

The valve is the test case: it has a setting, so it might seem to want a menu. It does
not, because stepping the setting by right-clicking is fewer actions than opening a
menu, and because the setting is then visible on the block to anyone walking past. A
menu would hide state that the world can show.

**Rule:** if the only thing a menu would do is display, it should be an indicator. If
the only thing it would set is one value with few positions, it should be a click.

---

## 4. Definition of done

1. A reusable indicator renderer, so a new stateful block gets one by describing its
   value rather than by writing rendering code.
2. Tank, pump and valve all carry one.
3. Three distance bands, with numbers only at close range.
4. Colour bands agree with the thresholds in the sim, and that agreement is unit-tested
   rather than eyeballed — a gauge that disagrees with the model is worse than none.
5. Indicators face the player, so a run of them is readable from wherever you stand.
6. Verified in `runClient`, because nothing else executes rendering code.

## 4.1 State of the work

Done: the reusable renderer, the reading model with its agreement tests, and indicators
on the **tank** (pressure against rating) and the **pump** (running / stalled / no
route).

Outstanding, and honestly so:

- **The valve has no indicator.** It is a plain block with no block entity, and a
  renderer needs one. Its reading is written and tested (`PlumbingReadings.valve`); what
  is missing is somewhere to hang it. Per-state block models would suit a valve better
  than a floating gauge anyway — a handwheel that visibly turns is the real-world
  instrument.
- **Not visually confirmed.** The renderer compiles, registers, and the client reaches
  the menu without error, but a block entity renderer only executes with the block in
  view in a loaded world. Nothing in the automated gate does that, so the geometry,
  billboarding and distance bands are unverified by eye.

## 5. Deliberate simplifications, named

- **One value per block.** Real equipment often carries several gauges. One keeps the
  world readable and forces the question "which number would you actually act on".
- **No history.** A real trend recorder shows the last hour; here a value is only ever
  now. Trends belong with the SCADA tier (v0.82) where logging is the point.
- **Indicators do not occlude.** They render through nothing and are not lit by the
  world, so a dark machine room is still readable — a compromise for legibility over
  strict realism, taken deliberately.

---

## 6. The rework, and why the first design failed

Reported from play, and unambiguously:

> *"шкалы стали очень маленькими вообще ничего не видно не заполняются… либо чтобы на
> самом блоке показывалось, либо как в креативе когда с очками ходишь — наводишь на блок,
> возле прицела пишет информацию"*

A floating world-space gauge was the wrong instrument, and §2.1 is where it went wrong.
"Distance is the level of detail" is a sound principle for a **road sign**, which is
metres across. Applied to a panel that has to sit above a one-metre block without
swallowing the machine, it produces something that is *never* comfortably readable: big
enough to read at four metres means it dwarfs the block, and small enough to sit on the
block means the text is sub-pixel at any useful distance. The two constraints have no
overlap, and no amount of tuning the scale finds one.

**Everything downstream of that was correct and still failed the player.** The readings
were right, unit-tested, agreement-tested against the sim, wired through a guard test that
proves each one is consumed — and none of that matters when the result is a smear of
pixels. This is rule 13's corollary again from a new direction: a value's consumer has to
be one a person can actually use.

### The instrument that fits

**Two channels, split by what each is good at.**

| Channel | Carries | Why |
|---|---|---|
| **Look-at readout**, by the crosshair | Everything: name, value, units, the bar, the fault | Screen-space, so it is the same size at any distance. Only one appears at a time — the one you are pointing at — so there is no clutter budget to spend |
| **In-world lamp** on the block | The band colour only, large and flat | Answers "is anything wrong in this room" from the doorway, which is the one question worth answering without aiming |

The lamp stops trying to carry a number, which is what it was bad at, and keeps carrying
colour, which it was always fine at. The readout carries everything else and can afford
to, because there is exactly one of it.

**One source of truth.** Both channels ask the same `PlumbingReadings` factories, so the
lamp and the readout cannot disagree — the failure the original design named in §0 and
which still applies.

### What this deliberately drops

- **§2.1's three distance bands.** The readout does not need them; the lamp has no detail
  to shed. Level-of-detail was solving a problem created by putting text in the world.
- **Reading a specific machine without aiming at it.** Accepted: you get "something in
  this room is amber" for free, and the machine's identity costs one look.

---

## 7. Every instrument was reading a field that never left the server

**Reported as** *"the solar panel does not work at all, it just says no sun"*. It worked. It had
always worked, and it made power the whole time. **Its gauge was reading a field that never left the
server.**

§0 of this document says an indicator that disagrees with the model is worse than no indicator,
because it is trusted. That was written about two copies of a *decision*. This failure is one step
earlier and much wider: the decision was made correctly, in one place — and **the number it was made
from was never sent to the machine drawing it.**

A `BlockEntity` field is server state. `setChanged()` marks it for the save file. The client holds a
*different object* at the same coordinates and is told nothing about it: vanilla's default
`getUpdatePacket()` is `null` and its default `getUpdateTag()` is empty. So `BlockReadings.of()`,
running on the client, was computing a perfectly honest reading from **zero**.

**Every machine had it.** Nine block entities behind an indicator, and the only one that synced was
the airlock controller, which did it by hand. The solar array was merely the one whose default has a
name a player reads as a fault: a panel with `lastSunlight = 0` says `no sun`, and it says it in
full daylight.

That also explains why the fault looked selective. A crusher has a **screen**, and a screen's numbers
travel by `ContainerData` — so the crusher looked fine and only its block-face lamp was dead. The
solar array has no screen at all, so the lamp was the only instrument it had, and a machine whose
only instrument reads zero is a machine that does not work.

**Correction, found later (PLAN.md rule 135/136):** "which syncs itself" was wrong. A `ContainerData`
only reaches the client if something calls `AbstractContainerMenu#addDataSlots` on it, and nothing
in this project did — the crusher's screen was reading a permanently-frozen zero on any real client
too, the identical class of bug this section is about, just on a different channel. The screen
"looked fine" only because every gametest that exercises one builds the menu server-side, the same
blind spot this document's own §7 names for the block-face lamp. Fixed for every machine screen in
`menu/ProcessingUiHolder.java` and three sibling holders; see design/data-cells.md §19-§20.

### One mechanism, not nine

`ReadableBlockEntity`:

- **publishes** the reading whenever `setChanged()` says something moved, and only when the reading
  a player would see actually differs — the `WireTrace` discipline, so a machine whose bar is moving
  sends a small packet per tick and a machine sitting idle sends nothing;
- **carries** it in `getUpdateTag`, so a chunk arriving at a player brings its gauges with it;
- and **is the only thing the drawing code reads.** `BlockReadings.shown()` returns the published
  reading and nothing else. No fallback to a local computation, deliberately: a fallback is exactly
  how a client-side guess gets drawn as a measurement, and it would make every guard below pass for
  ever.

**The reading rather than the fields**, and that is the design decision. Syncing the fields would
mean auditing what each machine saves — three of them saved nothing at all — and would leave the
client recomputing, which is a second place to disagree. Publishing the answer means the server
decides once and the client draws what it was handed, which is what §0 was trying to say.

### What the tests could not see, and now can

**Rule 9's guard passed the whole time.** It asks whether a block entity appears in
`BlockReadings` — a source-level question with a source-level answer. It cannot see whether the
number arrives. That is now rule 26: *a readout is only real at the end of a wire, and every link in
that wire needs a gate on it.*

**Two scenarios were asserting through the wrong door.** They read a lamp by calling
`BlockReadings.of(theServerObject)` — not what a player looks at, and a test that reads the server's
own field passes for ever while the client is shown nothing. They now rebuild the block entity
**from the bytes the server actually sends**: `getUpdateTag` into a detached block entity of the same
type, which is precisely what `ClientboundBlockEntityDataPacket` does on arrival.

**Mutations:** the update tag going back to empty → red; the publish check comparing the reading
against itself so nothing is ever sent → red; `shown()` falling back to a local computation → red,
and that last one matters most, because a fallback would hide the whole class of fault again.

## 8. The world-space gauge, retired

`FieldIndicator` (§6's "the instrument that fits") is deleted, along with the six block-entity
renderers (tank, pump, airlock, condenser, scrubber, and the retort's old gauge call) that
existed only to draw it. Not a regression of §6's own reasoning — the crosshair readout it
introduced (`LookAtReadout`, §6's "one mechanism") turned out to fully cover what the billboard
was for, and a second panel repeating the same reading was reported back as clutter, not
redundancy-as-safety-net. `BlockReadings.of`/`shown` and every `PlumbingReadings.*` builder are
unchanged — the sync half of this design was correct and stays; only the second, world-space
*rendering* of an already-solved reading is gone.

What remains in world space is real geometry a flat panel cannot be: the valve's handwheel
(has to be seen turning) and the solar retort's own light (design/vfx-craft.md) — both drawn now
in `PlumbingIndicatorRenderers` directly, with no shared "gauge" concept left to abstract over.
