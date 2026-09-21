# Plan — Buses: eight lines as one gesture, and none of them a new thing to store

> Re-read [PLAN.md](../PLAN.md) rules 1–63 before working from this, plus
> [wire-parts.md](wire-parts.md) (the parts tier and the colour rule), [computer.md](computer.md)
> §1.3 and Phase 4 (the one paragraph this expands), and [memory-chips.md](memory-chips.md) §6 (the
> bug that is the reason §2.2 below is not negotiable).

Status: **built and gametested.** `RibbonGeometry` + `WireRibbonItem`/`WireRibbon` +
`WireRibbonGhostRenderer` + `scenario_a_ribbon_lands_on_a_pad_row_and_stays_separate` — see §6 for
the mutation table. Found stale while auditing design docs for `design/progression-economy.md`.

Asked for, in the roadmap's own words: *"An 8- or 16-line bus laid as one gesture, and landed on a
chip's address pads as one gesture. Every connection between CPU and memory is a bus; doing them one
pixel-run at a time multiplies the build's labour by eight before anything interesting has been
wired."*

---

## 1. Two facts already in the code that decide the whole shape

Neither was designed for this. Both are load-bearing, and reading them wrong is how this phase
ships broken.

### 1.1 A lane's offset already survives corners — for free

`PixelGeometry`'s own summary, and it is not a footnote there either:

> **The coordinate along the shared edge is preserved through all three.** That is what makes a run
> stay on its own lane when it turns a corner instead of sliding sideways.

Three ways exist to leave a face (straight on, inside corner, outside corner) and every one of them
carries the across-travel coordinate through. So **N traces laid at a constant offset stay at that
constant offset across every seam and corner in the base**, with no new geometry, no new
adjacency rule, and nothing to test that `PixelGeometryTest` does not already cover.

This is the entire reason this phase is small. A bus is not a new kind of connection; it is *N
ordinary traces that happen to keep their spacing*, and the spacing keeps itself.

### 1.2 Every multi-pad part in the set already has pitch 2 — so a bus does too

Read straight off `PartType`:

| Part | Pads | Coordinates | Pitch |
|---|---|---|---|
| `PLATE` | `A`–`D`, `W`–`Z` | `v = 0, 2, 4, 6` | 2 |
| `MACRO_PLATE` | `A`–`E`, `V`–`Z` | `v = 0, 2, 4, 6, 8` | 2 |
| `RAM` | `a0`–`a3` | `v = 2, 4, 6, 8` | 2 |
| `RAM` | `d0`–`d3` | `u = 2, 4, 6, 8` | 2 |
| `RAM` | `q0`–`q3` | `v = 2, 4, 6, 8` | 2 |

Not a coincidence and not a style choice — `PartType.Pad`'s own javadoc states the rule it comes
from: *"Pads are never adjacent to each other… two runs of the same colour landing on neighbouring
pixels are touching bare metal, which is a short."*

**So the bus's lane pitch is 2, decided years before this document.** A bus that landed lanes one
pixel apart could not touch any part in the mod. And that fixes the ceiling immediately:

```
FaceBasis.GRID = 16 pixels ÷ pitch 2 = 8 lanes, exactly one face wide
```

Eight is not a number picked because it is a byte. It is the number of lanes that physically fit,
which then *happens* to be a byte — the good kind of coincidence, and worth saying out loud in the
JEI page rather than presenting eight as an arbitrary cap.

## 2. What a bus is

### 2.1 Not an object. A gesture that leaves ordinary traces behind

**Nothing new is persisted. At all.** No `Bus` record, no bus id on a trace, no new field on
`WireChunk`.

The tempting design — a first-class `Bus` object holding its N lanes — is the exact shape rule 16
was written about after two rooms shared one `RoomState`:

