# Plan — A computer you can actually build, and actually run programs on

> Re-read [PLAN.md](../PLAN.md) rules 1–63 before working from this, and
> [wire-parts.md](wire-parts.md) (the parts tier) and [circuit-editor.md](circuit-editor.md)
> (the board). This document is the roadmap [electrical.md](electrical.md) owes and the one
> `BACKLOG.md`'s wire section keeps gesturing at.

Status: **Phases 1-5 built and gametested** (`flattened()` memoised, `CLOCK`, `RAM`/`ROM` parts,
bus wiring, the `FRAMEBUFFER` part). **Phases 6-7 built too, under `processor.md`** — that document
absorbed both once it became clear they could not be designed separately (its own §1) — see it for
their status rather than this file. Status line found stale while auditing design docs for
`design/progression-economy.md`.

Asked for, in the player's own words: *"хочу пушнуть прям в процесор и графику дисплеи
видеокарты"*, *"собрать огромную схему реальный комп и чтобы ничего не лагало"*, *"чтобы в
итоге делать програмы на таком компе"*.

---

## 1. Which of the three walls is actually load-bearing

Three things could stop a real machine getting built. Only one of them is what people assume,
and the numbers below decide the whole shape of this plan.

### 1.1 Wall one: simulation cost — real, and mostly one line of code

Measured on this machine, nested chips eight-per-level, each level multiplying the gate count:

| flat gates | per refresh, today | with `flattened()` hoisted | share of the cost that is `flattened()` |
|---|---|---|---|
| 64 | 0.074 ms | 0.007 ms | 91.0 % |
| 512 | 0.269 ms | 0.038 ms | 85.8 % |
| 4 096 | 0.954 ms | 0.020 ms | 97.9 % |
| **32 768** | **4.739 ms** | **0.194 ms** | **95.9 %** |

`WireTicker.refresh` calls `next.circuit().flattened().evaluateStateful(...)` — **`flattened()`
runs from scratch, for every plate, every five ticks**, rebuilding the entire expanded node graph
as fresh objects each time and throwing it away. At 32 768 gates that is 4.5 ms of pure garbage per
plate per refresh, against a 50 ms tick budget.

The evaluation itself is already close to optimal and nobody noticed, because the allocation
buried it: `normalised()` keeps nodes topologically ordered, so `evaluateStateful` settles an
acyclic circuit in about two passes rather than its 256-iteration ceiling. 32 768 gates settle in
0.194 ms. **A 32k-gate machine is not expensive to run. It is expensive to keep re-deriving.**

So wall one is real and it is *cheap to knock down* — a memoised flatten is a ~24× headline before
anything clever happens at all.

### 1.2 Wall two: the clock — the machine must not run at the world's speed

`WireTicker.REFRESH_TICKS = 5`, so a plate evaluates **four times a second**, and
`PartLogic.isDriving` deliberately reads a neighbour's *cached* output, so a signal crossing
between separate parts advances **one stage per refresh**. Both are correct decisions for the
wire tier (see `PartLogic`'s own note — it is what makes cross-coupled parts latch instead of
recursing forever) and both are fatal to a CPU: one instruction per clock at 4 Hz is not a
computer, it is a demonstration.

The answer is the one real hardware already gives: **a machine's clock is not the world's clock.**
Nobody watching a real CPU from across the room observes individual gate transitions; they see the
settled result. A plate carrying its own oscillator should run *N* internal settle-steps per game
tick and publish only where it landed.

### 1.3 Wall three: the human — and this one is the real one

A board holds eight gates. That is a deliberate authoring limit and it is right (see
`Circuit.MAX_NODES` and its own note — nesting is how scale is meant to be reached). But run the
arithmetic on what a machine actually costs *in clicks*:

| thing | gates | boards | honest verdict |
|---|---|---|---|
| SAP-1-class 8-bit CPU logic | ~600–1 000 | 75–125 | a long project, and a genuinely great one |
| 16 bytes of RAM, built from D-latches | ~800 | ~100 | possible, and worth doing **once**, to learn |
| 256 bytes of RAM, built from D-latches | ~14 000 | ~1 750 | **not a game.** Nobody will place 1 750 boards |

