# Plan — Logic in the wire layer: parts the size of the wire, not blocks

> Re-read [PLAN.md](../PLAN.md) rules 1–25 before working from this, and
> [electrical.md](electrical.md) §4 (the wire layer) and §E11–E12 (what the gates do today).
> This document pays off a debt that document names in its own words.

Status: **specified here, built in this pass.**

---

## 1. The debt, stated by the code that owes it

[electrical.md](electrical.md), §"The usability pass", closes with:

> *"**Still owed, and named:** the user asked for logic as small boards mounted in the wire layer
> rather than full blocks, sized like the wire. That was the agreed answer in §11 ("component
> form: face-mounted") and I built blocks instead because the registration cost was lower. It is
> the right shape and it is not done."*

§11 of that document had already **decided** it:

> *"Component form — **face-mounted parts**, in the same layer as the wire. One storage, one
> renderer, and the whole circuit can be buried in a wall."*

So this is not a new idea being evaluated. It is a decision that was taken, recorded, and then not
implemented because six blocks were cheaper to register than one new storage kind. This pass
implements the decision.

### 1.1 Why the block version is actually wrong, not merely inelegant

Three concrete costs, all of them things a player meets:

| Symptom | Cause |
|---|---|
| **Two gates side by side cannot be wired to each other** | their facing terminals want wire in cells that are solid — the other gate. electrical.md records this as the first failure of the very first wiring scenario: *"Two blocks flush together leave nowhere for wire"*, and calls it "the likeliest explanation of the original report". A cubic-metre component in a system whose conductor is one pixel across is a scale error |
| **A circuit cannot be buried** | the flagship promise of the whole tier is *lay wire, then build a wall through it*. A wall built through a gate breaks the gate. So any interesting logic forces a cabinet, and the wall the wire disappears into stops at the first component |
| **A gate is a metre of habitat volume** | in a mod where sealed volume is the resource being fought over, a NOT gate should not cost the same floor area as a scrubber |

**And it inverts the mod's own physics.** Wire is a pixel because the design took its own scale
seriously (electrical.md §3.2). Logic at 16× that scale says the scale was decoration.

## 2. The mechanism, and the real thing it is

**A part is a surface-mount component.** It lies on a block face, in the same plane as the traces,
and its pads are pixels *on that same face*. A trace reaches a pad by ordinary pixel adjacency —
**there is no new connection rule at all**, which is the single strongest argument for this shape:
the geometry of `sim/wire` already answers every question about how a wire meets a part.

That is exactly what a real board is. A 74-series gate is a few millimetres of package sitting on
the copper, with its pins in the plane of the traces. Nothing about it is a room.

```
        ┌───────────┐
   A ●──┤           │
        │    AND    ├──● OUT          five pixels by five, lying flat on the wall
   B ●──┤           │
        └───────────┘
```

### 2.1 What stays a block, and why that is not a compromise

**The environment sensors (vacuum, oxygen, frost) and the presence mat stay blocks**, and the
reason is rule 8: they do a different kind of work. A gate reads *wires*; a sensor reads *a room*.
A room is a block-scale thing — it is bounded by blocks, its pressure is per block, and a sensor
that occupied a pixel would still be answering about the whole cell it sits in. Making it a pixel
would shrink the object without shrinking what it measures, which is a lie about its footprint,
and rule 9 exists to refuse exactly that (*"a cube with an invisible facing… the player could only
learn its behaviour by experiment"*).

The mat is the same argument with a floor: its whole design point is that it watches **one cell**,
visibly.

### 2.2 What each part is

| Part | Footprint | Pads | State |
|---|---|---|---|
| **Gate** ×6 (AND, OR, XOR, NAND, NOR, NOT) | 5×5 | two inputs on the left edge, one output on the right — NOT has one input, on the middle of the left edge | its output |
| **Control switch** | 3×3 | one output | open or closed |
| **Control button** | 3×3 | one output | pressed, releasing itself after ¾ s |
| **Circuit plate** | 8×8 | four inputs on the left edge, four outputs on the right | the four outputs, plus the circuit authored into it |

The pad layout is the schematic convention and it is the same one the gate *blocks* used — inputs
one side, output the other — so a player who learned the blocks has learned the parts. **NAND, NOR
and NOT carry an inversion bubble at the output pad**, which is the real symbol, so the six gates
are told apart by the thing that actually distinguishes them rather than by six textures.

### 2.3 Rotation, and why the wrench

A part is placed with its output pointing the way the player is looking, projected into the face's
own plane — the rule the gate block already used, and for the same reason: *the output points
where they were looking, which is the direction they are about to run the wire.*

**The wrench turns it afterwards.** Rule 22 made the wrench the mod's one "turn this" verb and gave
it a named predicate for what it refuses; a wire part is a single thing whose orientation is
nobody else's business, so it is exactly what that verb is for. Nothing new to learn.

## 3. The architecture, and the traps already paid for

Each of these is a mistake this project has already made once. They are listed here because the
first draft of this feature would have made every one of them again.

| Trap | What it looks like | What this design does |
|---|---|---|
| **`SignalSource` / `Terminated` are implemented by *blocks*** | electrical.md: *"the first draft asked the block entity, found zero terminals, and did nothing at all with no error anywhere"* | a part is not a block **and not a block entity**. Signals resolve through a second, explicit path — `WireSignal` asks blocks *and* parts about every pixel of a run |
| **The client cannot call `SignalSource`** — no `ServerLevel` | electrical.md: *"every output must also answer `SignalView` from its own synced blockstate… a source whose output cannot be read off its own block cannot be drawn"* | a part carries its outputs as a **field in the synced chunk data**. That is the parts' `SignalView`: the renderer reads the same record the server wrote, and nothing is computed client-side |
| **Gates read gates** | a ring of them is mutual recursion | the existing `WireSignal.MAX_DEPTH` cap covers parts too, because parts go through the same walk |
| **Rewiring a trace notifies nothing** | a gate that only woke on a neighbour change shows a stale answer forever | parts are re-evaluated on a **timer**, like the gate blocks were (5 ticks), driven by an index of loaded chunks that hold parts |
| **Two blocks flush together leave nowhere for wire** | the first wiring scenario failed on it | parts are pixels, so this cannot arise — but their **pads must not be adjacent to each other**, or two runs landing on neighbouring pads would short. Pads are two pixels apart everywhere |
| **A gametest needs a hand-authored `test_instance` with `"padding": 8`** | the function registers and never runs, every gate green | written by hand for each new scenario, and `ArchitectureRulesTest` rule 21 checks the padding |
| **~17 registration sites per new thing** | the one nobody looked at is the one that breaks | the eight parts are published **once** as a set (`PartType.values()`), and registration, the creative tab, datagen, JEI and the language file all iterate it (rule 20) |

### 3.1 Storage

Parts live beside traces in the same `WireChunk` attachment. One storage, one save, one sync, one
unload — which is the reason §11 chose this form in the first place.

```
WirePart(BlockPos cell, Direction face, int u, int v, int rotation,
         PartType type, int outputs, long releaseAt, Circuit circuit)
```

- `u, v` is the **origin** corner of the footprint on that face; `rotation` is quarter-turns.
- `outputs` is a bitfield — one bit per output pad. **This is the whole client-visible state**, and
  it is why the renderer can draw a lit gate without a server.
- `releaseAt` is the game time a button springs back at. Zero for everything else.
- `circuit` is the plate's contents; empty for everything else.

**Replaced on write, never mutated**, for the reason `WireChunk` already gives: the renderer reads
on the client thread and must never see half an edit.

### 3.2 A part occupies its pixels

Wire may not be laid through a part's body, and two parts may not overlap. A **pad**, by contrast,
is exactly where wire is supposed to go.

That is one predicate — `Wires.blockedForWire(cell, face, u, v)` — consulted by the router, by the
coil and by placement, so the ghost preview, the click and the refusal cannot disagree (rule 20).

### 3.3 Breaking, cutting and dropping

- **Break the supporting block** → the part comes off with the traces, and drops as its item.
- **Cutters** → aimed at a part, take the part; aimed at wire, cut wire as before. The aim prefers
  whichever is nearer, which is what `WireAim` already exists to decide.
- A part **buried** by a wall is untouched, exactly like a trace. That is the promise.

## 4. What the player sees (rule 9, rule 23, §0.5.0)

- **The part itself.** A 5×5 housing on the wall, its pads blue and amber like every other terminal
  in the game, the inversion bubble where the symbol has one, and **the output pad lit while it is
  driving** — so a chain of logic can be read by walking along it.
- **The goggles** name it: *"AND gate — A live, B dead, out dead"*. That is the instrument, and it
  is the one an engineer already carries in this mod.
- **The charge animation** already marches along live circuits; it now arrives at a pad and leaves
  the other side of a part, which is what makes a wrong gate visible rather than deduced.
- **A part is a control that reads as operable** (rule 23): the switch and the button carry a
  raised centre pixel — a plunger — and the plate carries a pale window. Pointing at one with an
  empty hand shows its name on the action bar before you click it.

## 5. Decomposition

```
P1  Footprint geometry     sim/wire: origin + rotation → occupied pixels and pad pixels. MC-free
P2  Part types             sim/logic: the eight kinds, their pads, their evaluation
P3  Storage                WirePart in WireChunk: codec, stream codec, place/remove/query
P4  Signals                WireSignal asks parts as well as blocks; parts read their own pads
P5  The ticker             loaded-chunk index, 5-tick refresh, sync only on change
P6  Placement & interaction the item, the wrench turn, the empty-hand use, the cutters
P7  Rendering              housings, pads, bubbles, lit state
P8  Registration           items, textures, models, recipes, JEI, tab, lang — from one set
P9  Retirement             the eight blocks go; existing worlds keep working
```

## 6. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | a part alone; a part with nothing on its pads; one pad wired, the other bare; both wired; a part whose output pad has two traces of different colours on it; two parts on one face; two parts on adjoining faces; a part at the edge of a face; a part at a chunk boundary; a NOT (one input); a plate (four in, four out); a switch; a button mid-press |
| **Player behaviours** | places a gate and wires a switch to it; wires the **wrong** pad and looks at why; wires a gate's output to another gate's input; builds a wall over the lot; breaks the wall; breaks the supporting block; cuts the wire; cuts the part; turns a part with the wrench; tries to lay wire through a part's body; tries to place a part on top of another; presses a button and watches the pip |
| **World events** | save and reload with a live part; chunk unload and reload; the button's release deadline crossing a save; a gate ring (mutual recursion); the supporting block broken while the part is driving |
| **Expected** | a gate's output pad drives exactly when its truth table says so, read through **real wire on real pads**; a part survives a relog with its state; a buried part still works; a broken support drops the part as an item; wire cannot occupy a body pixel; a ring of gates answers *not driven* rather than hanging; the switch and the plate persist their state across a save |

**The row that matters most:** *a gate reads its inputs through wire the player routed, and its
output is read the same way.* Rule 13 in one sentence — the truth tables in `Gate` are already
exhaustively unit-tested, and none of that says anything about whether a signal ever crosses a pad.
This is the exact failure electrical.md records for the tier's first pass: *"the control tier
shipped with unit tests on its geometry and its truth tables and not one assertion that a signal
ever crossed a wire."*

**The second:** *the client can draw a driving part without asking the server.* The synced-output
field is the whole reason a part can exist, and if it is wrong the part is invisible when it works
— which is the `SignalView` lesson, unlearned.

**The third:** *a part buried in a wall still works, and comes down with its support.* That is the
tier's flagship promise, and a part is the first thing in the wire layer that is not a trace.

**Deliberately not covered, and where the assertion goes instead (rule 14):**

- **The drawing** — no gate renders a frame (rule 4). The housings, the bubble, the lit pad and the
  plunger are owed to `runClient` and listed in PLAYTEST. What is mechanised is that the state the
  renderer reads is written by the server and changes: `outputs` is asserted in a gametest.
- **A harness player cannot wear or hold equipment reliably** (rule 14's table) — so *"the goggles
  name the part"* is asserted as the readout's own value, not through a worn item.

### Mutations planned (rule 12 — a test never seen failing is unverified)

| Mutation | Must go red |
|---|---|
| `WireSignal` stops asking parts about a run's pixels | the switch→gate scenario |
| A part's `outputs` is computed but never written back to the chunk | the *client can draw it* assertion |
| Rotation is ignored when placing pads | the rotated-gate scenario |
| A part's body pixels are not blocked for wire | the *cannot route through a part* test |
| `removeSupportedBy` ignores parts | the broken-support scenario |
| The depth cap is removed | the gate-ring scenario (it hangs instead of answering) |
| Pads are placed one pixel apart instead of two | the *two runs on adjacent pads do not short* test |

## 7. Mutations run

| Mutation | Went red |
|---|---|
| `WireSignal` stops asking parts about a run's pixels | five scenarios, headed by `scenario_wire_carries_a_signal` |
| A part's housing no longer blocks wire (`WirePart.blocks` → false) | `scenario_two_parts_share_one_face` |
| A part whose support is gone stays hanging (`PartTicker.fell` → false) | `scenario_breaking_the_support_drops_the_part` |
| Outputs are computed and never written back (`Wires.update` → no-op) | `scenario_a_plate_computes_what_it_was_given` |
| Pads placed one pixel apart | `PartTypeTest.noTwoPadsAreAdjacent` |
| `WireAim` no longer looks for pads (the reported snap fault) | `scenario_aiming_at_a_part_snaps_to_its_pad` |
| The charge animation stops asking parts (the reported "nothing flows") | `SignalSourceCoverageTest.bothWalksConsultEveryKindOfSource` |
| The router ignores what a pixel costs (the reported accidental merge) | `RoutePenaltyTest.aRouteKeepsItsDistanceFromAnExistingRunWhenItCan` |
| The pip is chosen by "add 110 to every channel" (the shipped white-wire fault) | three of `ContrastTest`, headed by `aPipIsVisibleOnEveryWireColour` |
| Interaction demands the exact pixel again (the shipped switch fault) | `scenario_a_switch_is_operated_by_clicking_it` |
| The charge's wake trails ahead of its crest (the current flows the wrong way) | `ChargePulseTest.theGlowFadesBehindTheCrestAndNotInFrontOfIt` |
| The charge stops moving and shimmers in place | `ChargePulseTest.theCrestTravelsAtTheStatedSpeed` |
| The colour blend ignores how far along it is | two of `ContrastTest` |
| A part's travel is linear instead of eased | `PartMotionTest.itEasesRatherThanRunningAtOneSpeed` |
| A button springs back as fast as it presses | `PartMotionTest.aButtonSnapsDownAndSpringsBackMoreSlowly` |
| One press is allowed to act twice (the shipped "always says open") | `scenario_a_switch_is_operated_by_clicking_it` |
| Traces stop checking their own support (rule 24's unpaid half) | `scenario_a_wall_removed_any_way_drops_its_wiring` |
| Placing a part costs no item | `scenario_a_part_is_placed_by_using_the_item` |
| A button never springs back | `scenario_a_button_drives_and_springs_back` |
| `WirePart.turned` returns the part unchanged | `scenario_the_wrench_turns_a_part` |
| Cutters keep what they take off the wall | `scenario_cutters_take_a_part_off_the_wall` |
| Rotation ignored when placing pads (`offsetV` → `localV`) | `PartFootprintTest.everyTurnIsAnExactRearrangement`, `theChosenTurnActuallyPutsTheOutputThatWay` |

**Not run, and named rather than skipped:** *"the depth cap is removed"*. The cap is
`WireSignal.MAX_DEPTH`, unchanged from the block version, and the mutation's symptom is a **hang**
rather than a failure — a gametest that hangs takes the whole harness with it and reports nothing
useful. Its guard stays what it was: the cap is applied in exactly one place
(`WireSignal.guarded`), which every question about a line now goes through.

## 8. What building it changed

### The break event was the wrong hook, and a scenario found it on its first run

The first version dropped a part from `BreakBlockEvent`, next to the line that already drops wire.
`scenario_breaking_the_support_drops_the_part` failed immediately — and the reason was better than
a bug. **That event is raised by a player's pickaxe and by nothing else.** An explosion, a piston, a
`/setblock`, another mod's machine: every one of them removes a block silently, and every one would
have left a gate hanging in mid-air, still working, still drawn, and impossible to take down.

The support check moved into `PartTicker`, which already walks every chunk that holds a part five
times a second. One blockstate lookup per part catches every way a block can stop existing, and the
item now drops **where the part was** rather than where the block was — which matters for a gate on
a ceiling.

**Cost, stated:** a part may hang for up to a quarter of a second before it falls. That is less than
the block's own break particles take to clear.

**And the debt this created is now paid.** *Traces* were left on `BreakBlockEvent`, so a run under
an exploded wall was orphaned — hanging in mid-air, still conducting, with nothing left to break to
get rid of it. `PartTicker` became `WireTicker` and checks both: one support lookup per part and
one per trace, every five ticks, over an index of chunks that hold wire of any kind. The
player-break path is gone entirely, so there is one mechanism rather than two (rule 20).
`scenario_a_wall_removed_any_way_drops_its_wiring` guards it, mutation-verified.

### `CreativeTabCoverageTest` fired, exactly as designed

Registering the parts as a set left one hand-written alias — `ModItems.CIRCUIT_PLATE`, kept out of
habit — and the tab no longer named it, because the tab iterates. The guard caught it in the first
run after the change. The alias had no callers at all and was deleted, which is the outcome rule 20
wants: the set is the only way in.

### The parts kept the blocks' ids, and that was not free

`PartType.id()` is a stated string, not `name().toLowerCase()`. The enum wants to be called
`SWITCH`, `BUTTON`, `PLATE`; the world already had `signal_switch`, `signal_button` and
`circuit_plate` in recipes, JEI pages, advancements, the language file and players' chests. Deriving
the id would have renamed all of them silently. `PartTypeTest.thePartsKeepTheIdsTheirBlocksHad`
pins it.

### Three faults from the first play, and two of them were about *aiming*

Reported together: *"не могу ничего подключить к мелкой логике, она постоянно на один пиксель выше
уровня проводов; провода постоянно снапятся на ближайшие провода при подключении, а не к мелкому
конекту; нету предпросмотра для мелкой логики."*

| Fault | Cause, and the fix |
|---|---|
| **A pad drawn a pixel above the wire layer** | the whole part was stood proud of the trace plane because it looked tidier. A pad is *where a trace lands* — drawn in a different plane from the trace, a made connection reads as unmade and there is no way for the player to tell which. **Pads are now exactly coplanar with wire**; only the housing is thicker, which is what a chip is |
| **The coil snapped to a nearby trace instead of the pad** | `WireAim` knew about the studs of **blocks** and nothing else. A part is five pixels across with its pads on the edges, so anybody wiring one is aiming at the housing — and snapping to whatever trace ran past is the one failure that looks exactly like success: the run draws as a continuous line and does nothing. Pads are now searched **before** block studs, because a part is *on* the surface being aimed at while a block's stud belongs to the block behind it |
| **No placement preview** | wire has had a ghost since the coil shipped, and a part needs it more: a five-pixel component has a corner, a footprint *and* a rotation, all decided by where you stand and which way you look. `PartGhostRenderer` draws the footprint with its pads in their real colours — and draws a **refused** placement in red rather than hiding it, because a ghost that vanishes tells you nothing about why |

**The preview and the click call one method.** `PartPlacement.proposed` is asked by both, so what
was drawn is what gets placed. A preview that disagrees with the click is worse than none: the
player aims by the picture and gets something else, with nothing to blame.

`scenario_aiming_at_a_part_snaps_to_its_pad` guards the second one — it lays a trace flush along a
gate's input edge, aims beside the pad, and asserts the aim resolves to the pad. Mutation-verified
by removing the pad search: red. The first and third are drawing, so they are owed to `runClient`
and listed in PLAYTEST §AC.

### The third play: nothing appeared to work, and the animation was why

> *"Визуально непонятно, работает вообще что-то или нет — нажимаю ПКМ по кнопке, по проводам ничего
> не течёт."*

**The charge animation never asked parts.** `WireLive` walked the blocks around the player and read
their `SignalView`; parts publish their state in the chunk data instead, and nothing read it. So a
button really did drive its line, the gate at the other end really did switch — and the wire looked
exactly as dead as a wire that was not connected at all.

That is the *precise* failure the animation was built to end. Its own javadoc says it: *"every
failure has the same symptom — nothing happens; marching charge turns that into a picture."* Adding
a second kind of source and teaching only the server about it put the mod straight back into the
state the pips exist to prevent.

**Its guard is `SignalSourceCoverageTest`,** and it is deliberately a coverage check rather than a
behaviour one: there are two walks — what a line *does* (`WireSignal`) and what it *looks like*
(`WireLive`) — and every kind of source has to appear in both. A third kind will be added one day,
in one of the two files, and nothing else in the build would notice.

**And parts now light their listening pads too**, from the same live set. A gate on a wall shows its
whole truth table: which inputs arrived, and what it decided. That is what makes a mis-wired gate
findable by looking rather than by reasoning.

### Two conductors touching: right rule, wrong decider

> *"Если два провода одинакового цвета рядом провести, они соединяются, даже если ты не ставил
> соединение."*

Correct, and the rule stays: two same-colour conductors touching **are** one circuit — that is what
a splice is, and the whole colour system rests on it. What was wrong is **who decided**. The player
asked to get from one point to another; the router picked a path that happened to run flush against
somebody else's line, and merged two circuits with nothing to see.

Two halves, and both were needed:

- **The router is charged for it.** `WireRouter.Space` gained a `penalty`, and the coil charges six
  steps for a bare pixel touching an existing run of its colour. It detours to keep a gap and still
  gets through a one-lane corridor — a refusal there would be a worse failure than the one being
  fixed, because the player would have no route and nothing to move.
- **The ghost says so anyway.** Whatever the leg *would* join up with is lit orange before the
  click. When there is no gap to be had, the merge is a thing you see rather than discover.

### Turning a part before it goes on

`R` turns the part in your hand; the wrench still turns one already on the wall. The offset rides on
the stack, so it is remembered between placements — a row of ten gates facing an awkward way is one
keypress rather than ten wrench clicks — and the ghost reads the same value the click will, which is
the rule `PartPlacement` exists to keep.

### The visual pass, and the six texels that were the whole problem

> *"Визуально непонятно, работает вообще что-то или нет… сделай намного красивей."*

**`WireModels.wire()` is one 1×1×1 cube at `texOffs(0,0)`, so of the 256 texels in `wire.png` it
samples exactly six — one per face — and every one of them was white.** Every trace, every terminal
stud, every logic part and both ghosts are drawn with that cube. All of them came out as unshaded
blocks of flat colour however carefully the rest of the sheet was painted, and the rest of the
sheet *was* painted: twenty-eight tones nothing ever read.

Those six texels now carry a neutral light model — up brightest, north and west lit, east and
south shadowed, down deepest. Neutral because the renderer multiplies by the insulation colour and
a hue here would drag every colour toward it. One texture, and the entire wire layer stops being
flat.

**The parts are shaded per pixel on top of that.** A five-step ramp per family (the mod's own
`tools/textures.py` rule — *"ramps, not colours"*), lit from the top-left of the face's own axes,
with darker chamfered corners and a dark rim sunk under every pad. Three tones across five pixels
is the difference between a sticker and a moulded package.

**And charge is now visible on every colour of wire**, which it was not:

> *"Проверь, что по белому проводу тоже течёт ток визуально — а то ничего не видно, раньше на нём
> было."*

Exactly right, and the cause is worth keeping: the pip was lit by adding 110 to every channel, so
on white it added nothing. A highlight is **a relationship between two colours, not a property of
one** — anything that says "make it brighter" has a colour it silently fails on, and it is always
the one at the end of the range nobody tried. `sim/wire/Contrast` picks white-hot on dark runs and
deep arc-blue on pale ones, and `ContrastTest` sweeps the whole colour cube rather than the three
colours that came to mind. A live line between pips is also lifted now, so *carrying* reads even
where no pip happens to be.

### The switch did not work, and every scenario here was passing

> *"Мелкий свич вообще походу не работает."*

**It was unhittable.** `PartInteraction.under` resolved a click through `WireAim.exact` — the
pixel literally under the crosshair, with no snap. A switch is three pixels square: a target five
centimetres across on a face a metre wide, which is a fifth of a degree of aim. That is the exact
demand `WireAim` was written to end, in its own words *"ten times finer than the game asks
anywhere else"*, and interaction walked straight back into it. A five-pixel gate was merely
fiddly; the three-pixel switch was the one that read as broken, which is precisely how it was
reported.

**And nothing was red, for a reason worth more than the fix.** Every scenario in `WireScenarios`
closed a switch by writing the part back to the chunk — the *effect* of a click, never the click.
So the whole path a player uses had no coverage at all, which is rule 13's entire subject: *enter
through the same door the player does.* `scenario_a_switch_is_operated_by_clicking_it` now clicks
**two pixels off** the switch's corner, where a real crosshair lands, and requires it to throw;
then clicks it again and requires it to open, because a switch is a state rather than a pulse.

A part is now found by **nearest within two pixels** (`WirePart.distanceTo`, Chebyshev so the
margin is a square). That makes the smallest part a seven-pixel target and still leaves well over
half of every face to the block behind it — a switch bolted to a machine has to be clickable
*and* the machine has to keep opening everywhere else on the same panel. Ties break by position,
never by iteration order (rule 19).

### One press, two toggles

> *"Нажимаю ПКМ по свичу, постоянно пишет open, ток визуально не идёт."*

Both halves of that sentence were one fault. `Minecraft.startUseItem` walks **both hands** and
stops only on an `InteractionResult.Success`; the handler cancelled with the default `PASS`, so the
client moved on to the off hand and sent a **second packet**. The switch closed, then immediately
reopened — so the last message was always `open`, and the line was dead by the time anybody looked
at it.

Two guards, because either alone leaves a hole: the interaction is **consumed** so the client stops
after the main hand, and an operation on a part is refused if that part was already operated **this
tick**. A human cannot press something twice in a twentieth of a second, and there are more ways to
be called twice than there are ways to notice. The wrench needed it as much as the switch — twice
per click is 180°, not 90°.

**The test for it was wrong on the first attempt**, and that is the part worth keeping: it called
the operation twice with the same snapshot, which toggles back to where it already is and looks
harmless. The real second event **re-reads the part from the world**. The mutation stayed green
until the test did the same — rule 13, caught by rule 12's own check.

### The whole lifecycle now goes through the player's own door

The switch bug was hidden by a specific shape of gap, and that shape was everywhere: **every
scenario mounted parts by writing them into the chunk** — the effect of an action, never the
action. So the click was untested, and so was everything else a player does with a part. Four
scenarios close it, and each is the first coverage its verb has ever had:

| Scenario | The door it enters through |
|---|---|
| `scenario_a_part_is_placed_by_using_the_item` | `LogicPartItem.useOn` — the first thing anybody does with a part. Asserts it appears, the item is **spent**, and a second try in the same place is refused without eating another one |
| `scenario_a_button_drives_and_springs_back` | the part whose entire job is *testing a circuit*. A button that stuck down would be a switch with extra steps; one that never drove would take the point of the part with it |
| `scenario_the_wrench_turns_a_part` | rule 22's one "turn this" verb. A turn that did not move the pads is a part that looks different and wires the same — the worst of both |
| `scenario_cutters_take_a_part_off_the_wall` | the only deliberate way off. Without it the sole method is destroying what it is bolted to, which on a habitat hull is not a repair, it is a hole |

All four passed on their first run, which is exactly when rule 12 says to distrust them — a test
never seen failing is unverified. Mutation-verified one at a time: placement that costs nothing, a
button that never releases, a wrench that turns nothing, cutters that keep what they take. Four
runs, four reds, one each.

### The charge became a wave, and an animation got a model

*"Анимации и визуал красивый, не забывай правила."*

The charge was a **binary pip**: a pixel four apart was lit or it was not. That reads as blinking
dots, and blinking dots have a defect beyond looking cheap — **they do not say which way the
current is going.** A crest with a wake trailing behind it does, because the asymmetry *is* the
direction.

`sim/wire/ChargePulse` is that shape, and it is in `sim/` on purpose: rule 25 says a renderer may
paint but must not decide, and it turns out an animation can be held to that too. *"The pulse
actually travels"* is now a test rather than something somebody has to stand and watch — along with
its speed, its period, that it never drifts after a thousand cycles, and that the wake trails
**behind**.

That last one caught the implementation on the first run. `moved - along` and `along - moved` both
animate, both look fine in a screenshot, and one of them tells the player their power flows the
wrong way.

**The same rhythm now drives a part's output pad**, phased by where the pad physically is, so a gate
and the run it feeds read as one flowing thing rather than as a lit dot beside a moving line. One
model, two consumers, one clock.

**And `Contrast.mix` shipped without a test**, which a mutation found by staying green — the
per-pixel-per-frame blend was the one piece of this with no guard on it at all. It has three now.

### The parts move, and a cooking wire gives itself away

*"Анимации и визуал красивый, не забывай правила."*

**A switch that changed between frames told the player it had registered the click and nothing
else.** That is rule 23's subject from the other side: a control you watch move is one you believe
you operated; one that teleports is one you wonder whether you touched. `sim/logic/PartMotion` gives
the plunger a travel — smoothstep, so it eases out of rest and settles into its stop rather than
starting and stopping dead — and the renderer sinks the actual pixel into the housing, so the
motion is the standoff rather than a change of colour.

**A button goes down faster than it comes back**, because a spring is weaker than a finger, and
that asymmetry is most of what makes a press read as a press. Both are pinned: a mutation making
the release as quick as the press goes red, and so does one replacing the ease with a linear ramp —
which is the single most recognisable sign of an animation nobody looked at.

**And a cooking run now smokes.** Rule 9's order of preference says the instrument must not be the
*only* way to learn something: a hazard visible only through the right eyewear is one most players
meet for the first time as a hole in their base. Smoke is readable across a room by anybody, it
thickens as the margin disappears, and it is what overheating insulation actually does. It is
emitted on the ticker's cadence rather than per delivery — a machine drawing twenty times a second
would otherwise bury the world in particles — and **before** the step that might burn the trace
through, because a wire that only smoked after it was gone would be reporting a decision the player
can no longer make.

### The goggles read a part — an unpaid promise from this document's own §4

§4 of this document says the instrument <em>"names it: AND gate — A live, B dead, out dead"</em>.
It never did. The goggles reported the terminals of **blocks** and knew nothing about the parts that
replaced them, so pointing at a gate, a switch or a fuse got you either nothing at all or a panel
about a trace running past it.

It matters most for the two questions a player cannot answer by looking:

- **Which pad did I actually wire?** A run one pixel off a pad draws as a continuous line. The
  readout says `no wire` against that pad, which is the difference between a mystery and a fix.
- **Has this fuse gone?** Which is the entire reason a fuse has a window in it. It now reads
  `BLOWN - replace it (rated 12 A)`.

A part now wins over the wire under the crosshair, because the part is what is being pointed at and
the wire merely arrives at it.

**Every line is read off state the server already published** — the part's own synced record plus
`WireLive`, which already knows which circuits are carrying. That is the constraint that made a part
store its outputs in the first place, paying off a second time: nothing here needed a new packet,
and an input pad can be reported as `LIVE` or `dead` rather than only as `wired`.

### The scenarios got smaller, and that is the measurement

Every wiring scenario used to open with *"a block of clearance between them: two blocks flush
together leave nowhere for the wire"*. That comment is gone from all four, and
`scenario_two_parts_share_one_face` now puts a switch and a gate **on one face of one block** with a
run between them — the layout the block version could not express at all, and the one
[electrical.md](electrical.md) named as "the likeliest explanation of the original report".


## Landing on a terminal is *ending* on it

A terminal is one pixel. The first rule was "a trace occupying that pixel is landed on it", which
is wrong in a way that only shows up once a block publishes more than one stud in a row — and every
machine does, because a terminal strip **is** a row.

A power run approaching a machine along the strip crosses the enable stud on its way to the power
stud. Under the old rule that was a connection, so every powered machine in the game believed
somebody had wired up its enable and was waiting to be told to run. Nothing failed; both halves
were doing exactly what they said.

`WireTrace.endsAt(u, v)` is the rule that replaces it: the pixel must be an **end** of the run —
at most one orthogonal neighbour in the same trace — not a through-point. That is how a screw
terminal works, and it leaves the useful case alone: tapping a bus is a drop that *ends* at the
stud while the bus carries on past, exactly as it would be wired for real.

The distinction applies to blocks' terminals and not to parts' pads. A pad is a contact on the face
the part is lying on, and a run crossing it is genuinely touching it; a stud is a screw.

### The power half of the same bug

`WirePower.runFrom` had the comment *"a run that merely passes across a machine is passing across
it, not wired to it"* sitting directly above code that did not do that. A control line crossing a
power stud answered before the properly wired cable — the method takes the first stud that has
anything on it — so the machine resolved its supply onto a circuit with no batteries and quietly
got nothing at all. A correctly wired machine, killed by a signal wire near it.

Both halves now use `endsAt`.

### Four places, one misunderstanding

The rule was got wrong everywhere it was asked, and each site failed differently:

| Where | What it did |
|---|---|
| `WireSignal` | the enable satisfied by the machine's own power cable |
| `WirePower` | the supply resolved onto a circuit with no batteries on it |
| `WireReadout` | the goggles calling a crossing "wired" |
| `WireLive` | current animated down a wire that is not attached |

`TerminalStripTest` now scans for the *question* rather than listing the answers: anything that
works out a terminal's pixel is about to decide something about that stud, and it either uses
`endsAt` or it is on a short list of places that only draw or aim — a list somebody has to add
themselves to on purpose.

Two things stay `has`: a **part's pad**, which is a contact patch a run genuinely lies on, and
anything that is only aiming or drawing.

### The goggles say which

Three states on a stud, not two: `no wire`, `crossed, not landed`, and `wired`. A rule the player
cannot see is a rule that reads as the game being broken — a run drawn straight across a stud looks
exactly like a run landed on it, and until the readout said otherwise the only difference was in
the behaviour.

## Two inputs on one block

Machines publish `enable` and `servo`, both `SIGNAL_IN`. That makes any question of the form *"is
any input of this block live"* unsound, because it will be answered by whichever input happens to
be live rather than by the one being asked about. Signal reads are therefore label-scoped —
`anyInputLive(level, block, "enable")` — and the labels live on `Terminated` rather than as string
literals at each site. See PLAN rule 44.
