# Plan — RAM: a chip, not fourteen thousand hand-placed gates

> Re-read [PLAN.md](../PLAN.md) rules 1–63 before working from this, and [computer.md](computer.md)
> §1.3 (the arithmetic this pays off) and Phase 3 (the one paragraph this expands).

Status: **specified here, built in this pass.**

---

## 1. What this is, in one sentence

A `RAM` part: sixteen 4-bit cells, addressed and read combinationally, written on a clock edge —
the real shape of a synchronous SRAM chip (a 74189/6116 family part), sized to the machine this mod
already builds rather than to a byte a general-purpose computer would want.

**Why sixteen cells of four bits, not more.** Every machine already in this codebase — the counter,
the register, the adder — is 4-bit, and a 4-bit program counter naturally addresses exactly sixteen
cells. This is not a limitation stated apologetically; it is the address space that matches the
class of machine `computer.md` §1.4 already committed to. A wider RAM is a real, straightforward
extension once a wider machine exists to want one — nothing here is 4-bit by an accident that would
need revisiting, only by the same choice the rest of the roadmap already made.

**Why a chip, and not a build.** `computer.md` §1.3 did the arithmetic: 256 bytes of latch-built
RAM is ~14 000 gates, ~1 750 boards. Nobody places 1 750 boards. Sixteen nibbles built from real
D-latches stays entirely possible, teaches what a memory cell *is*, and is worth a JEI page — but it
is not what a working machine's memory is built from, on this board or any real one. Nobody etches
their own RAM; they buy the chip.

## 2. The part

### 2.1 Pads — sixteen bits addressed, four written, four read, two controlled

| Pad | Direction | Count | Meaning |
|---|---|---|---|
| `a0`–`a3` | in | 4 | Address, LSB first — which of the sixteen cells |
| `d0`–`d3` | in | 4 | Data in, LSB first — what to write |
| `we` | in | 1 | Write enable — a write only happens if this is live *at the clock edge* |
| `clk` | in | 1 | Clock — the write happens on the rising edge, not while held |
| `q0`–`q3` | out | 4 | Data out, LSB first — the addressed cell's current contents, always live |

Fourteen pads is more than any part in the set so far (`MACRO_PLATE`'s ten was the previous high),
and the housing is sized for it honestly rather than pretending it is gate-sized: 12×12, distributed
across all four edges (address left, data-in top, data-out right, controls bottom) rather than
piled onto one — a real chip's pins run around the whole package, not just two sides, and a real
RAM chip earns being the biggest thing on the board the same way `MACRO_PLATE` already does.

### 2.2 Read — always live, no clock needed

`Q` is combinational: it always shows the addressed cell's current contents, the instant the
address changes, exactly like a real SRAM with its output enable tied active. There is no reason to
gate it — a bus conflict is a wiring mistake the player can see and fix, not a hazard the chip needs
to protect against, and a `PLATE`'s own outputs already work the same way (§2.4's own precedent).

### 2.3 Write — edge-triggered, on purpose, for the same reason the counter is

A level-sensitive write (write continuously while `we` is high, the way a bare D-latch is
transparent) has exactly the hazard `computer.md`'s whole prior session already found the hard way:
whatever drives `d0`–`d3` is very often itself downstream of what this chip is about to write,
directly or through an ALU, and a transparent write turns that into the identical `Q = Q + 1`
instability rule 63 traced through a bare latch. Edge-triggered means the write happens once, at
the instant `clk` transitions low→high, using whatever `we`/`d0`–`d3` read *at that instant* — the
same discipline the master-slave flip-flop already established, applied here instead of rebuilt
from raw gates because a byte array is not something `Circuit`'s gate model can express at all.

**Detecting the edge** needs one bit of memory this part did not have before: was `clk` high as of
the *previous* refresh. `WirePart.held` already exists and is unused for every type except the ones
a player operates by hand or a `CLOCK` blinks — reusing it here as "was the clock line high last
time this was asked" is the same kind of per-type reinterpretation `CLOCK` itself already gave it
(`computer.md` Phase 2), not a new field for a one-bit question.

### 2.4 Storage — sixteen nibbles, one `long`

Sixteen cells of four bits is exactly sixty-four bits: one `long`, four bits per cell, packed low
cell first. Persisted on `WirePart` the same way a plate's `gateState` already is — a new field,
`memory`, `optionalFieldOf("memory", 0L)` in NBT so every part saved before this exists still loads
(reading as a chip full of zeroed cells, which is what a RAM chip that has never been written to
honestly is), appended in the hand-written stream codec the same way `name` was.

## 3. The honest gap: this does not run at the CPU's internal speed, and here is why

`computer.md` Phase 2 made a single plate's own feedback loop settle many pulses internally per
refresh, publishing only the result. **That trick does not cross a wire.** Two separate `WirePart`s
— a CPU plate and a RAM chip sitting next to it — only ever exchange what each published at its
*last* refresh; internal stepping speeds up what happens *inside* one part between refreshes, not
what two parts can say to each other, because the wire network itself is only re-read once per
`WireTicker` refresh regardless of how fast either end is privately spinning.

