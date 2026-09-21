# Plan — The circuit editor: a board you place parts on, not a list you fill in

> Re-read [PLAN.md](../PLAN.md) rules 1–25 before working from this, and
> [electrical.md](electrical.md) §E19 for what the plate is for. This document **overturns** a
> decision recorded there, and says so in §1 rather than quietly editing it away.

Status: **specified here, built in this pass.**

---

## 1. The decision this reverses, and why the old reasoning was wrong

[electrical.md](electrical.md) §E19 says, in its own words:

> *"The editor is a netlist, not a canvas. The obvious design is a grid you draw wires on, and it
> would be a second, worse copy of the wire layer the player already has — in a window, with none
> of its rules."*

That argument was made and shipped. It was wrong, and the report is exact about how:

> *"редактор плат говно полное, он буквально текстовый… это детская забава, всё буквально
> текстово, не редактор а текстовый документ"*

**What the argument got right:** a canvas that re-implemented the wire layer badly would be worse
than a netlist. **What it got wrong:** the thing it built instead is not a netlist either. A
netlist is a *description* — `U1 AND A B` — and an engineer reads one because they already hold the
schematic in their head. What shipped was a table of cycling buttons, which is neither the drawing
nor the description: you cannot see the circuit, you cannot see what feeds what without walking
every row, and adding a connection means clicking one button up to twelve times to land on the
value you wanted.

**And the "second copy of the wire layer" fear was answering the wrong risk.** The wire layer is
about *routing* — pixels, corners, colours, obstacles, metal. A plate's interior has none of that.
It is a **connectivity** editor: which output feeds which input, and nothing else. Those are two
different problems, and expressing the second one as a picture is not a copy of the first. Every
schematic capture tool on earth is a canvas for exactly this reason.

**So: a board.** Parts sit somewhere. Pins are visible. You drag from a pin to a pin and a wire
appears. That is the thing the player asked for and it is also what the job actually looks like.

### 1.1 What would make *this* lazy, named first

| The lazy version | Why it is lazy |
|---|---|
| **A canvas where wires are drawn by hand, pixel by pixel** | it *would* be the wire layer again, in a window, minus the world. The player already routes wire; inside a chip, routing is not the interesting decision — connectivity is |
| **Free-floating boxes with no grid** | overlapping parts, wires through parts, and a layout that means nothing. A schematic is on a grid because a grid is what makes two drawings comparable |
| **A canvas that lets you build a broken circuit and complains at save time** | the plate's whole guarantee is that a circuit which exists is a circuit that computes (§3). A refusal after the fact is a refusal in the wrong place |
| **Positions that are not saved** | reopen the plate, everything has been re-laid by an algorithm, and the drawing you made to understand your own circuit is gone. The layout *is* the documentation |

## 2. What the player does, sees, learns, and how it fails

