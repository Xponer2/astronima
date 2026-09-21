# Plan — Electrical: wires you route, circuits that are solved

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–25 — rather than recalling them. This document supersedes
> the cable half of [power.md](power.md) §P7 and says exactly what it kills.

Status: **E0-E6 built, plus E11-E12 and E19.** Wire is routed, drawn, persisted and carries power;
logic lives in the wire layer as parts; the plate has a board editor. `power_cable` is retired and
there is one conductor physics. The nodal solver (the rest of E2), ampacity as a hazard (E7) and
protection are still ahead.

This replaces `Transmission.LOSS_PER_BLOCK = 0.01` — a number that document itself flags as
*"a game decision instead of a law"* — with the law. Everything else in `power.md` (watts and
joules, waste heat, the 37 W panel, the generator, the fuel cell) stands untouched and is what
this plugs into.

---

## 1. What would make this lazy, named first

Three lazy versions, because this tier can fail in three different directions:

| The lazy version | Why it is lazy |
|---|---|
| **A cable is a block with a throughput number** | every tech mod. "Tier 2 cable: 512 FE/t". The number is invented, the wire has no dimensions, no material, no temperature, and losing power is a tax rather than a consequence |
| **Redstone with extra steps** | a 0–15 signal, no conservation, decay by an arbitrary distance. Logic that teaches nothing because none of it is a circuit |
| **A wire that is a block you place** | the player builds *plumbing*, not *wiring*. Real wire is pulled through a wall and disappears; a block cannot ever be flush with anything |

**The last one is the reported complaint**, and it is already in PLAYTEST: *"power_cable это полный
куб, а не кабель, и непонятно как работает электричество."* The current cable is
`createTrivialCube`. It is not a cable — it is a cable-coloured wall.

## 2. The three things that make this an *asteroid's* electrical system

Everything below is real physics that this mod's existing simulation already has the inputs for.
None of it is invented for flavour.

### 2.1 Ampacity is set by cooling, and there is no air

A wire's current rating is not a property of the wire. It is the current at which **heat in
equals heat out**, and on Earth "heat out" is mostly convection into air. In vacuum there is no
convection: a conductor can only radiate. Same copper, same current, far hotter.

That is the same law `power.md` is built on — *"in vacuum there is no convection, which is why
the ISS's hard problem is cooling rather than power"* — applied one level down, to the wire
itself. **It costs the player nothing new to learn and inverts the decision a third time:**