Concretely: a CPU plate wired to a real crystal can settle a hundred internal register-counter
cycles before its next publish, but if that CPU also reads an *external* RAM chip's `Q` pins as
part of its own logic, it can only ever see the value RAM was showing at RAM's own last refresh —
one memory answer per five ticks, however fast the CPU's own internal loop runs. RAM's own write
is exactly the same shape: one edge check per refresh, not per internal CPU cycle.

**This is not a bug to route around before shipping.** A real CPU's memory access is routinely its
own rate-limiting step — "one memory operation per clock" is not a simplification, it is how memory
actually works on real hardware too, and four memory operations a second (`REFRESH_TICKS`) is
already the difference between "a counter" and "a machine with state it can address." The genuine
fix — folding memory into the same fast internal loop a plate's own circuit gets — would mean
teaching `Circuit` a byte-array-backed primitive alongside its gates, which is a real extension to
the model this document is not proposing here. Named, not hidden, the same way Phase 2 named its
own fixed-rate gap rather than silently shipping less than the roadmap promised.

## 4. ROM: named, not built

`computer.md`'s own Phase 3 line groups ROM with RAM. It is deliberately not built in this pass.
The honest reason: a ROM's whole point is content a player puts there *once*, and the only
mechanism this pass could offer for that is identical to RAM's own wire-based write — meaning a
"ROM" built now would be RAM with a friendlier name and nothing actually preventing a second write.
Phase 6's assembler is what makes "write a program in, then treat it as fixed" a real distinction
rather than a promise with no way to keep it; building ROM before that exists means building it
twice, once wrong. RAM alone already satisfies Phase 3's own reason for existing — a chip a machine
can address and hold state in, instead of a wall of hand-placed latches.

## 5. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | a freshly placed chip, never written (all cells zero); a single cell written once and read back; every one of the sixteen cells written to a distinct value and read back at its own address; the same cell written twice, second value must win; a write attempted with `we` low (must not happen); a write attempted while `clk` is held high without a fresh rising edge (must not repeat); `clk` toggled with `we` low throughout an entire run (must never write) |
| **Player behaviours** | wires a switch bank to address+data, a button to clock, and writes one value by hand; wires a running counter's own output into the address pins and watches `Q` follow it live with no clock involved at all; builds a tiny circuit that would, if this were a transparent write, self-corrupt on the next refresh, and confirms it does not |
| **World events** | a chunk saves and reloads with real data sitting in the sixteen cells — the *whole point* of storage is surviving this; a chip mid-write when the world saves (the pre-edge `held` state must also survive, or the very next refresh could misfire an edge that never happened) |
| **Expected** | `Q` always reflects the currently addressed cell, continuously, with no clock involved; a write only takes when `we` is live at the exact tick `clk` transitions low→high; holding `clk` high never writes twice; every cell is independently addressable and none leaks into another; contents and the pending edge-detection bit both survive a save/reload byte for byte |

**The row that matters most:** *a write that shouldn't have happened is worse than a write that
didn't.* This is the same lesson the level-triggered latch already taught the hard way (rule 63) —
so the sharpest test this phase can have is a circuit shaped exactly like that hazard (data pins fed
from something that changes as a side effect of the write itself) proving the edge-trigger actually
holds the line, not a test that only ever writes once and calls it done.

### Mutations planned (rule 12 — a test never seen failing is unverified)

| Mutation | Must go red |
|---|---|
| Write becomes level-sensitive (`we && clk`, no edge check) | the held-high-never-writes-twice case, and the self-feeding hazard circuit |
| Edge detection reads the *current* `clk` as "previous" instead of the stored `held` bit | every write test — nothing would ever be detected as a rising edge from a cold start, or every tick would falsely read as one |
| Address decode off by one nibble (reads/writes the wrong cell) | the sixteen-distinct-cells test |
| `Q` is only updated on a write, not read live | the "counter drives the address, `Q` follows with no clock" scenario |
| `memory`/edge-detection bit not persisted | the save/reload scenario |

## 6. Mutations run

| Mutation | Went red |
|---|---|
| Write becomes level-sensitive (`clockNowHigh` alone, no comparison against the stored `held`) | `scenario_a_ram_chip_writes_only_on_the_rising_edge`'s own held-high-while-data-changes step — cell 5 changed from 9 to 6 under a held clock, exactly the level-sensitive symptom the test exists to catch |
| Write address off by one cell (`(address + 1) % 16`) | the same scenario's very first read-back — writing to cell 5 and reading cell 5 found nothing there |
| Write-enable ignored (`risingEdge` alone, no `we` check) | the same scenario's final step — a clock edge with `we` open still wrote into cell 10 |

**A real bug found writing the test itself, not the chip:** the first attempt wired all ten
switches (four address, four data, write-enable, clock) with the identical colour. `design/
wire-parts.md`'s own rule — same-coloured runs that end up physically adjacent merge into one
electrical network — applies exactly as hard to a hand-built gametest as to a player's own build,
and with ten lines converging on one twelve-pixel chip's worth of pads, several runs did cross.
The symptom was reading `15` back instead of `9`: two data lines that were never closed were
reading live anyway, merged onto a network a *closed* line elsewhere had made live. Fixed by
giving every line its own colour — the same discipline `aFivePinNestedPlateWiresThroughA
RealMacroPlate` already used for exactly this reason, missed here on the first pass because ten
lines felt like "just a few more" than that scenario's three.