> **Nothing stores a network id, deliberately.** The tempting design is to label each network and
> update the labels on change, and that is precisely the shape that once gave two rooms one
> `RoomState`: cutting a network has to name two things, and whatever is left over keeps answering
> to the old name. A network derived on demand cannot split wrongly, because there is nothing to
> split.

A stored bus has every one of those failure modes and one worse: cut three lanes of an eight-lane
bus with the snips and the stored object is now a lie that still renders, still reports eight lanes,
and still says it is connected. Whereas eight ordinary traces that were laid together and then had
three cut are — correctly, with no code at all — five traces and three gaps.

So `Ribbon` is a **tool**, and what it leaves in the world is indistinguishable from eight runs laid
by hand with the coil. That is the feature, not a compromise: every existing thing that reads the
wire layer (`Wires.network`, `WireTicker`, `PartLogic`, the renderer, the snips, save/load) needs
**zero changes** and cannot disagree with a bus about anything, because there is nothing there to
disagree with.

### 2.2 Every lane gets its own colour, and this is not optional

Two same-colour conductors touching **are** one circuit — the rule the whole colour system rests on,
and physically right. `Wires.brushes` charges a route `BRUSH_PENALTY = 6` for coming near an
unrelated same-colour run, but a penalty **is not a refusal**: in a one-lane corridor the router
still lays it, correctly, because refusing would be worse.

So a "same colour, rely on the one-pixel gap" bus is a bus that silently merges the first time the
world is tight. That is not hypothetical — it is [memory-chips.md](memory-chips.md) §6, where this
project's own gametest wired ten RAM lines in one colour and read `15` instead of `9`:

> two data lines that were never closed were reading live anyway, merged onto a network a *closed*
> line elsewhere had made live… missed here on the first pass because ten lines felt like "just a
> few more" than that scenario's three.

Distinct colours make lane independence **a property of the data**, true regardless of what the
geometry had to do to get round a pillar. A gap is a property of the geometry, and geometry is
exactly what a router is allowed to compromise.

**The ceiling this sets, stated rather than discovered later:** `DyeColor` has 16 values, so 16 is
the total number of *mutually adjacent* lanes possible anywhere. An 8-lane bus spends 8 of them for
as long as it runs alongside anything else. Two 8-lane buses can reuse the same eight colours
provided they never touch — which is ordinary wiring discipline, the same as any two runs.

### 2.3 Lane 0 is marked, because a real ribbon cable is

After a bus crosses a base and turns four corners, which lane is bit 0? A real ribbon cable answers
this with a red stripe down one edge, for exactly this reason and no other — a folded ribbon is
otherwise symmetric and plugging it in backwards is silent.

So: **lane 0's colour is fixed and is the same on every bus** (`RED`, matching the convention it is
borrowed from), and the ghost labels it while placing. The remaining lanes take the next colours in
a fixed order. A player who has seen one ribbon cable already knows what the red edge means, and one
who has not learns something true — the same standard `PartRenderer`'s inversion bubble is held to.

### 2.4 Cost is N lanes of copper, undiscounted

`WireStock.spend` already charges per fresh pixel. A bus charges eight times, because it *is* eight
conductors and pretending otherwise would make a ribbon cheaper than the metal in it. The labour
saved is the player's, which is the labour §1.3 of [computer.md](computer.md) identified as the
binding constraint — not the copper.

## 3. The gesture

Mirrors `WireCoilItem` deliberately — a player who can lay a wire can lay a bus, and every mode,
mistake and message they already know carries over.

| Action | What happens |
|---|---|
| Right-click a surface | take hold of the ribbon's edge at this pixel — this is **lane 0** |
| Right-click again | route the leg; all N lanes ghost while moving, all N are laid on commit |
| Right-click a part's pad | land the N lanes on N consecutive pads (§3.2) |
| Sneak + right-click surface | let go / pull up |
| Right-click air | routing mode (`PATHFIND` / `STRAIGHT`), as the coil |
| Sneak + right-click air | lane count: 4 or 8 (the two widths any part in the set can accept) |