Simulating 14 000 gates is nothing — 0.2 ms. *Placing* them, by hand, one click per wire, is
hundreds of hours of identical clicking with no lesson in it after the first cell.

**So the binding constraint is not the CPU's time, it is the player's.** Every phase below is
ordered by how much hand-labour it removes, not by how much compute it saves.

### 1.4 What "a real computer" honestly means here

An **8-bit machine in the SAP-1 / CHIP-8 class**: a handful of registers, an ALU, a program
counter, addressable RAM, a ROM holding a program, and a display. That is a real stored-program
computer by every definition that matters — fetch, decode, execute, branch — and it is the machine
Ben Eater's series builds on a breadboard, which is exactly the right reference point for a mod
whose whole tier is "real electronics, at real scale".

It is not a modern CPU, and nothing in this plan pretends toward one: no pipelining, no MMU, no
32-bit anything. Saying so up front is the difference between a roadmap and a wish.

---

## 2. The phases

Each ends with the full cycle — `compileJava` → unit tests → `runGameTestServer` — and each is
independently worth having even if the next never lands.

### Phase 1 — Stop re-deriving the circuit every tick

**1.1 Memoise `flattened()`.** A `Circuit` is immutable, so its flat form can only be computed
once. `Circuit` is a `record`, which cannot hold a lazily-assigned field — so this converts it to
a `final class` with hand-written `equals`/`hashCode` over exactly `nodes` and `outputs` (the
cached flat form must not participate, or two equal circuits stop being equal once one has been
evaluated). That equality is load-bearing: the round-trip gametests assert `reloaded.equals(outer)`
and `BoardEditor.apply` decides "did anything change" by comparing circuits.

*Guard, and it must not be a timing test:* `assertSame(c.flattened(), c.flattened())`. A structural
assertion that the cache exists, which cannot flake and cannot be accidentally deleted.

**1.2 Compile the netlist into arrays.** Even cached, evaluation walks a graph of `Node` objects
holding `List<Source>`. A `CompiledCircuit` — `int[] sourceA`, `int[] sourceB`, `byte[] op`,
evaluated over a `long[]` bitset — removes the pointer chasing and the per-gate object overhead
that a 32 000-node object graph carries in memory as well as in time.

**1.3 Settle by dirty queue, not by sweeping.** Today every gate is re-evaluated on every pass.
A running CPU has almost nothing toggling on most steps. Seed a work queue from the inputs that
actually changed, propagate to readers, stop when the queue empties. This is what makes a *fast*
clock affordable, and it is the standard shape for digital simulation for exactly that reason.

**Test:** the existing `CircuitFuzzTest` is the safety net this phase was waiting for — 1 500
random nested topologies × 32 input combinations, checked against an independent evaluator. Any
optimisation that changes an answer gets caught by construction. Extend it to compare
*compiled* against *naive* as well.

### Phase 2 — A clock, and a machine that runs faster than the world