| | |
|---|---|
| **Does what** | Authors a small combinational circuit — up to eight gates, four inputs, four outputs — as a drawing |
| **Player does what** | Opens the plate. Picks a gate from the palette, clicks a cell on the board to drop it there. Drags from a source pin (an input pin A–D, or a gate's output pin) to a destination pin (a gate input, or an output pin W–Z); the wire appears. Drags a placed gate to move it. Right-clicks a gate to delete it, or clicks a wired input pin to disconnect it |
| **Player sees what** | The board: parts as boxes carrying their symbol, pins as studs, wires as orthogonal lines between them. An unconnected input pin is hollow and dim — *the schematic shows unbound terminals plainly* (rule 17). While dragging, the wire follows the cursor and every pin it **may legally land on** is highlighted, so the loop-free rule is visible as an affordance rather than met as a refusal. The plate's output expression is written along the bottom, live |
| **Learns it how** | The palette names each gate and its truth table on hover; JEI carries the plate's page. The first thing a player sees on opening a blank plate is four input pins on the left, four output pins on the right, and nothing between them — which states the problem |
| **Fails how** | A drag that would close a loop: the destination pin is **not** highlighted and the drop does nothing, with the reason on the status line (*"a plate cannot loop — that gate already reads this one"*). A gate dropped on an occupied cell does nothing. A gate with an unconnected input reads as false, which is a real state and is drawn as one, not as an error |
| **Proven how** | `CircuitTest` — the model's cycle refusal and its topological renumbering, over the cases in §5. The screen itself is `runClient` (rule 4, and honestly: no gate draws a frame) |

## 3. The model change, and the invariant it must not lose

`sim/logic/Circuit` today is a list of nodes where **a node may only read an earlier node**. That
is what makes a plate loop-free, single-pass and always defined, and it is worth keeping exactly
as it is.

A canvas cannot ask the player to think in list order. So the editor works in the language the
player is using — *this pin feeds that pin* — and the model keeps working in the language it needs.
The seam is one operation:

```
Circuit.linked(target, input, source)   →  Optional<Circuit>
```

1. Build the directed graph the link would create.
2. If it has a cycle, **return empty**. The link never happens, so an invalid circuit is never
   constructed — the guarantee of §"Refused at construction, not at evaluation" survives intact.
3. Otherwise **topologically sort** the nodes and rewrite every index. The list stays in an order
   where every node reads only earlier nodes, which is what the record's constructor already
   enforces and what `evaluate` already relies on.

**Why the sort rather than a looser rule.** The alternative is to relax `Circuit` to allow forward
references and check acyclicity at evaluation. That moves a construction-time guarantee to run
time, which is the exact thing §E19 chose against, and it would put the failure in the world where
there is nothing to look at.

**And the sort must be deterministic** (rule 19). Ties are broken by the node's board position —
top-to-bottom, then left-to-right — never by hash order, so opening the same plate twice draws the
same numbers on the same gates.

### 3.1 Positions are part of the circuit

Each node gains `x, y` on a coarse board grid. That is data the model does not use and the player
cannot do without: a layout is how a person understands their own circuit three days later, and
regenerating it would throw away the only documentation the plate has.

They are saved and sent with the rest of it. A missing or absurd position off a save or a packet
falls back to an auto-layout column — untrusted input must degrade, not throw (the rule
`CircuitPlate`'s stream codec already follows).

## 4. What is deliberately *not* in it

- **No routing.** Wires between pins are drawn by the screen, orthogonally, and are not data.
  There is nothing to author about a wire inside a chip and nothing that can go wrong with one.
- **No new gates, no memory, no timing.** This is a new way to author the same circuit
  (electrical.md §E19 states why a plate cannot latch, and that reasoning is untouched).
- **No zoom, no scroll.** Eight gates fit on one board by construction. A viewport that can hide
  part of a circuit is a viewport that can hide the part that is wrong.

## 5. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | empty circuit; one gate, unconnected; one gate feeding an output; a chain of three; a diamond (one gate feeding two, both feeding a fourth); eight gates, the maximum; a gate whose two inputs are the same source; an output driven directly by an input pin; a node removed from the middle of a chain |
| **Player behaviours** | wires the obvious way (left to right); wires **backwards** — drops the last gate first and then feeds it; tries to feed a gate from itself; tries to feed a gate from something downstream of it; disconnects a pin; deletes a gate other things read; moves a gate after wiring it; fills the board and tries a ninth |
| **World events** | plate saved and reloaded; plate sent over the network; a malformed circuit arrives off the network; the `Gate` enum reordered between versions |
| **Expected** | a link that would close a loop is refused and **nothing changes** — not the nodes, not the outputs, not the positions; a legal link renumbers the nodes so every node still reads only earlier ones; evaluation is unchanged by renumbering — the same inputs give the same outputs before and after; positions survive save, load and the wire; deleting a gate leaves its readers dangling rather than re-pointed |

**The row that matters most:** *renumbering must not change what the circuit computes.* The
topological sort is the one piece of machinery that touches every index in the record at once, and
if it is wrong the symptom is a plate that silently computes something else after an unrelated
edit — the same shape of fault as `withoutLastNode` silently re-pointing a source, which
electrical.md §E19 already names.

**The second:** *a refused link changes nothing at all.* A half-applied edit that leaves the
positions moved and the wire absent is worse than either outcome, and it is what a naive
"mutate then validate then roll back" would produce.

**Deliberately not covered, and where the assertion goes instead (rule 14):** the drawing. No
automated gate renders a frame, so *"the wire follows the cursor"*, *"legal pins are highlighted"*
and *"an unbound pin looks unbound"* are owed to `runClient` and are listed in PLAYTEST. What is
mechanised is the half underneath: the legality the highlight is drawn *from* is one method
(`Circuit.canLink`), and it is the same method the drop calls — so a pin cannot be highlighted as
legal and then refuse the drop (rule 20's shape, and rule 23's).

### Mutations planned (rule 12 — a test never seen failing is unverified)

| Mutation | Must go red |
|---|---|
| `canLink` always returns true | the loop-refusal test |
| The topological sort returns the nodes in their original order | the chain-wired-backwards test |
| The sort breaks ties by list order instead of by position | the deterministic-order test |
| A refused link still writes the moved positions | the *nothing changes* test |
| Positions are dropped from the codec | the save/load fixture |

## 6. Mutations run

| Mutation | Went red |
|---|---|
| `canLink` always returns true | `aLinkThatWouldLoopIsRefusedAndNothingMoves`, `aGateCannotBeFedFromItself` |
| The topological sort never fires (`alreadyOrdered` always true) | `aChainWiredBackwardsComputesTheSameThing`, `renumberingLeavesTheAnswersAlone` |
| The sort breaks ties by list order instead of by board position | `theNumberingComesFromTheBoardAndNotFromTheEditOrder` |
| The source pin is read after being cleared (the shipped refusal bug) | five of `BoardEditorTest`, headed by `wiringAnInputStraightToAnOutputOnABlankPlateWorks` |
| Pressing a gate does not pick it up (the shipped drag bug) | four of `BoardEditorTest`, headed by `aGateCanBePickedUpAndPutDownSomewhereElse` |

**Not run, and why:** *"a refused link still writes the moved positions"* has no mutation because
there is nothing to mutate — `linked` returns `this` before constructing anything, so there is no
half-applied path to break. That is the point of writing it that way, and
`aLinkThatWouldLoopIsRefusedAndNothingMoves` asserts the property directly rather than the absence.

## 7. What building it changed

**Renumbering on every link was wrong, and the tests found it before the player did.** The first
version sorted after *every* edit. It is correct and it is horrible to use: wiring one pin can
renumber every gate on the board, so `#3` becomes `#5` under the player's hand for no reason they
can see. `normalised` now fires **only when a link actually points backwards** — which is rare,
because wiring left to right never does — and the ordinary edit leaves every index alone.

The tests noticed first: three of them had to address gates by *searching for the gate* rather than
by index, because the index moved under them. When a test cannot hold on to a name, neither can a
player.

**The codec round trip could not be unit-tested, and the assertion moved rather than vanished
(rule 14).** The MC-free test source set has no serialization library on it — deliberately, that is
rule 1 working — so `CircuitPlate.CODEC` cannot be exercised there at all. The check that a board
layout survives being written down now lives inside
`scenario_a_plate_computes_what_it_was_given`, where NBT is available. It is five lines and it is a
real gate; the alternative was a comment saying it was probably fine.

**The plate became a wire-layer part while this was being built**, so the editor gained a second
target: it now edits either the plate in your hand or the one on the wall, and the payload carries
which. The wall case is range-checked on the server, because the position comes off the network and
without that check a client could rewrite the logic of any plate in the world it knew about.

### 7.1 It shipped broken, and the reason is now PLAN rule 25

Reported the moment it was played: *"не могу ничего двигать в редакторе, не могу ничего подключить,
пишет a plate cannot loop хотя даже ничего не подключил"*. Both faults were one line, neither was
visual, and neither was reachable from any test.

| Fault | Cause |
|---|---|
| **Every connection refused**, including the first on a blank plate | `land` cleared the field naming the source pin *before* the legality check read it. With no source, `canLink` was never consulted at all — the refusal was the editor describing its own state and blaming the circuit |
| **No gate could be dragged** | a gate box registered itself as a clickable control purely to carry a tooltip. The click dispatcher runs the first matching control and stops, so the press was swallowed before the drag could start |

**The fix is structural, not two patched lines.** `sim/logic/BoardEditor` is now the editor's whole
interaction as a state machine over `Circuit` — press a pin, release on a pin, pick a gate up, put
it down — with no Minecraft in it. The screen kept geometry and paint, which is the part that
genuinely needs eyes.

Thirteen scenarios in `BoardEditorTest` press pins and drag gates. Mutation-verified against both
originals: restoring the cleared-field read turns five red; making a press on a gate not pick it up
turns four red.

**Two smaller things came out of it and are worth keeping:**

- **A tooltip is not a button.** Two lists now — one for things that act, one for things that
  explain themselves. Conflating them is what swallowed the drag.
- **A held gate is held by its square, not its index** (rule 19). Wiring backwards renumbers the
  board, and an index kept across a click would afterwards name a different gate.
  `aGateHeldWhileTheBoardRenumbersIsStillTheSameGate` pins it.

### 7.2 The drag had no picture

Asked for straight after: *"в редакторе сделать гостинг когда перетаскиваешь что-то"*. It is the
missing half of a drag — the board sat unchanged while the mouse moved, so nothing told you that
you had hold of anything. The carried gate now follows the cursor, its old square stays drawn
underneath so the move reads as a move rather than a disappearance, and the target square is
outlined **green when free and amber when taken** — the refusal visible before the release instead
of reported after it. The same outline appears while a gate is armed from the palette, because that
is the same question.

### 7.3 It is a board now, and it looks like one

*"Сделай намного красивей визуал."* The panel was grey bevels, grey knobs and the word "NAND".

- **The board is a board**: soldermask green with a lip, a lit top-left edge and a via at every
  cell corner — so the grid a gate snaps to is visible without drawing a cage around each square.
  A player is looking at the inside of a component they are holding; if it looks like every other
  machine screen, nothing says the rules in here are different.
- **The gates are the ANSI distinctive shapes** (`client/hud/GateSymbol`): AND is a D, OR is a
  pointed shield, XOR is that shield with a second back arc, NOT is a triangle — and the bubble is
  the inversion, in the place it is on paper. Nobody reads a real schematic word by word, and the
  reason is that the shapes are faster than any font. Drawn per row from the curve's own
  arithmetic, so there is no sprite to keep in step with the palette.
- **Traces are copper**: a dark shoulder, the metal, a lit top edge, and a via at every elbow —
  which is also what stops two traces sharing a column from reading as one.
- **Pads are pads**: a dark rim, tinning, a lit corner, and an unwired input is drawn **hollow**,
  the through-hole nobody has filled (rule 17's half of commissioning).
- **The parts bin shows the symbols**, side by side — which is the only place a player finds out
  that NAND is an AND with a bubble rather than a fourth unrelated word.
- **The dragged gate is lifted**: a softer, further shadow, because that is the only cue that says
  *in the air* rather than *somewhere else on the surface*.

## 8. Nested plates were still gate-shaped, and that was the bug

Reported the moment somebody nested a real plate: *"платы которые я вставляю в продвинутую плату
имеют всего два соединения на вход и один на выход хоть по факту 4 и там и там"* — a `PLATE` has
four real pins each side (`PartType.PLATE.pads()`), a `MACRO_PLATE` has five
(`PartType.MACRO_PLATE.pads()`), and every nested node on the board showed **two inputs and one
output regardless**, because `Circuit.Node` only ever had two `Source` slots and every reference to
a node's output picked "the" output — there was no way to address a second one. `flattened()`'s own
comment already admitted this was deferred: *"wiring more than two of a nested plate's own inputs —
or reading more than its first output — needs the board editor to grow per-cell pin counts, which is
real future work, not this fix."* This is that fix.

**The model change, kept as small as it can be:**

- `Circuit.Source` gains a third field, `output` — which output of a referenced node this source
  reads. Always `0` for anything that reads a gate (a gate has exactly one output, so the field is
  inert there) and `0..4` for anything that reads a nested plate. `Source.fromNode(i)` still means
  "output 0 of node i" — every existing call site keeps meaning exactly what it always meant.
- `Circuit.Node` stores its inputs as a list rather than fixed `a`/`b` fields, and a subcircuit node
  carries its own real pin count (`pins`) — the number of pads the *part that was actually inserted*
  has, four or five, not a number the model invents. A gate node's list is always exactly two long
  regardless (`a()`/`b()` still read the first two, unchanged); a subcircuit node's list is padded or
  trimmed to `pins` by the record's own compact constructor, so a malformed load degrades to "every
  extra input reads off" rather than throwing.
- **Where the pin count comes from:** the side panel already reads a carried chip's own
  `LogicPartItem.type()` (`PLATE` or `MACRO_PLATE`) to draw its row; it now also reads
  `type().inputs().size()` (four or five) and carries that number through `armSubcircuit` →
  `addedSubcircuit` into the node. The number is provenance the model cannot derive any other way —
  a nested `Circuit` always declares the same fixed five slots internally
  (`Circuit.INPUTS`/`OUTPUTS`), so nothing about its own shape says whether it came from a four-pin
  or five-pin part.
- **`flattened()`** now maps every node to a *list* of flat sources, one per real output, instead of
  one. A gate's list has one entry; a nested plate's has `pins` entries, each resolved from that
  sub-circuit's own `outputs()` at the matching index. Reading an index the node does not have
  (an out-of-range `output`, the same shape of bug `mapSubSource` was already guarding against for
  input pins) resolves to `Source.off()` rather than silently reusing a neighbour's wiring.
- **Topological sort, removal and cycle detection** (`normalised`, `removed`, `hasLoops`,
  `alreadyOrdered`) now walk *all* of a node's inputs, not just the first two — a five-pin nested
  plate's fifth input has to be shifted, remapped and cycle-checked exactly as the first one already
  was, or wiring it would silently do nothing the moment a removal or a backwards link touched the
  board.

**What the editor draws.** A gate box stays exactly the shape it always was — one or two input pads,
one output pad, `BOX_H` tall. A nested-plate box grows to fit however many pins it actually carries
(`node.inputCount()` / `node.outputCount()`, read from the same place the evaluator reads them, so a
pin can never be drawn as connectable and then have nothing behind it — rule 20's shape again), with
pins spaced down each long edge the same way the plate's own edge pins are.

**Test:** a gametest that nests a real `MACRO_PLATE` (five pins) inside another, wires a signal
through its third input and reads its second output, and asserts the outer plate's evaluation
depends on both — the case that silently did nothing before this fix, because neither pin existed to
wire.