### 3.1 Route once, offset the rest — never route N times

**Running A\* eight times is the wrong implementation and it fails in a specific way:** eight
independent searches can each pick a different way round an obstacle, and two lanes that pass on
opposite sides of a pillar have *crossed*. Bit 3 arrives where bit 5 was expected, everything still
looks wired, and the machine computes nonsense.

So: **route lane 0 with the existing `WireRouter`, then derive lanes 1..N−1 by offsetting lane 0's
path pixel by pixel.** An offset path cannot cross the path it was offset from, cannot pick a
different side of anything, and has the same shape by construction rather than by hope.

The offset uses the same across-travel coordinate `PixelGeometry` already preserves (§1.1), so the
derivation is a per-pixel map and not a second search.

**When an offset lane is blocked** — lane 0 fits through a gap, lane 6 does not — the answer is
**refuse the whole leg and say which lane stopped and where**. Not "route that one lane around":
that is the same crossing hazard by a different door, and it is `WireRouter.Mode.STRAIGHT`'s own
established philosophy applied one level up:

> A router that quietly went around an obstacle when the player asked for a straight line would be
> overruling them; refusing, and showing where it stopped, leaves the decision where it belongs.

The ghost draws the blocked lane in the refusal colour `PartGhostRenderer` already uses for a
refused placement, for the same stated reason: *a ghost that vanishes tells you nothing about why.*

### 3.2 Landing on pads

`PartType.inputs()` and `outputs()` return pads **in declaration order**, and `MemoryLogic` already
depends on exactly that (`a0..a3` at indices 0–3, `d0..d3` at 4–7). So "the run of N consecutive
pads starting at the one you clicked" is already well-defined, with no new metadata on `PartType`.

Clicking `RAM`'s `a0` pad with a 4-wide ribbon lands lanes 0–3 on `a0`–`a3`. Clicking `d0` lands
them on `d0`–`d3`. Refuse — naming the part and the pad — when fewer than N consecutive pads remain
from the clicked one, rather than landing four of six lanes and leaving two dangling.

**Landing is where a bus can still be wired backwards**, and the marked lane 0 (§2.3) is what makes
that visible rather than silent. The ghost shows lane 0's stripe against the pad it will land on;
`WireReadout` naming the pad under the crosshair already exists and does the rest.

## 4. What this does not claim

- **It does not make a 16-bit machine practical.** Sixteen lanes is every dye colour in the game,
  leaving none for power, control or anything else in the base. Eight is the honest working width;
  sixteen is possible in isolation and should be described that way in JEI, not advertised.
- **It does not speed anything up.** Eight lanes refresh exactly as eight traces do. This phase buys
  player time, which §1.3 says is the constraint — it does not touch the simulation at all.
- **It does not solve routing *through* a dense board.** Eight lanes need a 16-pixel-wide clear
  corridor. In a base already full of wire, they will often refuse. That is honest and visible
  (§3.1), and the answer is the player leaving room — the same answer the coil already gives.
- **It is not a new electrical concept.** After the click there is no such thing as a bus in this
  mod, and every tool, test and renderer that existed before this phase keeps working because there
  is nothing new for them to know about.