| Where the run is | What the heat does | So |
|---|---|---|
| Inside a pressurised habitat | air carries it off **and it lands in the room** (v0.4's balance, already built) | high ampacity; an overloaded run is a *heater* |
| Outside, or in an evacuated chamber | radiates to a 2.7 K sky, heats nothing | **~60 % of the ampacity**; overload melts insulation instead of warming anything |

A run through your workshop and the identical run across the surface are different components.
No other mod can say that, because no other mod knows where the air is.

### 2.2 Partial pressure is when high voltage arcs — Paschen's law

Breakdown voltage is not monotonic in pressure. It falls to a **minimum near 327 V** at roughly
0.57 Pa·m and rises steeply on both sides: hard vacuum is an excellent insulator and so is a full
atmosphere, and the dangerous place is **in between**.

An airlock pumping down passes through that minimum every cycle. This is a real and famous
spacecraft problem, and this mod already simulates chamber pressure to the tenth of a kPa.

**So high-voltage equipment in a depressurising chamber arcs**, and the fix is the real one:
keep HV out of airlocks, or pot/pressurise the connector. It gates the top voltage tier behind
practice rather than behind a recipe.

### 2.3 The bus is DC, and that is accuracy rather than a shortcut

Real spacecraft power is DC — the ISS runs a 160 V DC primary bus. So this mod ships **DC only**,
with **DC-DC converters** where a tech mod would put transformers.

That is worth stating loudly because it removes an enormous amount of complexity *honestly*:
no phasors, no reactance, no power factor, no frequency. Not "we simplified AC away" — there is
no AC on a spacecraft to simplify.

## 3. The honest numbers, and the decision they create

### 3.1 The conductor ladder is the mineral ladder

The mod has **no copper and no aluminium** today. It has iron and, after carbonyl refining
(v0.55), pure nickel. That is a constraint, and it happens to produce a perfect progression
because **resistivity is a real, fixed property of each metal**:

| Conductor | ρ (Ω·m, 293 K) | R per block at 4 mm² | Where it comes from | Tier |
|---|---|---|---|---|
| **Iron** | 9.71e-8 | **0.0243 Ω** | native Fe-Ni, day one | now |
| **Nickel** | 6.99e-8 | 0.0175 Ω | carbonyl refining | v0.55 |
| **Aluminium** | 2.65e-8 | 0.0066 Ω | needs molten-salt electrolysis — power to make the thing that carries power | v0.6+ |
| **Copper** | 1.68e-8 | 0.0042 Ω | only if a Cu-sulfide mineral is added (chalcopyrite is genuine in meteorites) | open question §11 |
| **YBCO superconductor** | 0 below 92 K | **0 Ω** | ceramics + a cryocooler to hold 92 K | v0.55+ |

**Starting on iron is not a nerf, it is the rock you crashed on.** Iron is a *sixfold worse*
conductor than copper, and every tech mod hands you copper in the first hour. Here the good
conductor is something you *earn*, and the reason you want it is a number you can read off a
meter.

### 3.2 The 1-pixel wire is a 1-pixel *jacket*

A 1/16-block wire would be 6.25 cm across — a bus bar 150× the size of a real 100 A cable, with
resistance so low that no mechanic exists. So the visual and the conductor are separate, exactly
as they are in life: **the sheath is what you see, the conductor inside it is a stated gauge.**
A 4 mm² conductor inside a 6 cm conduit is an ordinary real installation.

Cross-section is a property of the wire type, and it is the second axis of the ladder: thicker
wire costs more metal and loses less.

### 3.3 The centrepiece: voltage is the decision

Twenty blocks of **iron** wire at 4 mm² (R = 0.485 Ω), delivering **250 W** — one machine:

| Bus voltage | Current | I²R loss | Lost |
|---|---|---|---|
| **12 V** | 20.8 A | **210 W** | **84 %** — the machine barely turns |
| **48 V** | 5.21 A | 13.2 W | 5.3 % |
| **160 V** | 1.56 A | 1.2 W | 0.5 % |

*(First-order sizing, at I = P/V. The solver does the real thing — the load's voltage sags by
I·R and the current follows from that, so a badly-sized run finds its own equilibrium.)*

**Same wire. Same machine. Same power. A factor of 175 in the loss.** That is Ohm's law and
P = I²R and nothing else, and it is why every transmission line on Earth is high voltage. It
makes the voltage tier a genuine engineering decision with a right answer the player can
*compute*, rather than a tier gate.

And it cuts the other way, which is what makes it a decision rather than a lesson: high voltage
needs thicker insulation, is a shock hazard, and arcs in an airlock (§2.2). Low voltage is safe
to touch and needs no converter.

### 3.4 Ampacity, computed rather than tabulated

4 mm² iron, 2.26 mm across, insulation limit 400 K, surroundings 200 K, ε = 0.8:

```
radiating surface   = π · d              = 7.09e-3 m² per metre
radiated at 400 K   = εσA(T⁴ − T∞⁴)      = 7.72 W per metre
R at 400 K          = ρ₂₀(1 + αΔT) / A   = 0.0412 Ω/m   ← hot, not cold
I²R = 7.72 W  →  I = 13.7 A                              ← vacuum
plus free convection in air (h ≈ 10 W/m²K), 21.9 W/m  →  I = 23.1 A   ← habitat
```

**Vacuum ampacity is ~59 % of air ampacity**, from first principles, using the same `SIGMA` and
the same emissivity machinery `HeatBalance` already has. And because iron's resistivity climbs
with temperature (α ≈ 0.0065/K), a wire that starts to overheat gets *more* resistive and heats
faster — real positive feedback, and the reason a fuse is not optional.

> **Corrected while building (§12).** This section first read 17.8 A and 30 A, because it priced
> the wire at its *cold* resistance. A wire sitting at its rated current is sitting at its limit
> temperature by definition, and at 400 K iron is 1.7× as resistive — so the honest ratings are
> **13.7 A and 23.1 A**, about 30 % below the first figures. `AmpacityTest` now pins them, and
> pins that the ampacity model and the wire-temperature model agree, so the meter can never
> contradict the fuse.

## 4. The architecture everything else rests on

### 4.1 A wire is not a block. This is the whole design.

The player must be able to **lay wire and then build a wall through it**, flush, with the wire
inside. That is the stated requirement and it rules out every block-based approach, including
multipart blocks: anything occupying the block-space competes with the wall.

So wires live in **per-chunk attached data** and are drawn by a custom renderer. Verified against
the actual NeoForge 26.1.2.82 sources rather than recalled (rule 2):

- `net.neoforged.neoforge.attachment.AttachmentType` exists, and its javadoc documents
  **`ChunkAccess`-exclusive behaviour** — attachments serialise with the chunk and survive the
  `ProtoChunk → LevelChunk` promotion.
- `AttachmentType.Builder` carries a **`syncHandler`**, so client sync is a supported path and
  not something to hand-roll over custom packets.
- The precedent inside this mod is `Atmosphere extends SavedData` — non-block spatial state
  already works here. Chunks are the right granularity for wires (they are local, and they must
  unload), where rooms are level-wide.

### 4.2 The storage model — **a trace on a grid, not a cable in a block**

> **This is the defining requirement of the tier, and the first build got it wrong.** Stated
> twice: *"провода можно было прокладывать попиксельно в одном блоке и дальше так как сам
> захочешь"*, and *"ты ПКМ кликаешь и у тебя гостом через pathfind вырисовывается провод, и ты
> сам строишь как хочешь цепочку."*

**A wire is a one-pixel trace on the 16×16 grid of a block face.** Not one cable per block, not
one cable per face — a *trace*, positioned to the pixel, the way a track is routed on a circuit
board or a conductor is pulled through a tray. One face can carry many parallel wires at
positions the player chose.

```
WirePixel = (BlockPos cell, Direction face, int u, int v, DyeColor colour)   // u,v in 0..15
```

**Storage is a bitmask, not a list of pixels.** A metre of trace is sixteen pixels, and a list
would make a twenty-block run three hundred entries. Instead each `(cell, face, colour)` that
carries anything holds a **16×16 bit grid — four longs, thirty-two bytes, fixed** — and the
renderer merges set bits into runs before drawing. Compact to store, cheap to sync, and
arbitrary shapes cost the same as straight ones.

Connection is **pixel adjacency**, wrapping to the neighbouring cell or face at an edge pixel via
the three cases below.

> **What is in the build today is not this.** The first pass addressed a wire as
> `(cell, face, colour)` — one trace per face, drawn down its middle — and stood colours off the
> wall in four fixed lanes (`sim/wire/WireLanes`) so that at least two could coexist. That is a
> stopgap: it gives four positions instead of two hundred and fifty-six, and it ties position to
> colour instead of to the player's choice. It is recorded here so the gap is a known debt
> rather than a thing that quietly shipped.

A wire lies **inside cell `cell`, pressed flat against its `face`** — so it is supported by the
block at `cell.relative(face)`. Consequences, all of them wanted:

- Six faces per cell can each carry wire, and several colours can share one face (a cable tray).
- **The cell itself may be solid.** Placing a block there encloses the wire; it keeps working and
  becomes invisible. That is the requirement, and it is also how a real wall is wired.
- Breaking the **supporting** block drops the wire. Breaking the *enclosing* block reveals it.
- Cap: **6 colours drawn per face**, named because it is a rendering limit rather than a law.

### 4.2b What actually happens when a player builds — every case, decided

The questions that decide whether this feels like wiring or like a puzzle toy. Each answer is
the real electrical one, because the real one is already the most interesting.

| They do | It does | Why that, and what they feel |
|---|---|---|
| **Runs a second trace out of a point that already has one** | **It is a junction.** Three traces meeting is one electrical node; current divides between the branches by conductance (Kirchhoff) | Two conductors touching *is* a splice — no junction part to craft, because reality does not need one. The trunk now carries **both** branch currents, so an undersized trunk overheats while both branches look fine. That is a real mistake with a real symptom |
| **Cuts a trace in the middle** | The run becomes **two networks**, immediately | Nothing stores a network id at all — see below |
| **Joins two runs with one pixel** | They become **one network**, immediately | Same mechanism, other direction |
| **Loops a trace back to itself** | Parallel paths: resistance **falls**, current divides | Real, and it rewards a good layout instead of punishing a redundant one |
| **Crosses two colours** | They pass. Never connected | Insulation. This is where crossings come from (§4.3) |
| **Crosses two traces of the same colour at the same pixel** | **Connected** | They are touching bare metal at that point. Same colour is the same circuit by definition |
| **Runs the same colour past itself one pixel apart** | Not connected | They are not touching. Pixel-precision is what makes this expressible |
| **Joins + and − of a source** | **Short.** Current limited only by the wire, so it goes enormous, the trace exceeds its ampacity and the insulation fails | The fuse is the answer, and this is why a fuse is not optional |
| **Breaks the block a trace is stapled to** | That trace drops as items | It had nothing left to hang on |
| **Builds a wall through a trace** | Nothing happens to it | It was never fastened to that cell — it just lies inside it (§4.1) |
| **Breaks the wall they buried it in** | The trace is revealed, untouched | Same reason |

### 4.2c How it looks, and why each of those is the realistic answer

Four rules, all of them fixes for things play found. Each is the way real cable behaves, which is
why none of them needed inventing.

| Rule | Instead of | Because |
|---|---|---|
| **Traces lie flat on their surface** | standing each colour off the wall by a fixed amount | a trace held clear of the floor stayed clear when it turned a corner, so it hung in the air off the lip of the step. Height must be earned per pixel, not assigned per colour |
| **A crossing is a bridge** | one colour permanently above another | where two traces want one pixel, the higher-numbered colour climbs three pixels, crosses, and comes back down — a flyover with approaches. Everywhere else both are flat. This is what a real tray does and it is the only version that survives a corner |
| **Routing needs a free cell** | routing through anything | you cannot pull a cable through rock. Threading a run under a placed block was the pathfinder ignoring the world. **Burial still works**: laying needs a free cell, and a wall built over a laid run leaves it where it is — plaster over a cable, don't thread one through stone |
| **Loose ends are marked** | nothing | break a run's support and it comes down; the survivor's new end is one pixel wide somewhere in a wall. While the coil is held, every joinable end of that colour nearby is lit amber, so reconnecting is a glance rather than a search |

**Which trace bridges is decided by insulation colour**, lowest keeps the floor. Not by which was
laid first, and not by iteration order — otherwise the same crossing could look different to two
players, or to one player across a relog (rule 19).

**And the circuit under the crosshair lights up.** *Is this one circuit or two* is the question a
player asks constantly once they have more than one run, and wire is one pixel thick with
repeating colours: a run cut three rooms away looks continuous, and a run spliced out of sight
looks like two. Pointing at any trace draws its whole connected network bright, so a break shows
up as the glow simply stopping — which is also exactly the place to go and look.

**Network identity is derived, never stored — and that is a direct application of rule 16.** The
tempting design is to give each network an id and update it on change; that is exactly the shape
that gave two rooms one `RoomState`, because *cutting* one network has to name two things and
the leftover keeps answering to the old name. So there is no id: a network is whatever a flood
fill finds from a given pixel, recomputed when asked and cached only until the wire layer
changes. A split cannot go wrong because there is nothing to go wrong.

**Cost of that, stated:** every query walks the run. Runs are short (a base-spanning bus is a few
hundred pixels), the walk is bounded, and the alternative is a class of bug this project has
already paid for once.

### 4.3 Connection geometry — the fiddly part, and it is pure maths

Two slots of the same colour connect when they are:

1. **Straight** — same face, adjacent cells.
2. **Inside corner** — same cell, two perpendicular faces.
3. **Outside corner** — wrapping the edge of a support block.

This is a function of two `(cell, face)` pairs and nothing else, so it is **MC-free and lives in
`sim/wire/`** where it can be exhaustively unit-tested — all 6×6 face pairs × the neighbour
offsets, which is a small enough space to test *completely* rather than by sampling.

Colour does the bridging for free: different colours cross without connecting, because insulated
conductors in a tray do not connect. Same-colour crossings need an explicit **jumper** part.
**Bare wire** is cheaper, connects to anything it touches, and is a shock and short hazard — a
real trade, not a tier.

### 4.4 The risks, named now rather than discovered later

This is where wire mods go to die, and each risk maps onto a rule this project already learned
the hard way:

| Risk | Why it bites | The rule it is |
|---|---|---|
| **A network spanning an unloaded chunk** | half the circuit is not in memory. Silently delivering power across it is a lie; silently delivering none is a "my base stopped working" bug | rule 18 — the error path must be loudest. The network must *stall and say* `SEGMENT UNLOADED` |
| **Network identity across merge/split** | cut a run in two and both halves may claim the old id — the exact `RoomState` bug, in a new costume | rule 16 — taking an id means taking the thing |
| **Node ordering from a `HashSet`** | which node is the reference node decides nothing physically, but an unstable order makes a solve non-reproducible between sessions | rule 19 — assert the order is *sorted*, and never test by repeating inside one JVM |
| **Solve cost** | a naive nodal solve every tick over every wire | §5.3 |
| **N places to touch per component type** | a new component needs a part, a model, a solver case, a JEI page, a lang key | rule 20 — publish the set once and iterate it |

## 5. The circuit model

### 5.1 It is solved, not simulated by handwave

`sim/circuit/`, Minecraft-free (rule 1). **Modified Nodal Analysis**: build the conductance
matrix G and the source vector i, solve `G·v = i` for node voltages, then recover every branch
current. This is what SPICE does and what a circuit *is*.

What that buys, all emergent rather than coded:

- Parallel runs share current **by conductance** — two wires carry more than one, correctly.
- A short circuit really shorts: near-zero resistance, enormous current, and the fuse is what
  saves you.
- Voltage sags under load, and a machine at the end of a long thin run **undervolts** and slows.
- Adding a second generator to a bus does the right thing without a rule saying so.

### 5.2 Non-linear parts are piecewise-linear, and that is a named simplification

Real diodes and transistors need Newton-Raphson. This ships **piecewise-linear** models instead:
a diode is an ideal switch plus a fixed forward drop; a transistor and a relay are
voltage-controlled switches with an on-resistance. One extra solve pass per switching change,
no iteration to convergence.

**Named because it is the one place the physics is approximated** (§9). It is exact for
switching, which is what logic uses it for, and wrong for analogue amplification, which nothing
in this design does.

### 5.3 Performance: reduce first, then solve

The saving grace is that **a straight run of wire is one resistor.** Before solving:

1. Collapse series chains — a 40-block run becomes a single R, not 40 nodes.
2. Collapse parallel duplicates.
3. Solve the reduced graph (typically well under 50 nodes even for a big base).
4. **Redistribute** the loss back along the real segments in proportion to each one's
   resistance — so the heat lands where the wire actually is (which `PowerRun` already does, and
   is the point of §2.1).

This is exact, not an approximation. On top of it: solve only when dirty (topology or load
changed), cap the node count with a stated limit and a legible diagnostic, and never solve a
network with no source and no draw.

## 6. Decomposition

Sized so each slice ends somewhere playable, per PLAN's prime rule. **E0–E8 is the core and
ships together** — earlier than E8 there is a hazard with no instrument, which rule 7 forbids.

```
E0  Spike: storage + render      prove a wire can exist, persist, sync and draw. De-risks all of it
E1  Wire geometry                sim/wire: slots, the three connection cases, exhaustively tested
E2  Circuit model                sim/circuit: R = ρL/A, MNA, series/parallel reduction
E3  Storage & renderer           chunk attachment, the 1px draw, blocks placeable through wire
E4  The routing tool             the spool: anchor, A* preview with live numbers, authoritative commit
E5  Ports & migration            machines get ports; power_cable converts; nobody's base breaks
E6  I²R into the thermal sim     the loss lands where the wire is, per segment
E7  Ampacity & wire temperature  §2.1 — the asteroid twist, and the first hazard
E8  The multimeter               V, I, P, R, T under the crosshair — the rule-7 instrument
--- core ends here ---
E9  Voltage tiers & DC-DC        §3.3 made playable
E10 Protection                   fuse, breaker, short circuit, insulation melt
E11 Passives                     resistor, capacitor (RC timing is a *real* timer), diode
E12 Relay logic                  electromechanical — full logic at the iron tier
E13 Sensors                      thermocouple, pressure, photodiode → a voltage
E14 Overhead lines               catenary spans for the solar farm; micrometeorite damage
E15 Vacuum tubes                 thermionic valves — you are standing in the vacuum
E16 Arcing                       §2.2, the airlock hazard
E17 Superconductors              cryocooled, zero loss, quench
E18 Transistors                  gated behind v0.7 semiconductors — see §7
```

### E0 · The spike *(first, and it may change everything below)*

| | |
|---|---|
| **Does what** | One hard-coded wire in one chunk: saved, reloaded, synced, drawn, and a block placed through it |
| **Player does what** | Nothing — this is de-risking |
| **Player sees what** | A 1px line on a face that survives a relog |
| **Fails how** | If chunk attachments cannot sync or cannot survive promotion, §4.1 is wrong and the fallback is level `SavedData` like `Atmosphere` |
| **Proven how** | Manual `runClient` plus a save/load fixture — and **if this slice fails, the plan changes before code is written rather than after** |

### E1 · Wire geometry

| | |
|---|---|
| **Does what** | `(cell, face, colour)` slots and the three connection cases of §4.3 |
| **Player sees what** | Through E3 |
| **Fails how** | A corner that connects when it should not — two circuits silently become one, which is the worst possible failure because everything still *works*, just wrongly |
| **Proven how** | MC-free unit tests over the **complete** 6×6 face-pair space; connection must be symmetric and colour-respecting |

### E2 · The circuit model

| | |
|---|---|
| **Does what** | Resistance from ρ, length and area; MNA solve; series/parallel reduction; loss per segment |
| **Fails how** | Energy that is neither delivered nor accounted as heat has vanished — the failure `Transmission.lostAsHeat` was written to prevent |
| **Proven how** | Conservation (in = delivered + heat) on every topology; a known two-resistor divider solved by hand; the §3.3 table reproduced exactly |

### E3 · Storage and rendering

| | |
|---|---|
| **Does what** | Per-chunk wire data, the renderer, and block placement that ignores wire |
| **Player does what** | Lays wire, then builds a wall through it |
| **Player sees what** | A 1px coloured line hugging the surface; nothing once enclosed |
| **Fails how** | Wire orphaned when its *support* is broken, or duplicated across a chunk border |
| **Proven how** | Save/load fixture; break-the-support scenario; a run laid deliberately across a chunk boundary |

### E4 · The routing tool — **the verb the whole tier is for**

Not a convenience over placing segments. **This is how wire is laid**, and placing segments one
at a time is the thing it replaces.

| | |
|---|---|
| **Does what** | Anchor a trace, then A* across the pixel grid of §4.2 to wherever the player is pointing — over surfaces, around corners, between cells |
| **Player does what** | RMB to anchor → move → **a translucent ghost of the trace draws itself live** → RMB again to pin that leg and keep going → the chain is built by them, one leg at a time. Sneak-RMB cancels; sneak-RMB a laid trace pulls it up and returns the metal |
| **Player sees what** | The ghost, at pixel resolution, **with its numbers live**: length, resistance, loss at the current bus voltage, metal cost — the decision of §3.3 taken *before* committing rather than discovered after |
| **Fails how** | No route (say so, and which obstacle); not enough wire; a pixel already taken by another trace; a client path the server would not have chosen |
| **Proven how** | `RouteFinder` is MC-free and unit-tested over the pixel graph; the server re-runs **the same** finder and never trusts the client's path (rule 13) |

**The pathfinder proposes; the player disposes.** A route that simply went where it liked would
be automation, and the point is that the player builds the chain. So the ghost is a suggestion
steered by where they point and pinned leg by leg — the same relationship the SCAN button has to
commissioning (rule 17): a proposal, never a silent decision.

### E5 · Ports and retirement

| | |
|---|---|
| **Does what** | A machine exposes a port on named faces; `power_cable` stops being something you can make, and there is one conductor physics instead of two |
| **Player does what** | Nothing to an existing base unless they want to. A legacy cable keeps conducting; mining one hands back the metal, and they route real wire with it |
| **Player sees what** | The cable is gone from the parts list and from JEI; its page says what to do instead. A run's loss now follows the same ρL/A the coil's own panel quotes before it is laid |
| **Fails how** | Somebody's working base stops working — the thing `power.md` §7 was careful to avoid |
| **Proven how** | A scenario with a machine on a legacy cable run that still runs after the change, and one that the loss follows the conductor law rather than a flat percentage |

> **The plan said "convert", and that is now forbidden by this tier's own rules.** The line above
> originally read *"existing `power_cable` blocks convert to wire"*, written before rule 17 and
> before E4. Both refuse it outright:
>
> - **Rule 17** — *the player wires it up; we validate it. Auto-resolution is the game guessing at
>   intent, and every guess has a shape of build it refuses.*
> - **E4** — *a route that simply went where it liked would be automation, and the point is that
>   the player builds the chain.*
>
> Auto-routing somebody's base is exactly both, and it has a second problem that settles it: **a
> trace needs a support block and a cable block does not.** A cable strung through open air has
> nothing to fasten to, so any automatic conversion either deletes those runs or invents a route
> the player never chose. Retiring the cable leaves the decision where rule 17 puts it.
>
> **And it kills the flat percentage.** This document opens by promising to replace
> `Transmission.LOSS_PER_BLOCK = 0.01` — *"a number that document itself flags as a game decision
> instead of a law"* — with the law. The traces have used {@code Delivery} since E2/E6; the cable
> path was the last thing still asking for a percentage, so retiring it is also what finally makes
> that sentence true.

### E6/E7/E8 · Heat, ampacity, and the instrument

Together, because they are one mechanic: the loss becomes heat (E6), the heat sets the wire's
temperature and therefore its limit (E7), and the player can *see* all of it (E8). Shipping E7
without E8 would be a hazard with no instrument — rule 7 forbids it outright.

| | |
|---|---|
| **Player sees what** | The multimeter panel under the crosshair — V, I, P, R and wire temperature; an overheating run glowing dull red, which is real black-body and not a UI convention |
| **Fails how** | An overloaded run inside a habitat cooks the room; outside it melts its own insulation and shorts |
| **Proven how** | Same run, same current, sealed room vs vacuum → different wire temperature, and the room's own trend arrow moves in one case only |

*(E9–E18 get their own six-row tables when their slice is planned, per rule 10. They are listed
here so the shape of the tier is visible, not because they are designed yet.)*

## 7. Progression: the logic ladder is a real history lesson

The mod has no semiconductors until the v0.7 cleanroom, and **transistors must not arrive
early** or that tier's payoff is stolen. Fortunately the real history is better than a shortcut:

| Step | Real | Costs | Available |
|---|---|---|---|
| **Relay** | electromechanical. The Harvard Mark II was built from these | coil power *continuously*, slow (ms), audible, wears out | iron tier — **now** |
| **Vacuum tube** | thermionic emission. **You are standing in a vacuum** — the one component an asteroid makes easier | a heated cathode: hot and power-hungry | mid tier |
| **Transistor** | semiconductor junction | almost nothing, and that is the point | **v0.7, gated** |

Three genuinely different verbs with different power, heat, speed and failure modes — not one
component with three stat lines (rule 8).

And **capacitors give real timers**: τ = RC. A player who wants a two-second delay picks a
resistor and a capacitor and computes it, instead of typing 40 into a delay block. That is this
mod's entire philosophy in one component.

## 8. What the player actually sees (rule 9, §0.5.0)

- **The multimeter** — point at any wire or terminal: V, I, P, R, T. This is what a real
  electrician holds, and it reuses the existing under-crosshair panel (`BlockReadings`).
- **The distribution panel** — a block whose screen draws the network as a schematic, with the
  existing `Schematic` widget kit (§0.5.1). Sources, loads, the worst run, what is stalling.
- **The wire itself** — colour is identity, and temperature is a real glow. No arbitrary
  "powered" lighting.
- **The routing preview** — numbers *before* the commitment, which is the difference between an
  instrument and a receipt.

## 9. Deliberate simplifications, named

- **DC only.** Not a simplification — §2.3 — but stated so nobody "adds AC later" without
  realising it would be adding a fiction.
- **Piecewise-linear switching** (§5.2). Exact for logic, wrong for analogue gain, which nothing
  here does.
- **No inductance.** Real, and it would give inductive kick and arcing on contact break — genuinely
  interesting, and out of scope until relays exist to suffer from it.
- **Resistivity is temperature-dependent; permittivity and skin effect are not modelled.** Skin
  effect is an AC phenomenon and there is no AC.
- **Six colours drawn per face**, a rendering limit, not a law.
- **The 1px jacket is not the conductor** (§3.2), stated rather than fudged.

## 10. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | one wire; a straight run; a branch; two parallel runs; a loop; a short; a network with a source and no draw; with a draw and no source; a run crossing a chunk border; a run into an unloaded chunk; colours crossing without touching; a jumper making them touch |
| **Player behaviours** | routes wire and builds a wall through it; breaks the supporting block; breaks the enclosing block; runs 12 V forty blocks and wonders why the machine crawls; raises the voltage instead of thickening the wire; loops a run back on itself; shorts a bus with bare wire; lays a run through a cold corridor on purpose |
| **World events** | chunk unload mid-run; save/load with a live circuit; the support broken while current flows; a machine removed from the end of a run; two networks merged by one new segment; one network cut into two |
| **Expected** | joules in = joules delivered + joules as heat, always; the heat lands on the segments that produced it; an unloaded segment stalls the network *and says so*; a cut network becomes two networks with two identities and neither keeps the old one; the §3.3 loss table reproduces exactly |

**The row that matters most:** *in = delivered + heat, on every topology.* If that does not hold,
this is a throughput number with SI labels on it — the first lazy version of §1.

**The second:** *the same 250 W at 12 V and at 160 V differ by 175× in loss.* That is the whole
engineering decision; if the solver does not reproduce it, the tier has no content.

**The third:** *a run that crosses into an unloaded chunk stalls loudly.* Rule 18 — the moment
the machine knows least is the moment it must say most.

**Mutations planned** (rule 12 — a test never seen failing is unverified):

| Mutation | Must go red |
|---|---|
| `shedAlong` becomes a no-op | conservation test — *and note `PowerWiringTest` was written because exactly this mutation once produced no failure anywhere* |
| Resistance ignores length | the §3.3 table test |
| Resistance ignores material | the conductor-ladder test |
| Vacuum and air ampacity are the same | the sealed-vs-vacuum wire temperature scenario |
| Corner connection returns true for any face pair | the exhaustive geometry test |
| Colours are ignored when connecting | the crossing-without-touching scenario |
| A split network keeps one id for both halves | the identity test (rule 16) |
| Node ordering comes from a `HashSet` | the sorted-order assertion — **and it must be asserted as a property, never by repeating the solve in one JVM** (rule 19's third lesson) |
| An unloaded segment is treated as zero resistance | the stall scenario |

**Deliberately not covered, and where the assertion goes instead (rule 14):** the renderer draws
nothing any gate can see (rule 4), so the 1px appearance, the route preview and the temperature
glow are owed to `runClient` and go in PLAYTEST. What *is* mechanised is that every drawn thing
has a value behind it and every value has a consumer — the `IndicatorWiringTest` shape, extended
to electrical readings.

## 11. Decisions taken (audit answered)

| Question | Decision |
|---|---|
| **Copper, or stop at aluminium?** | **More metals.** The conductor ladder is a real progression and a richer one is better. Every material carries its **chemical composition** (`sim/chem`), so tags and the future chemistry tier fall out of it rather than being bolted on. Some metals are found; some are *made* — alloys now, and eventually the nuclear tier |
| **How much logic?** | **The full ladder.** This mod turns the player into someone who knows physics and chemistry; the audience arrives from GregTech, where real knowledge already matters — and where the chemistry is simplified. Here it is not, so give them the whole board to play on |
| **Component form** | **Face-mounted parts**, in the same layer as the wire. One storage, one renderer, and the whole circuit can be buried in a wall |

**And a standing instruction that shapes everything below:** the player should not have to read
this document. Terminology and arithmetic belong in **JEI** and, later, the tablet — the plan is
for the builder, the game teaches itself.

## 12. What building it changed

**E-chem slice, first pass — the ore chain was never checked against its own chemistry.**
`Mineral` has always carried a real formula *and* a hand-typed metal fraction, which are the same
fact stated twice: magnetite is 72 % iron **because** it is Fe₃O₄. Typed separately they were
free to disagree, and nothing in the build could see it. `Formula` parses them now and
`FormulaTest` holds all four metal ores to their own stoichiometry. All four already agreed —
this bought a guard rather than a bug fix, which is the point of writing it before the chemistry
tier starts adding rows.

**Two minerals genuinely cannot be checked, and are named rather than skipped** (rule 14):
kamacite's `(Fe,Ni)` is an alloy whose 0.93 is a composition ratio the notation does not carry,
and tholin's `kerogen` is not a formula at all — `FormulaTest` asserts it stays unparseable, so
nobody can quietly invent one.

**The ampacity figures were 30 % optimistic** — see the correction box in §3.4. Found by making
the model and the meter share one physics rather than two.

**Rule 13 fired exactly as designed.** Five new `sim/` models with no consumer failed
`./gradlew build` immediately. The honest first consumer is the debug command (§13), not a
block — a block would have meant shipping half a tier to satisfy a guard.

### E3 came back from play with three faults, and the first is rule 16 again

> *"провода заменяют друг друга, не смог проверить пересекаются они потому что провод тупо
> заменился... ещё есть баг, есть пиксель и их там сразу два, когда соединяешь провода они
> клипаются друг в друга"*

**1. A slot's address left out the colour — and that is rule 16 wearing new clothes.** §4.2 of
this document says a face carries several colours; the code addressed a wire by cell-and-face
alone, so laying a second colour *replaced* the first. **One name was covering two things**,
which is exactly what rule 16 is about, and the symptom was the same shape as the shared
`RoomState`: not a crash, just two distinct things quietly collapsing into one. It cost the tier
its headline mechanic — crossings could not be tested at all, because they could not exist.

The check rule 16 prescribes would have caught it before any code: *for any identity rule, ask
what happens to the part left over.* Here the leftover was the colour.

**2. Wires on one surface need somewhere to be.** Fixing (1) alone would have stacked two colours
in the same place. `sim/wire/WireLanes` stands each colour off the wall by its own step, so a
bundle reads as a bundle and a crossing genuinely passes over rather than through — the
in-plane alternative cannot work, because two perpendicular runs meet at a point however far
sideways they are nudged.

**3. The hub and its arms occupied the same space.** Arms started at the cell's centre, which is
*inside* the hub, so every junction carried two surfaces in one place and flickered. Geometry
that overlaps geometry is z-fighting by construction — no render-order tuning fixes it, the
boxes have to not share space. Arms now start at the hub's face.

**Still owed, and named rather than quietly dropped:** *"на одном блоке нужна возможность ставить
провода как хочешь, крутить как хочешь"*. Several wires per surface now works; choosing each
one's path by hand is the routing tool (E4), where the player drags a route and the shape follows
their choice instead of being inferred from neighbours.

## 13. How to test what exists now

**E0, E1 and E3 are built: wire exists in the world, connects, persists and draws.** The coil
item and the A* routing tool (E4) are not — wire is laid with a command until the item can ship
with an honest recipe and a JEI page.

### Laying wire

```
/astronima wire place <metal> <colour>
```
Lays a segment on the block face you are looking at. `/astronima wire remove` pulls it out,
and `/astronima wire net` reports what the run you are looking at actually joins up.

**The four things worth checking, in order:**

1. **It draws.** Lay wire along a floor and up a wall — the run should turn the corner as one
   continuous line. Each segment draws a hub plus an arm toward every neighbour it is *really*
   joined to, so a run that failed to connect shows an arm stopping in mid-air.
2. **Blocks go through it.** Lay a run, then build a wall in the same cells. The wire vanishes
   inside the wall and `/astronima wire net` still reports the whole run. **This is the design's
   central promise** (§4.1) and the reason none of it is a block.
3. **Colour is a circuit.** Cross a white run and a red run over the same surface. They must draw
   through each other and report as **two separate networks** — that is where crossings come from
   and why no bridge part is needed for the ordinary case (§4.3).
4. **It survives.** Relog. The wire must still be there and still be one network.

### The physics

The rest is the ladder and the arithmetic:

```
/astronima wire
```
prints the conductor ladder: every metal with its formula, its resistance per block at 4 mm²,
and what it can carry **in vacuum and in air side by side**.

```
/astronima wire iron 4 20 48 250
```
sizes a real run — `<metal> <mm²> <blocks> <volts> <watts>` — and reports resistance, current,
loss in watts and per cent, voltage drop, the temperature the wire settles at in vacuum and in
air, and its rating in both. Try the same run at `12`, `48` and `160` volts: the loss goes
**210 W → 13 W → 1.2 W**, which is §3.3 in your own hands.

`./gradlew test` — 47 new unit tests across `sim/chem`, `sim/circuit` and `sim/wire`.

### E2/E6 — the runs carry

Power now goes **down a trace the player routed**, and what arrives is decided by every choice
made while laying it. Resistance is {@code ρL/A} over the run's true length — sixteen pixels to
the metre — using the *worst* metal anywhere on it. The loss is I²R at the 48 V bus and it is
deposited **along the wire, room by room**, so a lossy run warms the corridor it passes through
rather than either end.

**How a wire meets a machine:** it is fastened to it. No connector, no facing, no commissioning —
run the trace onto the block and it is wired, because a conductor bolted to a terminal *is* the
connection. A consequence worth knowing: wiring laid across the front of a machine is wired to
that machine, which is true of real installations too.

**A machine asks for what it needs before the run takes its share**, so one at the end of a long
thin run is starved rather than quietly having the loss forgiven. That is the whole reason the
metal and the route are decisions.

**Found while wiring it:** `PowerConnectable` is implemented by *blocks*, and the first draft
asked the *block entity*. It compiled, ran, and found zero terminals — a circuit with nothing on
it is indistinguishable from a circuit that simply has nothing on it, so the feature would have
done nothing at all with no error anywhere.

### E11-E12 — control wiring, and the wire loop closed

**Signals are contacts, not levels.** A source either drives the line it is fastened to or it does
not — which is what a sensor, a switch and a relay contact physically are. Nothing needs a 0-15
number or a rule about signal decay: a conductor does not weaken what it carries, and a long run
already costs voltage through I²R.

**A line is live when any source on it is driving**, which is what parallel contacts do. So two
sensors on one wire are an OR and need no part; a switch that must gate something else goes on
its own colour. The structure lives in the wiring, exactly as relay logic really was built,
rather than in a bag of gate blocks.

| Part | What it is |
|---|---|
| **Presence mat** | closes while somebody stands on the block above it. Watches one cell, so its footprint is visible rather than learned by experiment |
| **Control switch** | a hand switch; closed means its circuit is live |
| **Airlock** | a live control wire presses Cycle, **edge-triggered** — a held signal means "go" once, as a finger on the button does. The direction is not wired: the sequence already knows it from its phase, and making the player run two wires to tell a machine something it can see would be ceremony |

**Wire costs metal now**, and a metal with no item yet cannot be laid — which turns the conductor
ladder from a menu into a progression with no extra rule. **Cutters** take it back: right-click
cuts the whole circuit, sneak cuts one surface, and the refund rounds down because remelting an
offcut does not come out even in life either.

**Terminals are drawn.** A pixel fastened to something electrical renders fat and in bare brass,
so whether a run actually *reached* the machine is visible instead of inferred.

**The goggles are the instrument.** A trace has no block to put a gauge on and one pixel cannot
carry a dial, so the meter goes on the engineer — which is where a real one lives. Worn, they name
the metal, the circuit's true length and resistance, the current at the bus and what fraction of a
machine's draw the run would waste.

**A sensor watched a direction in the first draft**, set by the face it was placed against. That
is a cube with an invisible facing, which rule 9 exists to refuse: the player could only learn its
behaviour by experiment. It watches the cell above it and is a mat.

### E11-E12 rebuilt on terminals — the fix for "it is a toy"

The first control pass let a wire connect to a block by touching it anywhere, and a switch was
operated by right-clicking it with no electrical relationship to any wire at all. **There was
nothing to connect, so there was nothing to get right** — and a system an engineer cannot get
wrong is a construction toy.

**Every wired block now publishes typed terminals with positions.** A run must land on the stud.

| Stud | Colour | Means |
|---|---|---|
| **POWER** | brass | watts, both ways — a DC bus really is bidirectional |
| **SIGNAL_IN** | blue | listens |
| **SIGNAL_OUT** | amber | drives |

They are **drawn whether or not a wire is on them**, which is the half that was missing: a
terminal you can see is one you can aim at, and one you can fail to hit and notice. Two amber
studs joined by one line is visibly an argument between two outputs.

**Logic is components, because in a real circuit it is components.** Parallel contacts on one
line give an OR for free — that is what wire does — and everything else is a part: AND, OR, XOR,
NAND, NOR, NOT, each with two inputs on its flanks and its output ahead, so a gate reads like a
signal-flow diagram from above and can be wired backwards.

**Gates read gates**, so a ring of them is mutual recursion. A depth cap answers "not driven"
past sixteen stages rather than crashing — which is also what a real chain does: past some number
of stages the signal has not arrived yet. And gates reschedule their own tick, because **the wire
layer is not blocks**: rewiring a trace changes no blockstate and notifies nothing.

**The meter snaps.** A one-pixel target is not hittable by aim; the goggles search outward from
the crosshair and take the nearest trace, which is what a probe tip does — you touch near the
conductor, not on one atom of it. What it settles on is what lights up, so the circuit shown and
the circuit measured are the same one.

### Machines became wirable, not merely powerable

Power alone made every machine a **dead end for control**: you could feed it and nothing else.
Each now carries a terminal strip on every side — **blue in, brass power, amber out**, always in
that order, so the strip reads the same on every machine in the game.

| Stud | Does |
|---|---|
| **blue — enable** | bare, the machine runs as it always did; **wired**, it runs only while that line is live |
| **brass — power** | as before |
| **amber — status** | drives while the machine is actually turning |

**The unwired case running is the whole design of the enable.** A machine that stopped the moment
the feature shipped would have broken every base in the world for something nobody had opted
into. Wiring the blue stud is *taking charge* of the machine; leaving it bare changed nothing.

**"Working", not "done".** Working is a state a machine *has*; a one-shot finished pulse would
need somewhere to remember it had fired. Idle is this signal through a NOT gate — which is what
the NOT gate is for.

Sources report too: a cell drives while it holds any charge (invert it for a flat-battery alarm),
an array while the sun is on it, and the airlock while a cycle is running — the one fact a lamp,
a second lock or an inhibited pump all want to interlock on.

**And a performance bug of my own making, fixed:** the stud renderer walked a 24-block cube —
117 649 blockstates — *every frame*. At sixty frames a second that is seven million lookups a
second to draw a handful of studs. It is now a 12-block cube rebuilt on a half-second timer:
three orders of magnitude less work for a picture that does not change between frames.

### The usability pass — an honest audit answered

Reported plainly: *"всё слишком трудно и сломано, непонятно подключено ли точно к блоку... вроде
всё подключил как надо, а оно всё равно не работает."* Every one of those is the same fault
wearing different clothes — **the system had no way to show the player where they had gone
wrong** — and that is a design failure, not a player one.

| Was | Now | Why it was broken |
|---|---|---|
| Aim at an exact pixel | **Snapping** — `WireAim` takes the nearest terminal, then the nearest wire | A face is 16 px across; at three metres one pixel is a fifth of a degree. That is ten times finer aim than the game asks anywhere else |
| Machines opened their menu instead of taking wire | **A wiring tool wins over the block** | Vanilla gives the block first refusal when not sneaking, so the blocks you most want to wire were the ones you could not |
| Cutters often "found nothing" | Same snapping, biased toward conductor | It was the aiming problem again, and it read as a broken tool |
| A wire looked the same live or dead | **Charge marches along live circuits** | Every failure had one symptom — nothing happens. Now you follow the pips and *the place they stop is the fault* |
| No way to inspect a connection | **Goggles list every terminal**: kind, wired or not, driving or not | "I wired it correctly and it does not work" was unanswerable because nothing could be asked |
| No way to test logic safely | **Control button** — press, it drives for ¾ s, springs back | Building logic you cannot try until it is load-bearing is how a wiring mistake becomes indistinguishable from a broken machine |

**One constraint fell out of the animation and it is worth keeping:** the client cannot call
`SignalSource` — it has no server level — so every output must also answer `SignalView` from its
own synced blockstate. Which means **a source whose output cannot be read off its own block
cannot be drawn, and if it cannot be drawn it should not exist.** The presence mat gained a lit
state it did not strictly need for exactly that reason, and `BlockStateVisibilityTest` then
insisted it look different — rule 9, enforced by a gate I had forgotten was there.

**Still owed, and named:** the user asked for logic as **small boards mounted in the wire layer**
rather than full blocks, sized like the wire. That was the agreed answer in §11 ("component form:
face-mounted") and I built blocks instead because the registration cost was lower. It is the
right shape and it is not done — it is a migration of the gates, the switch and the button into
the `WireTrace` layer, and it should be its own pass.

### Solid logic: named terminals, fault lines, and the atmosphere on a wire

**Terminals are named now**, and that is not decoration: a machine with two amber studs and no
labels is a machine whose outputs can only be told apart by experiment. The goggles print the
name beside each stud, and JEI carries the same list.

**Machines gained a second output.** The strip is now four studs:

| Stud | Row | Says |
|---|---|---|
| `enable` (blue) | middle | bare, the machine runs; wired, it runs while the line is live |
| `power` (brass) | middle | watts |
| `working` (amber) | middle | it is turning |
| `held` (amber) | lower | it is stopped for a reason a person has to fix |

Folding *held* into *not working* would tell a base that a finished machine and a jammed one are
the same event. They are not — one wants patience, the other wants somebody to walk over.

**And the atmosphere reached a wire at last.** The control set had a mat, a switch and a button —
three ways of saying *a person did something* — and nothing about the environment those people
are trying to survive in. That is backwards for this mod, whose entire simulation underneath is
pressure, oxygen and temperature.

| Alarm | Drives while |
|---|---|
| **Vacuum** | the room is below 30 kPa — an airlock chamber can now say for itself that it is at vacuum |
| **Oxygen** | ppO₂ is below the 16 kPa breathing floor — the one that kills quietly, because a room can be at full pressure and unbreathable |
| **Frost** | the room is below −10 °C |

**All three drive on the hazard, never on the good state.** An alarm silent when it is happy is
what every real panel does; a row of them into one OR gate is a master alarm with no inversions
anywhere; and the good state is one NOT gate away for the cases that want it.

**A sensor in no room at all reads as alarmed** for vacuum and starving — because that is what it
is. Going quiet when its room stops existing would be worse than never having worked.

**Removed:** wire no longer fattens where it lands on a machine. That was the right idea in the
wrong place — `TerminalRenderer` draws every stud whether or not anything is on it, so the fat
pixel was a second answer to a question already answered, and it made a wired machine look like
it had a swelling.

### The tier finally has scenarios, and they found two real faults

The control tier shipped with unit tests on its geometry and its truth tables and **not one
assertion that a signal ever crossed a wire**. So when play reported *"попробовал аирлок со
свитчом и AND, не сработало"* there was no way to tell whose fault it was. Four scenarios now
lay real wire with the real router onto real terminals and ask a real gate what it is putting
out.

They failed three times before they passed, and each failure was worth having:

**1. Two blocks flush together leave nowhere for wire.** The first layout put the switch and the
gate side by side; their facing terminals then want wire in cells that are solid. That is the
rule working correctly and the test being wrong — but it is also the likeliest explanation of the
original report, and it is now impossible to ship a layout that assumes otherwise without a red
test.

**2. A NOT gate had two input studs and read only one.** Both blue, both connectable, and the
wrong one failed silently — caught by this scenario on its own author's first attempt. Fixed
properly rather than in the test: **a single-input gate now has one input, on its back**, so an
inverter reads as a signal passing straight through. And `output()` now reads the block's *own
published terminals* instead of rebuilding where it thinks they are — two places deciding that
is two chances to disagree, with the symptom being a gate that ignores a stud it is visibly
wired to.

**3. A scenario asserted something false.** It assumed a switch "drives white". It does not — a
source drives whatever colour is landed on its stud. What colour separates is *circuits*, so the
honest test is two runs of different colours that physically meet and still do not conduct.

### E19 — the plate: a whole schematic in a box you can hold

**Agreed shape, and the reason it is worth building.** Anything a plate does can already be built
from separate gates and wire, and for a player's first circuit it should be — that is how they
learn what a gate does. What the plate adds is what an engineer does *next*: having worked a piece
of logic out once, stop rebuilding it. An airlock interlock is four gates and eight runs the first
time and one component every time after. That is what integration actually is, and it is why real
electronics has chips — not because discrete logic stopped working.

**The circuit model is built and tested** (`sim/logic/Circuit`): four external inputs, four
outputs, up to eight gates, each reading the plate's inputs or an *earlier* gate.

**Strictly feed-forward, and that is a decision with a stated cost.** A node may only look
backwards, so a circuit cannot loop, evaluation is one pass in declaration order, and there is no
recursion guard, no propagation delay and no oscillation to reason about. The price is real:
**no latches, no memory, no flip-flops.** Memory needs a loop, a loop needs timing, and timing is
a whole mechanic rather than a detail — it belongs to a part built for it rather than smuggled in
here where it would work by accident and be impossible to explain.

**Refused at construction, not at evaluation.** A plate that could be authored, saved and placed
before turning out to be nonsense would fail out in the world, where there is nothing to look at.

**And removing a gate leaves its readers dangling** rather than silently re-pointing them at
whatever moved into the slot — that is how an edit becomes a different circuit without the player
touching it, and with no way to see that it had.

**Still to build on top of it:** the editor screen, the plate as a part of the wire layer rather
than a block, and its terminals. The remaining wire-layer migration is unchanged and is the next
piece of work.

### Laying wire got easier

- **The end in your hand is drawn** — green, and always. Before, the only sign a run was in
  progress was the ghost, which vanishes whenever you look somewhere it cannot route to, so a
  player who turned around could not tell whether they were still holding anything.
- **The leg's cost is shown before you pay it** — metres, metal, and rods needed against rods
  carried, computed by running the same router the click will run. A route that goes the long way
  round an obstacle costs what it actually costs. Finding out you were three rods short *after*
  clicking is what makes a tool feel hostile.
- Shown **without the goggles**, deliberately: this is the tool talking about itself, not an
  instrument reading the world.

### Playability audit — two faults of my own

**Studs were drawn permanently.** Every machine in a base wore sixteen dots whether or not
anybody was wiring anything: a readout nobody asked for, on all the time, which is the opposite
of the instrument it is meant to be. They now appear only while a coil, cutters or the goggles
are in play — the player saying *I am working on the wiring*, which is the only time a wall of
studs is information rather than clutter.

**Two renderers were walking the same blocks.** The stud renderer and the charge animation each
had their own cube and their own timer. Two scans of the same blockstates is twice the work for
one picture, and — worse — two chances for the studs and the charge to disagree about what is
there. One `TerminalScan` now answers both.

### The plate's save format

`CircuitPlate` carries a circuit on a stack and over the network. Two decisions worth keeping:

**Gates are written by name, never by ordinal.** Reordering the `Gate` enum would otherwise
silently turn every saved AND into an OR, in every plate in every world, with nothing to notice
it by.

**A malformed circuit off the network reads as an empty plate rather than throwing.** A packet is
untrusted input, and taking a connection down over one bad plate would be a denial of service
wearing a validation check.

### Optimisation — a cost I had built in without noticing

**A run's pixels were being asked about one at a time.** `WireSignal.driven` and
`WirePower.resolve` both walked every pixel of a circuit and, for each, looked up a blockstate and
allocated a fresh terminal list. A three-hundred-pixel run along one wall hangs on **one block**,
and it was asking that block three hundred times — times two inputs per gate, times every gate,
five times a second. Both now group the run by support block first, which turns the whole thing
into one lookup.

**Unwired terminals were being walked.** A machine has four input studs and almost always one
wire; `anyInputLive` walked three circuits that do not exist, every tick, on every machine. A
cheap bundle check now skips them, and gates do the same — which matters most for a NOT, whose
single input is the only stud it has.

**Proof it did not change behaviour:** all 97 gametests still pass. That is what they are for.

### E19 — the plate, and its editor

**The editor is a netlist, not a canvas.** The obvious design is a grid you draw wires on, and it
would be a second, worse copy of the wire layer the player already has — in a window, with none
of its rules. A chip is described by a list of parts and what feeds them, which is smaller to
author and impossible to make ambiguous: every gate names its sources outright, so there is no
such thing as a connection you *thought* you made.

**The editor cannot express an invalid circuit.** A source cycles through the plate's inputs and
the gates *above* it, and nothing else — so the loop-free rule is unbreakable rather than merely
checked, and the player never meets a refusal.

**The tooltip reads the circuit back as an expression** — `not (A and B)` rather than "3 gates".
A pocket of plates is otherwise a pocket of identical boards.

### The logic moved into the wire layer, and the plate editor became a board

**Two debts this document names in its own words are now paid.** See
[wire-parts.md](wire-parts.md) and [circuit-editor.md](circuit-editor.md) for the full record.

**§11 decided "component form: face-mounted parts" and the build shipped blocks instead**, and the
paragraph above admitting that also lists what it cost: two gates set side by side leave nowhere
for the wire between them (which is what made the very first wiring scenario fail), a circuit
cannot be buried in a wall the way this whole tier promises, and a NOT gate costs the same sealed
floor area as a scrubber. The six gates, the switch, the button and the plate are now **parts in
the wire layer**: five pixels by five, lying in the plane of the traces, with pads that a run
reaches by ordinary pixel adjacency — so *there was no new connection rule to write at all*.

The environment sensors and the mat stay blocks, and that is rule 8 rather than a shortcut: a gate
reads wires, a sensor reads a **room**, and shrinking the object without shrinking what it measures
would be a lie about its footprint.

**The netlist editor was wrong, and the report was blunt about it** — *"не редактор а текстовый
документ"*. §E19 defended a table of cycling buttons on the grounds that a canvas would be "a
second, worse copy of the wire layer". That argument answered the wrong risk: the wire layer is
about **routing**, and a plate's interior has no obstacles, no corners, no colours and no metal.
What is inside a chip is **connectivity**, and every schematic tool on earth draws that. The editor
is now a board: drop gates from a palette, drag pin to pin, drag to move, right-click to remove —
and while a wire is being dragged, every pin it may legally land on lights up, so the loop-free
rule is an affordance rather than a refusal.

**Three things this pass found, all of them worth more than the code:**

| Found | Why it matters |
|---|---|
| `BreakBlockEvent` is a **player's pickaxe and nothing else** | the first draft dropped parts from it; an explosion, a piston or a `/setblock` would have left a gate hanging in the air, working and undrawable. The support check now lives in `PartTicker`, which catches every one of them — and **wire still has the original hole**, which is now written down |
| Renumbering the plate's gates on **every** link is correct and horrible | wiring one pin renumbered the whole board under the player's hand. The sort now fires only when a link actually points backwards. The tests noticed first: they could not hold on to an index either |
| The MC-free test source set has no codec library, deliberately | so `CircuitPlate.CODEC` cannot be round-tripped there at all. The assertion moved into a gametest rather than becoming a comment (rule 14) |

### E5 — the cable is retired, and there is one conductor physics

**`power_cable` can no longer be made.** It is out of the crafting tree, out of the creative tab
and out of JEI; its recipe and item model are gone. **The block stays registered**, so an existing
world loads and an existing run keeps conducting — a retirement, not a deletion, because the thing
E5 was written to avoid is somebody's base going dark.

**Mining one hands back an iron rod** rather than itself. It cannot be re-made, so dropping the
cable would be handing back something unobtainable; handing back the metal is what lets a player
convert their own base at no cost, by routing wire wherever *they* want it (rule 17).

**And the flat percentage is gone.** `Transmission.LOSS_PER_BLOCK = 0.01` is deleted, along with
its class. The legacy run now goes through `Delivery` — the same `I²R` at the same bus voltage the
routed traces have used since E2/E6 — with its resistance taken from `Conductor` at iron, 4 mm²,
one metre per block. This document's opening sentence promised exactly that, and until now the
cable path was the last thing still asking for a number instead of a law.

**One call, not two.** `PowerRun.sendAlong` delivers *and* sheds; there is no method that delivers
alone. The old shape let a caller forget the second half, which is precisely the disappearance
`PowerWiringTest` was written after somebody did — it is now not expressible.

**Two mutations, and the second one earned its place.** Making `sendAlong` stop shedding goes red.
Putting `0.01 * length` back **stayed green** at first: the guard only checked that the old class
was gone, so the invented number could return under a new name. The check is now against the
figure this document publishes in §3.1 — **0.0243 Ω per block** — from outside the code that
computes it, and the mutation goes red.

### E7 — the meter measures where the wire actually is

**§2.1 is the tier's whole asteroid identity** — *"a run through your workshop and the identical run
across the surface are different components. No other mod can say that, because no other mod knows
where the air is."* Until now it existed in the game **only in a debug command**: the goggles quoted
`limitAmps(metre, 200 K, airFraction 0)` — a vacuum rating at a fixed ambient — everywhere,
including standing in a pressurised habitat, where it is not a simplification but wrong by two
thirds and wrong in the direction that makes a good run look bad.

`sim/circuit/Cooling` is the missing step: it turns *where the wire is* into the two numbers
`Ampacity` has always wanted. The meter now reads the room the player is standing in and reports
**"rated N A in this air"** with the wire's own temperature beside it — and, because rule 7 forbids
a hazard with no instrument, a band above nine tenths of the limit that says *hot* before anything
says *gone*.

**The client reads its own room, and that is honest rather than a compromise.** A client is only
ever told about the air where the player is; it cannot sample an arbitrary cell. But the goggles
are *in the player's hand, in this room* — which is exactly what a real meter reads. Walking
outside and watching the rating fall is the mechanic.

**The scenario caught its own author, and the finding is worth more than the fix.** Asked against
the real surroundings, a wire at 10 A came out at **320 K both indoors and out** — and that is not
a bug. The asteroid outside sits at 200 K and the habitat at 293 K, so the better cooling indoors is
very nearly cancelled by the colder start outdoors. The claim being made is about *cooling
capacity*, so the test now holds the ambient equal and compares like with like — the "symmetry in
measurements" corollary of rule 13, which had already produced one flaky test in this project and
has now produced a wrong one.

That leaves a real and pleasing consequence to state: **outdoors is a worse place to overload a wire
and a better place to run a cold one.** The limit is far lower, and the resting temperature is far
lower too.

**Mutations:** air worth nothing again → three unit tests and the scenario red; the warning band
collapsed into the failure → the rule-7 band test red.

### The gauge axis — §3.2 finally exists

**Every trace in the game was 4 mm2 because one line of code said so.** §3.2 has always named
cross-section as *"the second axis of the ladder: thicker wire costs more metal and loses less"*,
and it was the missing half of E7's hazard: a machine draws 5.2 A against a 13.7 A standard-gauge
rating, so nothing a player could build got near its limit.

`sim/circuit/WireGauge` is four rungs, each with a job: **signal** 0.5 mm2 for control contacts,
**standard** 4 mm2 for the machine bus and every number in this document, **heavy** 16 mm2 for a
trunk or a long haul, **busbar** 50 mm2 to tie generation to storage.

**It is a decision because the three consequences move at different rates.** Resistance goes as
1/A, the current it may carry goes as about the square root of A, and the metal goes straight up
with A. Four times the copper is a quarter of the loss, twice the amps and four times the price —
so there is no rung that is simply best, which is what stops the choice collapsing into "pick the
fattest you can afford". `WireGaugeTest` pins all three rates and would fail if any of them started
tracking another.

**A run is as thin as its thinnest part**, the same rule the metal already followed. Splice one
pixel of signal wire into a busbar and you have fitted a fuse nobody meant to install — and the
goggles name the thinnest gauge on the circuit rather than the one under the crosshair.

**A test made the design decision explicit.** It was first written as *"the thinnest rung must
survive one machine — anything else is a trap"*, and it failed: signal wire is rated 2.9 A and a
machine draws 5.2 A. That is correct, and it is the point. It is called *signal* wire because a
control contact carries milliamps, and putting a quarter-kilowatt down half a square millimetre is
sizing the conductor for the wrong job. It is not a trap because it is instrumented at **both** ends
before anything can happen (rule 7): the coil's own panel quotes ohms per block, amps in vacuum and
in air, and metres per item for each gauge *before* a metre is laid, and the goggles quote the
rating again in this room with the wire's temperature beside it.

**Old saves are untouched.** The gauge is optional in both codecs and defaults to standard, which is
exactly what every existing trace and every coil in an inventory already was.

**Mutations:** a run ignoring its own gauge → the scenario red; thick wire costing no more metal
than thin → red; a run taking its *thickest* part instead of its thinnest → red.

### E7's consequence — the wire cooks, and then it goes

**The design promised a glow the physics forbids, and that had to be said rather than faked.**
E6/E7/E8 asks for *"an overheating run glowing dull red, which is real black-body and not a UI
convention"*. It cannot be: this document sets the insulation limit at **400 K** (§3.4) and visible
incandescence does not begin until about **798 K** — the Draper point. A wire here is destroyed at
half the temperature it would need to be visible at, so a glow would have been a UI convention
wearing black-body's name.

**What happens instead is what really happens: the insulation cooks.** Polymer darkens, browns and
chars well below anything the metal notices, and an electrician reads a run's history off its
colour. `sim/circuit/Scorch` is that curve — nothing until three fifths of the way to the limit,
then accelerating, because cooking is a rate. `ScorchTest` pins the reason the glow was dropped, so
if a later tier ever raises the insulation past the Draper point the test starts failing and asks
for the glow to be written.

**A wire has mass, and the mass is the warning.** `sim/circuit/ThermalMass` gives each conductor its
real heat capacity — density times area times specific heat, from the metal's own numbers, which
`ConductorMaterial` now carries — and relaxes it toward the steady temperature exponentially. The
time constant falls as the cube of temperature, so an overloading run accelerates; the measured
window between "starts cooking" and "gone" is minutes, which is what makes this a hazard rather
than a trap (rule 7).

**Each trace carries its own temperature**, because a trace is a real addressable thing — one cell,
one face, one colour — while a *network* has no identity to hang state on (rule 16). Warming happens
where the current is; cooling happens in the ticker over everything, because a wire that only
cooled while it was in use would never cool at all.

**And when it fails it fails at the worst-cooled face**, not everywhere. A series run carries the
same current end to end, so what decides where it goes is where the heat could not get out — which
makes the failure the most useful possible diagnostic: the run breaks exactly where the player
should not have put it.

**Three faults found by building it, all by tests:**

| Found | Why it mattered |
|---|---|
| **The write threshold silently ate the heating.** A wire warming a degree a second read its stored value, added a degree, decided that was not worth writing, and discarded it — so the temperature sat at rest forever while the physics said it was climbing | Saving and syncing are not the same decision. The value is now always kept; only the *packet* waits for a visible change |
| **`Wires.network` reported a one-pixel run from a pixel with no conductor on it** | Every existing caller happened to check first. The one that did not spent ten minutes driving power down a wire that had already burned through. An empty start is now an empty network |
| **The failure time could not be hand-computed**, because τ falls as T³ | The scenario *measures* the window instead of asserting a number, and checks the two things that actually matter: that there is one, and that the wire looked wrong inside it |

**Mutations:** no thermal mass (it fails instantly) → red; insulation that never discolours before
going → red; nothing ever burns → red.

### What is still owed on E7, named rather than implied

**The burn-out is not built, and the reason is that nothing can reach the limit yet.** A single
machine draws 250 W, which at 48 V is 5.2 A against a 13.7 A vacuum rating — so no run a player can
build today gets near its insulation limit. Shipping a failure mode nothing can trigger would be
dead code wearing a hazard's clothes.

Two things unlock it, and both are already on this plan:

- ~~**The gauge axis**~~ — **done**, see above. Signal wire is rated 2.9 A and one machine draws
  5.2 A, so a run that can be overloaded is now something a player can build by accident.
- **The rest of E2** — a run's *total* current. Each machine currently asks the run for its own draw
  in isolation, so the trunk never knows it is carrying six branches. That is §4.2b's
  *"an undersized trunk overheats while both branches look fine"*, and it needs the solver.

Both the meter and the consequence are now built. What is still missing is the **fuse** (E10): the
answer to *"my wire burned"* should be a component a player can install, not only a lesson they
learn twice. And the trunk case — §4.2b's *"an undersized trunk overheats while both branches look
fine"* — still needs a run's **total** current, which is the rest of E2.

### E10 begins — the fuse, and the first part that conducts

**§4.2b says it outright: *"the fuse is the answer, and this is why a fuse is not optional."*** An
overloaded run has no other cheap failure. Without one, the only thing that gives is the conductor
— slowly, in whichever place its cooling was worst, which may be behind a wall built afterwards.

`PartType.FUSE` is a part in the wire layer like the rest: three pixels square, one pad on the line
and one on the load, rated **12 A** — under the 13.7 A a standard run may carry in vacuum and over
the 10.4 A two machines draw. So a third machine on one run blows a quarter of a plate instead of
cooking three metres of wall.

**It is a different verb from everything else in the set** (rule 8). A gate computes, a switch is a
state a person sets, a plate is a circuit in a box. A fuse *conducts until it cannot*, and it is
the only part meant to be consumed.

**And that made it the first part that has to join two pixels.** Every other component reads one
side and drives the other; a fuse is a length of conductor with a condition on it, so `Wires.network`
now follows a **bridge**: while the fuse holds, the two sides are one circuit; when it goes, they
are two and whatever was downstream stops. Adjacency alone could never say that, because the
housing sits between the pads.

**One rating, stated rather than hidden.** A ladder of ratings is worth having once there is a
reason to run power down the thinner gauges; four items for one idea is not.

**It wears its state where anybody can read it:** a bright element across the middle while it holds,
a dark sooty gap once it has gone — the one part in the set whose job is to be inspected after
something went wrong.

**A crash, and the guard it earned.** `PartType.evaluate` ended in a `default` branch that reached
for the part's gate, so the first part added without one took the server down the moment the ticker
looked at it. A default branch over an enum is a promise that every future member behaves like the
ones that existed when it was written; `everyPartCanBeEvaluated` now refuses to make it.

**Mutations:** the fuse never blows → red; a blown fuse keeps conducting (a warning light rather
than a fuse) → red; an intact fuse joins nothing → red.

**Still owed on E10:** the breaker (a fuse you reset rather than replace), and the short circuit
itself — which wants a source and a load on one run at the same instant, and therefore the rest of
E2.

### The rest of E2 — a run knows what it is carrying

**§4.2b's headline was not true.** That section describes the mistake this whole tier exists to
teach: *"the trunk now carries both branch currents, so an undersized trunk overheats while both
branches look fine. That is a real mistake with a real symptom."* Every consumer asked its run for
power on its own, so a run feeding six machines saw six separate five-amp draws and **never once saw
thirty**.

That is not a rounding error. Loss goes as the **square** of the current, so six machines waste
thirty-six times what one does — six times more than six separate calculations report. Whether a
trunk was undersized was the one decision in the tier that could not be got wrong, because nothing
added it up.

`WireLoad` is the ledger: everything that pushes or pulls through a run registers its **watts**
during the tick, and at the end of the tick the run's total is known. Watts rather than joules,
because the callers tick at different rates and a sum of joules over mismatched intervals is not a
current.

**A second fault fell out of the same shape.** Every consumer stepped the run's temperature
separately, so a trace on a busy run advanced its own thermal clock *once per consumer per tick* —
six machines meant six times the elapsed time. Heating is now one step per trace per tick, which is
both correct and the only arrangement in which a total can exist at all.

**No identity, by construction.** A run has no id and must not have one (rule 16 — the
`RoomState` lesson). The ledger keys on something *derived*: the lowest pixel of the network in a
fixed order, plus the colour. Two lookups of one circuit produce the same key because they produce
the same walk; a circuit cut in two produces two keys next tick with nothing having to notice.

**And a mutation stayed green until the scenario was fixed, which is rule 19's third lesson
again.** Naming a run by *"whichever pixel the walk started from"* passed, because the test
resolved both draws from the same pixel. Two machines on a real trunk enter it at different points
— so the scenario now draws from **opposite ends of the same run**, and the mutation goes red.
Assert the property, not the repetition.

**Mutations:** the ledger keeping the largest draw instead of the sum → red; a run naming itself by
the first pixel a walk reached → red.

**Still not the solver.** This is a total current, not Modified Nodal Analysis: there is no
per-node voltage sag and no division of current between parallel paths by conductance. §5.1 still
describes where that goes. What this delivers is the number the tier's decisions actually depend on
— heat, ampacity and fuses — and it says so rather than claiming the matrix.

### E10 finishes — the breaker, and why it is not the fuse again

The fuse works and the tier's protection was still half-built, because a fuse only answers one of
the two questions a real panel answers. **What do I do about an overload?** — replace the cheap
thing. **How do I work on a live circuit without disconnecting it?** — no answer at all.

So the second protection is a **circuit breaker**: same two pads, same bridge, same 12 A.

**The same rating is deliberate, and it is the rule-8 argument.** A breaker guards the same bus
against the same overload; a different figure would be a different claim about physics for no
reason. Rule 8 forbids *one mechanic reskinned with different constants* — the answer is not to
change the constant, it is that the **verb** differs. A fuse is spent. A breaker is thrown.

Two consequences follow, and both are decisions rather than numbers.

**It has to stay reachable.** A fuse can be plastered into a wall and dug out once; a breaker
buried behind a bulkhead is a breaker you cannot throw. That puts it in direct tension with this
tier's flagship promise — bury the whole circuit — and a tension is what turns a placement into a
decision. A fuse says *put me anywhere*; a breaker says *put me where you will be standing when
this goes wrong*.

**It isolates.** Throw it off by hand and everything downstream is dead while you rewire, which is
what a real panel is for and what no fuse can do. It is the only part in the set whose state both a
player and the world can set — `isOperable()` **and** `isBridge()`, and that overlap *is* the
component.

**And it cannot be reset into a live fault.** Throw it back on with the third machine still drawing
and it trips again inside the tick. Nothing in the code checks: the ordinary overload check runs on
the next settlement and finds the overload still there. That is the whole reason this is worth
building — it teaches *fix the circuit, then the lever holds* by being unable to teach anything else.

**Which is only true because the ledger exists.** Before the previous slice each consumer asked the
run on its own, so "the fault is still there" was not a fact the game could compute. The breaker is
the first component whose behaviour depends on a run's **total**.

**Read from the part, not from a constant.** `PartType.ratingAmps()` is asked of the part, so the
overload check does not know which kinds of protection exist. The next one is covered by the code
that already runs.

**One state, not two.** A breaker that is off does not say whether a hand or an overload did it, on
purpose: that is a property of the circuit, not of the lever, and a label recording it could be
stale. If the fault is still there, throwing it on answers the question in one tick — a better
instrument than a caption.

**The scenario is a comparison, not a description**, because it has to be: the two parts trip at the
same current, so a test that only exercised the breaker would pass on a recoloured fuse. It performs
the *same click* on both — the breaker comes back, the blown fuse does not.

**Mutations:** a breaker that can be thrown off but never back on → red; the same click mending a
blown fuse → red; every part claiming a rating → red; two seconds' grace after a reset → red; a
breaker that trips once and is then immune → red, and that last one is the only mutation that
isolates the headline claim rather than an earlier one.

### §5.1 lands — the run is solved, not counted

**The tier's own heading was §5.1 "It is solved, not simulated by handwave", and it was a handwave.**
A run's resistance was its **pixel count** times ρ/A: every pixel in the network treated as one
series chain. That gets the two most ordinary things a player does to a circuit exactly backwards.

**A second conductor made it worse.** Laying another wire beside one that is overheating is the
correct fix, and it is two resistors in parallel — *half* the resistance. Counting made it double.
The scenario, run against the old model, delivered **914 J where one wire delivered 957**: the game
charged a player for doing the right thing.

**A dead end cost money.** Current cannot enter a spur — it would have to come back out the way it
went in. The stub left over from a route someone changed their mind about was being billed as
conductor in the path.

`sim/circuit/ResistorNetwork` is the fix, and it is what §5.1 always described: **Modified Nodal
Analysis**. Ground one end, inject an amp at the other, solve `G·v = i` by Gaussian elimination with
partial pivoting, and the voltage that appears *is* the resistance — no separate recovery step and no
sign to get wrong.

**Series and parallel would not have been enough**, and that is not a theoretical worry. Cross-connect
two runs in the middle — which players do without thinking about it — and the shape is a **Wheatstone
bridge**, which is not series-parallel reducible at all. A reducer would refuse it or quietly answer
something else. The test uses an *unbalanced* bridge, because a balanced one gives the same answer as
the wrong method and would prove nothing.

### Reduce first, and one of the two reductions is not about correctness

§5.3's plan, implemented, and worth separating because the two halves are guarded differently.

**Collapsing series chains is load-bearing.** Two thousand pixels is a two-thousand-square matrix,
twenty times a second, per consumer. Collapsed, a plain run is one resistor and one division and
never reaches the solver.

**Pruning dead ends changes no answer at all.** The solver gets a spur right whether or not the spur
is there — a mutation removing the prune stays green on every correctness test in the file, and
**that is the correct outcome, recorded rather than hidden.** What pruning changes is the *size* of
the problem, and the shape that shows it is a trunk with a stub on every node: a stub is degree one
so it is not a chain, and the node it hangs off is degree three so it is not one either, and nothing
collapses until the stubs go.

So both reductions are guarded by timing, deliberately — and **the first bound was too generous to
catch anything.** Five seconds fitted an unreduced two-thousand-node solve, so the mutation stayed
green. A timing guard whose bound is above the failure it guards against is decoration; it is one
second now, against microseconds of real work.

### What one scalar can honestly be

A run with a source and four machines on it does not have *a* resistance — the real answer is a
current per branch, and that is still owed. What one number can honestly be is **the longest
electrical path between two things the run joins**: conservative, well defined, and it moves the
right way for every change a player makes. A parallel path lowers it. A dead end does not touch it.
A longer route raises it.

Computed once, in `resolve`, because the mesh is already walked there and solving it twice for one
circuit is two answers waiting to disagree.

**Still not the whole of §5.1.** Current division landed in the next slice, and voltage sag in the
one after it — both immediately below.

**Mutations:** counting pixels again → red, and its failure message is the reported bug in one line;
parallel conductors replacing instead of adding → red; series chains not collapsed → red on both
timing guards; dead ends not pruned → red on the stub trunk, green everywhere else, which is what it
should be.

### The current divides, and the heat goes where it went

**Fixing the resistance created a fresh lie in the instrument, and it was worse than the one it
replaced.** A doubled-up run now correctly halved its resistance — and every trace on it was still
being marked with the run's *whole* current. So both wires of a parallel pair read as fully loaded,
each was heated as if it were alone (I²R, so four times over), and the panel told the player their
fix had not worked. The pair also warmed two corridors as hard as one wire warmed its own, which is
more heat than the circuit made.

`ResistorNetwork.shareOfCurrent` is the answer, and it is §5.3 step four — *"redistribute the loss
back along the real segments"* — implemented rather than described. Fractions rather than amps,
because the answer is linear in the current and the current is not known until the tick settles:
solve the shape once, multiply later.

**The unwind is the interesting part.** The reduction throws away exactly the wire the caller needs
back, so each working link now remembers what it was made of. A dead end carries nothing. Every link
in a collapsed chain carries what the chain carries. Links merged in parallel divide **by
conductance** — which is why an unequal pair does not share evenly, and why bolting a long detour
alongside a short run barely helps while the short one still gets hot.

**One reduction now, not two.** Writing the second solve made the first one's duplicate obvious, so
the resistance path was rebuilt on the same graph. Two reductions over one circuit are two answers
waiting to disagree the first time either is tuned (rule 20).

**Power balance is the assertion, not a table of branch currents.** On a bridge there is no textbook
figure per branch, and writing down whatever the code produces is a tautology dressed as a test.
What is true of *any* correct division is `Σ Iᵢ²Rᵢ = I²R` — get the split wrong by any amount and
the two sides part company. Checked over three shapes, ending with the unbalanced bridge.

**And the scenario is a comparison.** Two runs side by side, same watts, same time: one wire came out
at **229 K** and two wires carrying the same current between them at **212 K**. Against the shipped
model both read 229 K — the fix was invisible.

**One thing is shipped without a scenario of its own, and it is named rather than implied.** The
per-cell weighting of *room* heat rides on the same solved shares as the conductor temperature, but
observing it needs two sealed rooms with a live run through one and a dead spur through the other —
and the wire layer cannot do that today, because a trace needs an open cell and a sealed pocket's
neighbours are all solid. What is guarded is the invariant that matters most: the fractions
**sum to one**, so no joule is invented or lost on its way into a corridor somebody lives in.

**Mutations:** every trace marked with the whole run's current → red, and both wires come out at the
same 229 K; parallel branches not dividing → red on three unit tests including power balance; the
placement not normalised → red, reporting that the run put twenty-eight times its own loss into the
world.

### The voltage sags, and a full battery stops hiding the run

**§5.1's last sentence was the one that had never been true.** *"Voltage sags under load, and a
machine at the end of a long thin run undervolts and slows."* It did not. A machine worked out what
the run would waste and asked the battery for **that much extra**, then ran at full speed. So a
hundred metres of signal wire to a crusher cost nothing but charge, and the only thing a bad run
ever did was flatten the battery sooner.

That is not what a wire does. **A wire cannot be persuaded to carry more by wanting it more.** The
source has a fixed voltage; the line and the load divide it between them; the machine gets whatever
share its own resistance won.

`sim/circuit/Sag` is the divider. A machine is the resistance it would present at its rated power
and the nominal bus — 250 W at 48 V is 9.2 Ω — and then it is arithmetic a first-year textbook does:

```
I      = V / (R_line + R_load)
V_load = I · R_load
P_load = P_rated · (R_load / (R_line + R_load))²
```

**The square is the mechanic.** Halve the voltage at the machine and it does a *quarter* of the
work, so a run that is a bit too thin is a nuisance and one that is twice too thin is a machine that
has stopped.

**Constant impedance, not constant power, and that is the named approximation (§9).** A
constant-power load pulls *more* current as the voltage falls, which on a bad enough run has no
solution at all — real equipment behaves that way and real equipment also trips out. A resistive
load degrades smoothly, which is what a player needs from something they are meant to diagnose.
Exact for a heater, approximate for a motor.

**And a starved machine is a cheaper load, not a dearer one.** The counter-intuitive half, and the
one the old model had backwards. An undervolted machine draws *less* current, so a badly wired base
does not drain its batteries faster — it just gets nothing done, which is a far better lesson about
what a bad run costs.

**The instrument first, as rule 7 requires.** The goggles now read out what a rated machine would
see at the far end and the speed that implies — *"a 250 W machine: 3.1 A, 21.4 V of 48"*, *"it would
run at 20% speed"* — and it is shown always rather than only when it is bad, because an instrument
that appears when something is wrong cannot tell *fine* from *not measured*. The old line quoted an
efficiency computed on the assumption the machine got full power, which on a bad run read ninety per
cent above a machine running at eleven.

**A design fact the scenario exposed and is worth writing down: a machine's rate has four steps.**
`CRANK_RATE` is 4, so a sag under about an eighth is invisible in play. That is a decision, not an
oversight — a run has to be *genuinely* bad before it costs anything — and it means an honest
scenario needs a genuinely bad run rather than a token one. The one that ships: a crusher five
metres away down signal wire grinds out **5%** where one on standard conductor grinds out **43%**.
Against the old model both read 43%.

**The retired cable keeps its old behaviour deliberately.** `power_cable` can no longer be crafted
(E5), and changing what it does would stop machines in bases built before it was retired, for a
lesson nobody can opt into any more.

**Mutations:** grossing the ask up again → red, and both crushers come out at the same 43%; the sag
linear instead of squared → red on three of the law's tests including the power balance.

### Protection is sized by the wire, and it is still one item

**A flat twelve amps protected exactly one gauge.** It was quoted against 4 mm² iron and it is
decoration on anything thinner: signal wire gives up under three amps, so a fuse waiting for twelve
waits for a current the conductor cannot survive reaching. The previous slices turned that from a
footnote into a real hole — a single machine five metres down signal wire pulls over four amps, and
nothing was watching.

**The obvious fix is a fuse per gauge, and rule 8 refuses it.** A 2.3 A fuse and an 11 A fuse are
the same idea with a different number; three item ids for that is three chances to grab the wrong
one and no lesson at all. The note in §4.2b said as much when it deferred the ladder.

**So the rating comes from the run.** That is also what a fuse physically *is* — a deliberately weak
length of the same conductor — and it puts the decision where this tier already puts every other
one: on the gauge and the metal the player chose. Zero new items.

**Four fifths of the conductor's own limit**, which is not a taste: it is the continuous-load rule
real wiring codes use, for the real reason that an ampacity is a steady-state figure and a circuit
sitting exactly at it has no margin for a second machine. It very nearly reproduces the twelve amps
this shipped with — 13.7 A of standard iron at four fifths is **11.0 A** — and the small change is
worth more than the round number was, because eleven *follows from* something. Both sit where §4.2b
needs them: above the 10.4 A two machines draw, below the 15.6 A of three.

**Rated in vacuum, deliberately.** A fuse cannot know whether the stretch it protects is indoors,
and the same conductor carries two thirds more in air — rating for air would leave every length that
crosses a vacuum bay unprotected, and the exposed stretch is exactly where a run fails (§2.1).

**And it buys a mistake worth making.** A run is rated by its *thinnest* stretch, exactly as it is
already resisted by its worst metal, so one block of signal wire spliced into a busbar trunk drops
the whole trunk's protection to 2.3 A and it starts tripping under a load it used to carry. One
stretch of the wrong wire ruining a run is the lesson the resistance already teaches; now the
protection teaches it too.

**A model fact the scenario had to be rebuilt around: a gauge belongs to a trace, not a pixel** —
one cell, one face, one colour. So the finest a splice can be is a block's worth of wall, and a test
that spliced a single pixel would have been testing a model this mod does not have.

**And the first version of the scenario proved less than it looked like it did.** It drove 38 A,
which is above the old flat twelve as well as above the new signal rating — so *"signal wire is
protected now"* would have passed against the very model it condemns. The current sits between the
signal and standard rungs instead, and two of the three claims now go red on their own.

**Mutations:** a flat twelve amps for every gauge → red, on the signal claim and on the
spliced-trunk claim independently; protection set *at* the conductor's limit instead of below it →
red; rated for a warm room instead of vacuum → red; every run rated as if it were signal wire → red
on the claim that a busbar is not over-protected.

### What is deliberately not there yet

- **No coil item**, so no crafting cost and no survival play. Adding an item in this project
  means a recipe the reachability test accepts, a JEI page, a creative tab entry and a model —
  it ships properly or not at all, rather than as a debug stub with a texture.
- **No power flows down it.** The wire layer knows what it is made of and what it joins; the
  solver (E2) that makes current flow through it is next.
- **Breaking the support does not drop wire yet** — `Wires.removeSupportedBy` exists and nothing
  calls it, because there is no item for it to drop. Wired to the block-break event with E4.

## 14. Open questions — for the next audit

These change the design rather than the code, so they are worth deciding before E0:

1. **Copper.** Add a copper-bearing mineral (chalcopyrite is genuine in meteorites) so the
   conductor ladder has its real top rung below superconductors — or stay iron→nickel→aluminium
   and make aluminium the goal? *My recommendation: no copper.* Aluminium-as-the-prize is more
   distinctive and is what real transmission lines are made of.
2. **How much logic.** Full relay/tube/transistor logic (E12/E15/E18) is close to a mod of its
   own. Ship the ladder, or stop at relays and sensors and see whether people build with them?
   *My recommendation: relays + sensors first, and let demand decide the rest.*
3. **Component form.** Are relays, fuses and resistors **face-mounted parts** in the wire layer
   (so they can be buried in a wall too), or small blocks? *My recommendation: face-mounted* —
   one storage, one renderer, and it keeps the "bury the whole circuit" promise.
4. **Bus voltages.** Proposed 12 / 48 / 160 / 600 V, each with a real justification (safe to
   touch; the 50 V safety ceiling; the ISS bus; smelting). Four tiers, or fewer?
5. **Existing cables.** Convert `power_cable` on chunk load, or keep it working as a legacy fat
   conductor? *My recommendation: convert*, since you have already called it a lie visually.
6. **Scope order.** Does E0–E8 land before the logic tier, or do you want the routing tool in
   your hands earlier even with fake numbers behind it? *My recommendation: never fake numbers* —
   but E0–E4 could ship with the existing 1 %/block loss and swap in the solver at E2 if you want
   to feel the routing sooner.