A `CLOCK` part: no input pads, toggles its own output on an interval, built with `sourceUpdate()`
from day one (rule 58's lesson — a source that caches is a source that lies).

Then the real piece: **internal stepping**. A plate whose circuit contains a clock runs *N* settle
steps per game tick rather than one per five, publishing only the settled result. `N` is
configurable on the part and visible to the player, because it is the machine's speed and speed is
the thing they will want to tune. This is where Phase 1.3 pays for itself: 20 steps per tick over
a 10 000-gate machine is unaffordable by sweeping and routine by dirty queue.

**Test:** a gametest asserting a clocked counter advances by the stated number of counts in one
second of game time — the first genuinely autonomous circuit in the mod.

### Phase 3 — Memory as chips, because 14 000 hand-placed gates is not a game

Write `design/memory-chips.md` first (rule 8). A `RAM` part and a `ROM` part with the real
74-series shape: address pads, data pads, write-enable, clock. Contents live in a byte array on the
part, saved with it.

**This is not a shortcut, it is the realistic answer.** No one etches their own RAM; they buy the
chip and wire it up. Building sixteen bytes out of latches once, to learn what a memory cell *is*,
stays entirely possible and is worth a JEI page — but a machine's actual working memory is a
component, exactly as it is on every real board.

**Correction, made in flight: `ROM` was never built and never will be.**
[memory-chips.md](memory-chips.md) §4 deferred it with a stated condition — that a ROM is only
meaningful once an assembler exists to put something in it. [processor.md](processor.md) §5.2 meets
that condition and finds the answer is *not needed*: the processor holds its own program, so a
separate ROM chip would be a second place a program can live and a second thing to keep in step with
the assembler, for no capability the code editor does not already give. This line is closed, not
outstanding.

### Phase 4 — Buses, because sixteen address lines is sixteen hand-routed runs

An 8- or 16-line bus laid as one gesture, and landed on a chip's address pads as one gesture. Every
connection between CPU and memory is a bus; doing them one pixel-run at a time multiplies the
build's labour by eight before anything interesting has been wired.

**Designed in full in [bus.md](bus.md)** — including the two facts already in the code that decide
its shape (a lane's offset survives corners for free; every multi-pad part in the set is already
pitch 2, which fixes the width at eight), and the one thing it deliberately does not add: a bus is a
gesture that leaves ordinary traces, never an object anything stores.

### Phase 5 — Display, then an honest framebuffer

The display redesign already scoped in `PLAN.md` (serial shift-register protocol, part-scale not
block-scale, 2–3 lines instead of eight raw address terminals) lands first — a real 74HC595/MAX7219
shape, which is what a player would actually reach for.

Then the thing being asked for as "видеокарта", named honestly: a part that **reads a region of
RAM and draws it**. That is precisely what a framebuffer video card is, and it is the piece that
turns "the machine computes" into "the machine shows me something". No parallel GPU — that word
would be dressing up something it isn't.

**Designed in full in [display.md](display.md), which corrects both paragraphs above.** The serial
shift register is the right real-hardware shape and the wrong answer *here*: a real `595` shifts at
megahertz, but this wire layer moves one bit per pad per refresh, so a serial frame costs 16 seconds
(§1.1) — and Phase 4's ribbons removed the pin-count problem that made serial attractive in the
first place. And a part that scans *somebody else's* RAM is genuinely out of reach: 64 bits in one
refresh would need 64 input pads. So the framebuffer **holds its own VRAM and draws it** — which is
`RAM`'s exact interface with a screen on it, is what integrated graphics really does, and reuses
`MemoryLogic` and the already-synced `WirePart.memory` field whole.

### Phase 6 — Programs, which is the actual goal

A ROM chip is only as good as the ability to put something in it. An in-game assembler: text in,
machine code out, burned to a `ROM` part. Written against the reference machine's instruction set
so the two cannot drift apart, with errors that name the line.

**This is what "делать программы на таком компе" cashes out to.** Without it, a program is entered
by hand-toggling switches — which is authentic to 1975 and is not something anyone does twice.

### Phase 7 — Ship a reference machine that works

A documented, known-good 8-bit design — instruction set, block diagram, and the chips it is built
from — as JEI pages and a build guide. Designing an ISA from nothing is a much harder and much less
fun problem than building one that is specified, and a player who wants to design their own is not
blocked by the existence of a worked example.

**Phases 6 and 7 are designed together in [processor.md](processor.md), because they cannot be
separated**: the assembler is defined against the ISA and the reference machine *is* the ISA plus
the chips, so building either first would be the drift Phase 6 already warns about. That document
also settles the one question this roadmap never asked — whether the CPU is built from plates — with
pin arithmetic rather than taste: a plate has five outputs (`Circuit.OUTPUTS`), addressing the `RAM`
chip needs ten, so a plate-built CPU **cannot reach memory at all**. It is a chip, for a stronger
version of the reason Phase 3 already made RAM one. The gate tier keeps everything it is good at and
supplies the reference machine's own glue (processor.md §1.3).

---

## 3. Order, and why this one

Phase 1 first because everything after it is affordable only once the simulator stops re-deriving
the world four times a second, and because it is the largest single win available for the least
risk. Phase 2 next because a machine that cannot be clocked faster than the world cannot run a
program at all, however cheap its gates have become. Phases 3–4 next because they are the two that
remove hand-labour by an order of magnitude each, and hand-labour is the binding constraint
(§1.3). Phases 5–7 last because they are what the machine is *for*, and they are worth nothing
until it exists.

## 4. Test plan (rule 12 — written before the tests)

Written now, before Phase 1's code, because that is the only time "written before the tests" is
true. Scoped to Phase 1 — the phase actually being built — not the whole roadmap: Phases 2–7 get
their own test plans when each is designed in the detail Phase 1 has here, the same way this
document itself was specified before being built.

| Enumerate | Rows |
|---|---|
| **Variants** | a leaf circuit with no subcircuits (the early-return path); a circuit nested one level; nested four levels (the counter's own depth); a circuit with a feedback loop at the top level; a loop nested inside a subcircuit; a circuit right at `MAX_NODES`; the same circuit asked for its flat form twice in a row; the same circuit edited (`withNode`/`linked`/`removed`) and asked again |
| **Player behaviours** | opens the editor and does nothing (a plate that never changes, ticking for an hour); edits a live plate's wiring while it is mounted; nests the same chip twice into one board; builds a chip, saves it, reloads the world, and the plate keeps ticking |
| **World events** | a chunk unloads and reloads with a mounted plate mid-flatten cache; a plate's circuit is replaced via `withCircuit` (a genuinely different circuit arriving under the same `WirePart`); two `Circuit` instances that are `.equals()` but not the same object (one just loaded from NBT, one still in the editor) |
| **Expected** | `flattened()` returns the *same object* (`==`) on a second call with no edit between; it returns a *different, correctly re-derived* result the instant an edit produces a new `Circuit` instance; two equal circuits stay equal whether or not either has ever been flattened; `evaluateStateful` over the compiled form agrees with the existing record-based form on every case `CircuitFuzzTest` already generates; a dirty-queue settle reaches the identical fixed point a full sweep reaches, on every looped circuit already in `CircuitTest` |

**The row that matters most:** *the cache must never be visible to anything that asks "is this the
same circuit."* A cache that leaks into `equals()` would make a plate stop matching its own saved
form the instant something happened to read its output first — silent, and exactly the shape of
bug this project's own history keeps producing (rule 63's addendum, rule 61). This is why
`flattenedCache` is excluded from `equals`/`hashCode` by construction, not by convention, and why
the NBT/network round-trip gametests (`aNestedSubcircuitSurvivesBeingSaved`,
`aFivePinNestedPlateWiresThroughARealMacroPlate`) are the ones this phase must not break, not new
ones — they already assert `reloaded.equals(outer)` after a `flattened()` call has run.

**The second:** *a compiled or dirty-queued evaluator is worth nothing if it is merely fast.*
`CircuitFuzzTest` already carries 1 500 random topologies × 32 inputs against an independent
reference; the correct move is widening that harness to a third evaluator (compiled) rather than
inventing a separate correctness test that could quietly drift from it.

### Mutations planned (rule 12 — a test never seen failing is unverified)

| Mutation | Must go red |
|---|---|
| `flattened()` never writes `flattenedCache` (always recomputes) | `assertSame(c.flattened(), c.flattened())` |
| `flattenedCache` is written even on the `!hasSubcircuits()` early-return path, then never cleared | a leaf-circuit identity test — must already trivially hold, so this mutation is a canary for "the field is being touched somewhere it shouldn't be" |
| `equals()`/`hashCode()` are switched back to including every field (record-generated) | the NBT round-trip gametests, the instant `flattened()` runs before the comparison |
| `withNode`/`withOutput`/`removed`/`linked` are changed to mutate `nodes`/`outputs` in place instead of returning a new `Circuit` | the *edit invalidates the cache* test — the old flat form would keep answering |
| `CompiledCircuit.read()`'s `OFF` sentinel returns `true` instead of `false` | `CircuitFuzzTest`'s compiled-vs-naive comparison, and `CircuitTest`'s compiled-counter test |
| `CompiledCircuit`'s input-pin encoding is off by one (`-source.pin()` instead of `-(source.pin()+1)`) | both of the above |
| `CompiledCircuit` ignores a `NOT` gate's second (unused) input incorrectly, reading garbage instead of it being inert | the single-input-gate case already generated by `CircuitFuzzTest`'s random topologies |
| Dirty-queue settling only propagates one hop instead of following every reader | a chain-of-gates test where a change at the front must reach the back |
| Dirty-queue settling never re-seeds a gate that reads itself (a latch) | every existing RS-latch and D-latch test in `CircuitTest` |

### Phase 2 test plan (rule 12 — written before the code)

| Enumerate | Rows |
|---|---|
| **Variants** | a plate with no clock wired to any input (unchanged, single-step behaviour); a plate with a clock wired to its own clock pin; a clock wired but the plate not yet refreshed even once (mount-time default `held`); two clocks wired to two different pins of the same plate; a clock's own output read directly, wired to nothing |
| **Player behaviours** | places a clock and never touches it again; wires a clock into a counter's clock line the same way a button was wired before; reads the clock's own state through the goggles readout mid-blink |
| **World events** | a world with a clocked plate saved and reloaded (gate state across a save, same as any stateful plate already had to survive); a clocked plate's chunk unloads and reloads mid-count |
| **Expected** | a clock with nothing wired to it still blinks over real time on its own; a plate driven by a clock advances by `INTERNAL_CYCLES_PER_REFRESH` (mod the counter's own width) every single refresh, with **zero player interaction** anywhere in the test; a plate with nothing clock-driven behaves exactly as it did before this phase — one step per refresh, unchanged |

**The row that matters most:** *the plate's own published output only ever updates once per
refresh, same as always — what changes is how much internal progress happened before that one
publish.* This is why the assertion in the autonomous-counter test is a **delta between two
consecutive refreshes**, not a raw count: the claim is specifically "one refresh advances the
count by a hundred, not by one," and a delta is the only form of that claim a test can check
without also depending on the counter's own arbitrary power-on value (the same reasoning the
button-driven counter test already established).

**The second, found while writing the test, not before:** a hundred is a bad choice if it happens
to be a multiple of whatever counter width is being tested against — a 4-bit demo counter fed
exactly sixty-four internal pulses per refresh would land back on the identical low nibble every
single time, and the test would read as "nothing happened" while sixty-four real pulses had. Named
explicitly in `WireTicker.INTERNAL_CYCLES_PER_REFRESH`'s own javadoc, not just fixed silently.

**Correction, found for real after this shipped (PLAN.md rule 64): the concern above was right and
the number chosen did not actually satisfy it.** `gcd(100, 16) = 4`, not 1 — "not a multiple of 16"
is a strictly weaker claim than "coprime with 16," and 100 satisfied the first while failing the
second. The player-visible result was not a frozen counter (which the paragraph above was written
to prevent) but a counter that visibly counted — by four every refresh — while only ever passing
through four of its sixteen values, forever. The test this section describes never caught it because
it checked the step against the same constant the bug lived in, not against the property a player
actually watches for. Fixed to 101 (prime, coprime with every counter width, not only 16-wide ones);
the real guard is `aClockDrivenCounterEventuallyVisitsEveryValue` in §5, which checks that every one
of the sixteen values actually turns up rather than trusting the step's own arithmetic. Full account
in PLAN.md rule 64, including the constant's history at both wrong values.

### Mutations planned (Phase 2)

| Mutation | Must go red |
|---|---|
| `WireSignal.clockDrivesPad` always returns `false` | `scenario_a_clocked_counter_counts_without_any_player_at_all` |
| `WireTicker.steppedInternally` only runs one cycle instead of `INTERNAL_CYCLES_PER_REFRESH` | the same test |
| `WireTicker.clocked`'s phase computation is broken (always low, or always high) | `scenario_a_clock_toggles_on_its_own_over_real_time` — and, tellingly, **not** the autonomous-counter test, since internal stepping synthesizes its own phase and never reads the clock's real one once it has detected the wiring |

## 5. Mutations run

| Mutation | Went red |
|---|---|
| `flattened()` never writes `flattenedCache` | `CircuitTest.flattenedOnANestedCircuitReturnsTheSameObjectEverySubsequentCall` |
| `equals()` widened to compare `flattenedCache` too | `CircuitTest.twoEqualCircuitsStayEqualAfterOnlyOneOfThemIsFlattened` — **on the first attempt this test used a leaf circuit and stayed green through the mutation**, because a leaf never populates the cache at all (`flattened()`'s early-return path hands back `this`); fixed to nest one plate inside another before the mutation was re-run, which is the whole reason this section exists rather than a checkbox that says "wrote a test" |
| `CompiledCircuit.read()`'s `OFF` sentinel returns `true` | both `CircuitFuzzTest.flattenedAndCompiledAgreeWithNaiveEvaluationAcrossRandomAcyclicCircuits` and `CircuitTest.theSameCounterCountsIdenticallyThroughCompiledCircuit` |
| `CompiledCircuit`'s input-pin encoding off by one | the same two tests |
| Same-pass forward propagation removed (every reader deferred to the next pass, none re-checked immediately) | **only** `CircuitFuzzTest.compiledSettlingMatchesTheObjectGraphEvaluatorAcrossRandomCyclicCircuitsAndSteps` — every hand-built latch/counter test in `CircuitTest`, including the width-generalised counter, stayed green through this mutation. The random fuzz found a real scheduling divergence the hand-picked circuits never happened to trigger, which is the entire reason 1.3's design doc section above insisted on it rather than trusting the existing fixtures alone |
| Dirty propagation to readers removed entirely (a gate never gets re-checked after a source it reads changes) | both `CircuitFuzzTest.compiledSettlingMatchesTheObjectGraphEvaluatorAcrossRandomCyclicCircuitsAndSteps` and `CircuitTest.theSameCounterCountsIdenticallyThroughCompiledCircuit` |
| `WireSignal.clockDrivesPad` always returns `false` | `scenario_a_clocked_counter_counts_without_any_player_at_all` — falls back to single-step behaviour, and the count moves by one instead of a hundred |
| `WireTicker.steppedInternally` runs one cycle instead of `INTERNAL_CYCLES_PER_REFRESH` | the same scenario |
| `WireTicker.clocked`'s phase computation forced to always-low | `scenario_a_clock_toggles_on_its_own_over_real_time`, and confirmed **not** caught by the autonomous-counter test, exactly as Phase 2's test plan predicted — internal stepping never reads the clock's own real phase once it has found the wiring |
| `INTERNAL_CYCLES_PER_REFRESH` reverted from 101 to its original, real-world-shipped value of 100 | `aClockDrivenCounterEventuallyVisitsEveryValue` — the counter visibly stopped expanding past `{0, 3, 7, 11, 15}`, five values, confirming this is genuinely what a player watching the wall saw. **Not** caught by `aClockedCounterCountsWithoutAnyPlayerAtAll`, which stayed green throughout — the step formula it checks is computed from the same constant under test, so it cannot fail regardless of what that constant is. PLAN.md rule 64 has the full account. |

The "reader > i vs. reader <= i, two arrays" scheme originally planned above turned out to be more
machinery than the property needs: a single `dirty[]` array that persists across passes reproduces
the identical schedule with no branch and no merge step, since a bit already set stays set until the
ascending sweep's own next visit to that index — later this pass if the sweep hasn't reached it yet,
next pass if it has. Simplified, then re-run against every mutation above to confirm the simpler
version still catches all of them before it replaced the two-array one.

**Phase 2's own honest gap, not hidden:** `INTERNAL_CYCLES_PER_REFRESH` is one fixed constant for
every clocked plate in the game. The design section above calls for player-configurable speed;
what shipped is the mechanism that makes configurability meaningful later (internal stepping keyed
off pad detection) without the UI to tune it yet — see Phase 2's own build notes for why that was
deferred rather than rushed into the same pass as a new part type, a new `WireSignal` traversal,
and a new settling algorithm.

## 6. What this plan does not claim

- **Not a modern CPU.** 8-bit, no pipeline, no virtual memory. Named in §1.4 and meant.
- **Not gate-level RAM at scale.** §1.3's arithmetic is the reason, and it is arithmetic, not
  preference.
- **Not a GPU.** A framebuffer that reads RAM and draws it, called what it is.
- **Not free.** A SAP-1-class machine is a hundred boards even with every phase here landed. The
  plan removes the impossible parts; it does not remove the project.