## 5. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | a 4-lane and an 8-lane ribbon; a leg with no turns; a leg turning one inside corner; one outside corner; a leg crossing a cell seam straight on; a leg crossing a chunk boundary; a leg where lane 0 fits and lane 7 is blocked; a leg where the *middle* lane is blocked and both edges fit; a ribbon laid onto pixels an earlier ribbon already occupies; a ribbon whose lane 0 is the only pixel free |
| **Player behaviours** | lays an 8-lane bus between a `MACRO_PLATE` and a `RAM` and reads a value across it; lands a 4-lane ribbon on `RAM`'s `a0` and a second on `d0`; lands one deliberately offset by one pad and confirms the machine reads wrong *and that the stripe shows why*; cuts three lanes out of a laid bus with the snips and finds five intact traces and three gaps; lays a bus, saves, reloads, and it still carries |
| **World events** | a chunk unloads mid-leg (the router must stall visibly, as `Wires.network` already does for `truncated`); a block placed across a laid bus afterwards (burial still works — the trace stays where it was); two buses laid parallel one pixel apart with overlapping colours |
| **Expected** | every lane of a committed bus is a *separate* `Wires.network` from every other lane, on every variant above, including after corners and seams; lane order at the far end is the same as at the near end (no crossing, ever); a refused leg lays **nothing at all** — not lane 0, not a partial ribbon; the pixels laid are exactly the pixels the ghost drew; wire stock is charged for N lanes and only for fresh pixels |

**The row that matters most:** *every lane of a bus is its own network, after every corner.* This is
the property the whole phase exists to guarantee, it is the one [memory-chips.md](memory-chips.md)
§6 already broke by hand once, and it is the one that fails silently — a merged pair of lanes reads
as a working machine that computes the wrong answer. A test asserting "eight traces were laid" would
pass on a bus whose lanes are all shorted together; the test must assert *separation*, by walking
`Wires.network` from each lane and checking the other seven are absent from it.

**The second:** *a refusal lays nothing.* A half-laid bus is worse than no bus — it looks connected,
costs copper, and the missing lanes are the ones nobody looks at. Every refusal path must be tested
for having written zero pixels, not merely for having reported an error.

### Mutations planned (rule 12 — a test never seen failing is unverified)

| Mutation | Must go red |
|---|---|
| Lanes are laid at pitch 1 instead of 2 | the lane-separation test — adjacent lanes of *different* colours survive, so this must be caught by the pad-landing test instead: lanes land on pixels that are not pads |
| Every lane gets the same colour | the lane-separation test, on the very first leg — all eight flood-fill into one network |
| Lanes are routed with N independent `WireRouter.route` calls instead of offsetting lane 0 | the obstacle variant where two lanes would pass opposite sides of a pillar — lane order at the far end differs from the near end |
| A blocked offset lane is silently skipped rather than refusing the leg | the "lane 7 blocked" variant — a 7-lane bus is laid where 8 were asked for |
| A refused leg still lays lane 0 | the "refusal lays nothing" assertion on every refusal variant |
| The offset is applied along travel instead of across it | every turn variant — lanes stack on top of each other, or fan out along the run |
| Lane 0's marker colour is assigned per-bus rather than fixed | the pad-landing test that deliberately lands backwards — the stripe no longer identifies bit 0 |
| Wire stock is charged once instead of per lane | the stock assertion on an 8-lane leg |
| The offset derivation re-derives the across coordinate instead of using `PixelGeometry`'s preserved one | the outside-corner variant specifically — the one place `FaceBasis.transfer` mirrors the value |

## 6. Mutations run

Built as `RibbonGeometry` (`sim/wire`, Minecraft-free) + `WireRibbonItem`/`WireRibbon` (the tool) +
`WireRibbonGhostRenderer` (client preview) + a real gametest,
`scenario_a_ribbon_lands_on_a_pad_row_and_stays_separate` — lays a 4-lane ribbon by running the
exact sequence `layLeg` runs (`WireRouter` for lane 0, `RibbonGeometry.laneRoutes` for the rest,
`Wires.placeAll` per lane) onto a real `RAM` chip's `a0`–`a3` pads, then asserts each lane's own
`Wires.network` is exactly its own pixels — none of another lane's.

