# Plan — Rebuilding Plumbing, Properly

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–10 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **plan only. No code until this is agreed.**
Supersedes the player-facing half of [plumbing.md](plumbing.md).

---

## 0. What actually went wrong

The plumbing set has correct Hagen–Poiseuille flow, an order-independent network solver,
a mass-conservation proof, 331 passing tests — and it is unplayable.

> *"how do i fuck know how to use fucking pump... you say 'pump some gas in' HOW DO I DO
> THIS???? UNPLAYABLE"*

The specific defects, stated plainly:

| # | Defect | Why it happened |
|---|---|---|
| 1 | No block shows its state. A shut valve looks like an open one | `createTrivialCube` for blocks with state properties; I flagged it and shipped anyway |
| 2 | Every rule is invisible: two ports per run, one volume per pump side, which face a port opens | Rules were written in Java and in my head, never in the world |
| 3 | JEI explains **physics**, not **procedure** | I wrote what I found interesting, not what a player needs |
| 4 | No sequence anywhere tells you how to build a working setup | Never written down, in any form, at any point |
| 5 | Failure is silent. A wrong build does nothing and says nothing | No failure path was designed |

**The root cause is one thing:** I designed the simulation and treated the interface as
decoration to add later. Every design doc has a "What is shown" section. In every case it
was written and then implemented last, partially, or not at all.

**The correction:** this plan puts the player's actions first and derives the
implementation from them. Nothing is built until its sub-part plan answers all six rows
of rule 10.

---

## 1. Teardown: what survives

| Layer | Verdict | Reason |
|---|---|---|
| `sim/pipe/Conduit`, `GasNetwork`, `Valve`, `PressureVessel` | **Keep** | The physics is right and proven. 331 tests. Deleting it would throw away the one part that works |
| `pipe/PipeNetworks` | **Keep, revise** | Topology reading is correct and gametested; it gains failure *reasons* (Part D) |
| Blocks, models, textures, JEI text, interaction, indicators | **Rebuild** | This is the part that failed |

I recommend keeping the physics rather than literally starting from zero. If you want it
all torn down, say so and I will — but the maths is not what is broken, and rebuilding it
would cost a day and change nothing you can see.

---

## 2. Decomposition

```
A  The player's story          ← written FIRST; everything else derives from it
B  Legibility     B1 port · B2 pipe · B3 valve · B4 pump · B5 tank
C  Failure feedback            every invisible rule made visible
D  Teaching       D1 JEI as procedure · D2 advancement chain · D3 the wrench
E  Verification   E1 procedure test · E2 model coverage · E3 feedback coverage
```

Order matters: **A gates everything.** B and C are what A demands. D teaches what A
describes. E proves A actually works.

---

## PART A — The player's story

**This is the deliverable that was missing.** Not a mechanism description: the literal
sequence of actions, with what is seen at each step.

### A.1 The minimal working setup

The target: *move air from a pressurised room into a tank, so it survives the habitat
losing pressure.*

| # | Player does | Player sees |
|---|---|---|
| 1 | Crafts a **gas port**, holds it | Tooltip: "opens a pipe run into a room" |
| 2 | Places it in a room wall | The open face is **visibly a hole**; the other five are plated. It reads as pointing into the room |
| 3 | Places **pipe** on the port's outside face | Pipe visibly snaps and joins to the port |
| 4 | Places a **pump** on the pipe, facing away from the room | An arrow on the pump body shows which way it pushes |
| 5 | Places a **tank** on the pump's outlet face | Tank's gauge reads empty |
| 6 | Waits | Pump's light goes green; tank's gauge climbs; the room's pressure falls |
| 7 | Tank reaches its rating | Pump's light goes amber — **stalled**, not broken |

**Every step must be either obvious or taught by step 1–2's tooltip.** If a step needs a
paragraph of explanation, the design is wrong and gets changed rather than documented.

### A.2 The failure story — equally important

| # | Player does wrong | Game says |
|---|---|---|
| 1 | Places port facing into rock | Port's face shows **capped**, indicator: "no room" |
| 2 | Runs pipe with only one port | Every pipe shows **grey/no-flow**; port indicator: "needs a second opening" |
| 3 | Pump with two tanks on the outlet | Pump light amber, indicator: "two outlets — a pump has one" |
| 4 | Valve shut in the run | Valve **visibly shut**; pipes downstream grey |
| 5 | Pump backwards | Tank stays empty, arrow visibly points the wrong way |

**Rule:** every failure the player can build has a *visible cause at the block that
causes it*. Not at the pump, not in chat, not in JEI — at the block that is wrong.

### A.3 What this changes about the design

Writing A.1 out exposes three things the current build gets wrong:

1. **The port must be visibly directional.** Currently a plain cube.
2. **The pipe must show whether anything is flowing.** Currently inert.
3. **"One volume per pump side" must be visible before it bites,** not after.

---

## PART B — Legibility

Each sub-part is one block. Plan format per rule 10.

### B1 · Port

| | |
|---|---|
| **Does what** | Boundary between a run and a room |
| **Player does** | Places it in a wall, open face toward the room |
| **Player sees** | Directional model: one face an open bore, five faces plated. Indicator ring: green joined / grey no-room |
| **Learns it how** | The model *is* the lesson — an obvious hole faces the air |
| **Fails how** | Facing rock → bore reads capped, indicator grey |
| **Proven how** | Model-coverage test: every `FACING` value has a distinct model. Gametest: port into rock resolves no network |

### B2 · Pipe

| | |
|---|---|
| **Does what** | Conducts, down-gradient |
| **Player does** | Places between fittings; connects automatically |
| **Player sees** | Connection arms (**already works**). New: a thin band coloured by contents, dim when nothing flows |
| **Learns it how** | Colour matches the analyser's existing gas palette |
| **Fails how** | Grey band = nothing moving, so a dead run is visible along its whole length |
| **Proven how** | Unit test: band colour derives from the same palette as the analyser |

### B3 · Valve

| | |
|---|---|
| **Does what** | Variable bore; conductance ∝ bore⁴ |
| **Player does** | Right-click to step 0–4 |
| **Player sees** | **Five models.** Handwheel rotates 45° per step *and* the bore visibly narrows. Both channels, because the wheel alone is too small to read at distance |
| **Learns it how** | Physical: turning the wheel closes the hole. JEI states the sixteenth-at-half-bore surprise |
| **Fails how** | Shut valve is unmistakably shut and downstream pipes go grey |
| **Proven how** | Model test: 5 settings → 5 distinct models. Unit test already covers r⁴ |

### B4 · Pump

| | |
|---|---|
| **Does what** | Positive displacement; stalls at rated outlet |
| **Player does** | Places facing the way it should push |
| **Player sees** | Direction arrow on the body, visible from any angle. Status light: green running / amber stalled / red misrouted |
| **Learns it how** | Arrow at placement; light explains itself via the near-range label |
| **Fails how** | Three failures, three distinct colours + labels: "stalled", "two outlets", "no route" |
| **Proven how** | Model test: 6 facings × 3 states distinct. Gametest per failure mode |

### B5 · Tank

| | |
|---|---|
| **Does what** | Pressure vessel, working and burst pressures |
| **Player does** | Places on a run; watches |
| **Player sees** | Gauge (**exists**) + contents band showing *which gas*, since a tank of CO₂ and a tank of O₂ must not look alike |
| **Learns it how** | Gauge fills; colour is the analyser's palette again |
| **Fails how** | Overpressure amber, burst red — already band-tested |
| **Proven how** | Existing agreement tests, plus contents-colour test |

---

## PART C — Failure feedback

Every rule the player can break gets a `Reason` enum on the resolver, surfaced at the
offending block. This is a change to `PipeNetworks`: it currently returns `null` for all
failures, which is why nothing can explain itself.

| Rule broken | Reason | Shown at |
|---|---|---|
| Run has < 2 volumes | `NEEDS_SECOND_OPENING` | each port on the run |
| Port opens into solid | `NO_ROOM` | that port |
| Pump side has 0 volumes | `NO_ROUTE` | that pump |
| Pump side has > 1 volume | `AMBIGUOUS_OUTLET` | that pump |
| Valve shut | `ISOLATED` | that valve |

**Proven how:** a test asserting every `Reason` is producible by some buildable
arrangement, and that every one has a label. A reason nothing can trigger is dead code;
a reason with no label is a silent failure.

---

## PART D — Teaching

### D1 · JEI as procedure

Current text explains Poiseuille. Replace with **numbered steps first, physics second**:

> **Gas Port** — opens a pipe run into a room.
> 1. Place in a wall, open face toward the air.
> 2. Run pipe from the plated back.
> 3. A run needs **two** openings — one is not a circuit.
>
> *Why:* gas crosses only where you put a port, so a leak is always somewhere you chose.

Physics stays, but *after* the steps and marked as background.

### D2 · Advancement chain

Minecraft's native teaching tool, triggering on real actions:

`Place a port` → `Join two rooms` → `Fit a valve` → `Fill a tank` → `Stall a pump`

The last one is deliberate: stalling is *correct behaviour*, and an advancement for it
converts "my pump broke" into "I filled it".

### D3 · The wrench