| Mutation | Went red |
|---|---|
| `LANE_PITCH` changed from 2 to 1 | Every geometry test in `RibbonGeometryTest` immediately — not just the pad-landing check the plan predicted. The exact-pixel assertions (`aStraightRunOffsetsEveryLaneByExactlyTwoPixels`, the corner tests, the seating tests) all hardcode the pitch-2 answer, so a pitch change breaks them directly rather than only showing up once something is laid onto real pads. Stronger coverage than planned, not weaker. |
| Offset applied along travel instead of across (`acrossIsV` negated) | `theOffsetAxisFollowsWhicheverAxisTravelIsNotOn`, `aStraightRunOffsetsEveryLaneByExactlyTwoPixels`, `seatingFlipsDirectionWhenTheDefaultSideRunsOutOfRoom`, and — the sharpest one — `noLaneEverStepsOntoAnotherLanesPixel`: with the offset on the wrong axis, lanes stack on top of each other along the direction of travel instead of fanning out beside it. |
| Outside-corner and inside-corner `Move.Kind`s swapped in `classify` | `anOutsideCornerCarriesTheOffsetThroughTheMirror` and `anInsideCornerCarriesTheOffsetToTheRightCoordinate` — each catches the other's mutation, since swapping the labels makes every corner replay through the wrong one of `PixelGeometry.corner`'s two branches. |
| A blocked offset lane silently dropped from the result instead of refusing the whole set | `aLaneThatRunsOffTheFaceAfterACornerRefusesTheWholeSet`, exactly as named — the mutated version returns a present-but-7-lane result where 8 were asked for, and the test's `assertFalse(lanes.isPresent())` catches that directly. |

**A prediction in §5 that turned out wrong, and why — the honest finding worth keeping:**
"Every lane gets the same colour" was planned to be caught by the gametest, "all eight flood-fill
into one network." Tried for real (`LANE_COLOURS` set to all `RED`): **the gametest still passed.**

The reason is worth stating plainly, because it is not a gap in the test — it is what `RibbonGeometry`
actually guarantees. `Wires.network`'s flood fill only ever crosses to a pixel that is an *ordinary
neighbour* of one already in the network (`PixelGeometry.neighbours`, one step away). Four lanes
built by `laneRoutes` sit exactly `LANE_PITCH` = 2 pixels apart at *every* point along a shared
route — never touching — so same colour or not, they are simply too far apart to flood into each
other. Colour has nothing to do with it here; **pitch alone already keeps a single ribbon's own
lanes apart**, by the same construction §3.1 already argues prevents crossing.

What colour actually defends against is the hazard §2.2 names: *this* ribbon touching *unrelated*
wiring laid nearby — another bus reusing the same eight colours, or a hand-laid run from the coil.
That is a different scenario from "did this ribbon's own lanes merge with each other," and this
gametest's straight, uncontested leg doesn't exercise it — proving the point rather than begging it,
since a scenario built to test lane-self-separation is exactly the one where colour is provably not
the thing doing the separating. A future scenario deliberately laying a same-coloured decoy line
beside a ribbon's route would be the right test for §2.2's own claim; not built here, named rather
than silently assumed covered.

**Verified by code review rather than by an automated test, and why:** `WireRibbonItem.layLeg`'s
every refusal path (`derived.isEmpty()`, `checkLanding`'s two failure cases, the per-lane
`Wires.canPlace` loop, `WireStock.spend` failing) `return`s before the first `Wires.placeAll` call —
confirmed by reading the method's control flow, not by a mutation test, because exercising it needs
a real click with a hit position inside a block face, which `WireCoilItem`'s own scenarios are
already written around not having (`layTo`'s own doc comment). The same limit applies to "wire stock
charged once instead of per lane" (the `fresh` counter's nested loop over every lane is correct by
inspection) and to "lane 0's marker colour assigned per-bus" (not applicable to the shipped design —
`LANE_COLOURS` is one `static final` array with no per-instance state to assign from). "N independent
`WireRouter.route` calls instead of offsetting lane 0" is likewise not a mutation this codebase can
express: `RibbonGeometry` never receives a `WireRouter.Space` at all, only `WirePixel`s to replay
from, so there is no obstacle-aware search inside it to swap in.