Held item; while held, every pipe shows flow direction and rate as moving arrows, and
every block shows its `Reason` label regardless of distance. The diagnostic mode, not the
default — the default must stay quiet.

---

## PART E — Verification that proves playability

The gate that was missing. Tests proved the maths; nothing proved the *experience*.

### E1 · The procedure test

**A gametest that performs A.1 step by step, in order, and asserts the outcome.** If the
documented procedure stops working, this fails. This closes the loop between what JEI
says and what the game does — the gap that made everything else worthless.

### E2 · Model coverage

A test that every blockstate combination maps to a model, and that blocks with
player-visible state have *distinct* models per state. This is the test that would have
caught the valve shipping with one model for five settings.

### E3 · Feedback coverage

Every `Reason` is reachable and labelled (Part C).

---

## 3. Sequence and size

| Part | Size | Depends on |
|---|---|---|
| A | already written above | — |
| B1, B3, B4 | medium each — models + textures + datagen | A |
| B2, B5 | small — extend existing | A |
| C | medium — resolver returns reasons | A |
| D1 | small — text | A |
| D2 | medium — triggers + datagen | C |
| D3 | large — **candidate for its own sub-sub-plan** | B, C |
| E1–E3 | medium | all |

**Proposed first slice:** A (done) + B1 + B3 + B4 + C + D1 + E1/E2. That makes the
system legible, self-explaining and provably followable. D2 and D3 follow as their own
planned slices.

---

## 3.5 Sub-plans — slice 1, legibility of all five blocks

Scope decision taken: keep the physics (§1), fix **all five** flat blocks in one pass so
`BlockStateVisibilityTest`'s debt list goes to empty, defer the wrench. The candle and
alarm are the same kind of work as the plumbing and predate it, so splitting them would
mean building the same machinery twice.

### S1 · Gas port — which face opens

| | |
|---|---|
| **Does what** | Boundary between run and room |
| **Player does** | Places in a wall; the open face points into the air |
| **Player sees** | Open bore on the facing side, plated on the other five. Rotated by `FACING` |
| **Learns it how** | The model is the lesson: a hole faces the air |
| **Fails how** | Facing rock, the bore is visibly buried |
| **Proven how** | `BlockStateVisibilityTest` (6 facings → distinct) |

### S2 · Gas valve — the handwheel

| | |
|---|---|
| **Does what** | Variable bore, conductance ∝ bore⁴ |
| **Player does** | Right-click to step 0–4 |
| **Player sees** | Five textures: handwheel rotates 45° per step **and** the bore narrows. Two channels, because the wheel alone is unreadable at distance |
| **Learns it how** | Turning the wheel closes the hole — physical and obvious |
| **Fails how** | Shut is unmistakably shut |
| **Proven how** | `BlockStateVisibilityTest` (5 settings → 5 models) |

### S3 · Gas pump — direction and status

| | |
|---|---|
| **Does what** | Lifts pressure; stalls at rating |
| **Player does** | Places facing the way it should push |
| **Player sees** | Arrow on the body shows direction (rotated by `FACING`); status lamp lit when running |
| **Learns it how** | Arrow at placement time |
| **Fails how** | Stalled = dark lamp, and the field indicator says which failure |
| **Proven how** | `BlockStateVisibilityTest` (facing × running) |

### S4 · Oxygen candle — spent must not look fresh

| | |
|---|---|
| **Does what** | Chlorate candle: burns once, releases O₂, cannot be relit |
| **Player does** | Places, strikes it, waits |
| **Player sees** | Three states — unlit (white block), burning (glowing, flame), **spent (blackened, slumped)** |
| **Learns it how** | Consumption is visible: a used candle is obviously used |
| **Fails how** | Trying to relight a spent one — and now you can see why it will not light |
| **Proven how** | `BlockStateVisibilityTest` (LIT × SPENT) |

*This is the oldest defect in the mod and was reported long ago as "oxygen candle is
bugged". A spent candle looking identical to a fresh one is exactly what a bug looks
like from outside.*

### S5 · Alarm — an alarming alarm

| | |
|---|---|
| **Does what** | Sounds on atmosphere fault |
| **Player does** | Places it where it will be heard |
| **Player sees** | Dark lens when quiet, lit red lens when alarming |
| **Learns it how** | It is an alarm; a lit alarm is self-explaining |
| **Fails how** | An alarm you cannot see is one you cannot locate — the point of fixing it |
| **Proven how** | `BlockStateVisibilityTest` (LIT) |

## 4. Open questions for you

1. **Keep the physics** (§1) or literally start from zero?
2. **First slice** as proposed, or different priorities?
3. **The wrench (D3)** — worth it, or is per-block legibility enough?
