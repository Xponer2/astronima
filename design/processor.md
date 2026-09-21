# Plan — The processor, its instruction set, and the programs you write for it

> Re-read [PLAN.md](../PLAN.md) rules 1–63 first, plus [computer.md](computer.md) (the roadmap —
> this document is its Phases 6 *and* 7, together, and §1 below explains why they cannot be
> separated), [memory-chips.md](memory-chips.md) (the precedent this follows, and §4's ROM deferral
> which this resolves), [display.md](display.md) (§3's refresh-rate wall, which sets this machine's
> real speed), and [bus.md](bus.md) (what makes it wireable at all).

Status: **built and gametested.** ISA + `Assembler` + `Machine` (`sim/processor`, Minecraft-free),
the `PROCESSOR` part, the code editor, and `theReferenceMachineDrawsABarFromItsSwitches` (Phase 7's
gametest — see PLAN.md rule 65 for the bug that blocked it and how it was found). **§9's mutation
table is the one real gap left** — not yet run; that is genuinely open, not stale. Status line found
stale while auditing design docs for `design/progression-economy.md`.

Asked for, in the player's own words: *"хочу пушнуть прям в процесор"*, *"чтобы в итоге делать
програмы на таком компе"*, and now *"я хочу уже побыстрее закончить електронику"* — which is a real
design input, not just scheduling: it argues against a phase that takes ten more documents to land.

---

## 1. Phases 6 and 7 are one document, and the CPU is a chip. Here is the arithmetic.

[computer.md](computer.md) Phase 6 says the assembler is *"written against the reference machine's
instruction set so the two cannot drift apart."* Phase 7 says the reference machine is *"a
documented, known-good 8-bit design — instruction set, block diagram, and the chips it is built
from."* **Neither can be built first**: the assembler needs the ISA, the machine *is* the ISA plus
the chips. Splitting them into two documents would be the drift the roadmap already warned against,
so they are one.

### 1.1 A plate-built CPU cannot reach memory — this is a wall, not a chore

`Circuit.INPUTS = 5` and `Circuit.OUTPUTS = 5`. Those are not tunable knobs; they are the pin count
of the physical `MACRO_PLATE` part, and every nested subcircuit is throttled to the same five in and
five out at every level (`Circuit.Node.pins`).

Count what a CPU must *drive* to use the `RAM` chip this mod already ships:

| Line | Count |
|---|---|
| address `a0`–`a3` | 4 |
| data `d0`–`d3` | 4 |
| write enable `we` | 1 |
| clock `clk` | 1 |
| **total outputs required** | **10** |

**A plate has five.** Time-multiplexing address and data onto shared lines — genuinely what the
8086 did — still needs four shared lines plus a latch-enable plus `we`, which is six. Still over.

And the gate budget confirms it from the other side: `Circuit.MAX_NODES = 8`, so a plate holds
eight nodes. A minimal accumulator machine (8-bit PC with increment, accumulator, ALU with carry,
instruction decode, control sequencing) is roughly 200–400 gates, which is three to four levels of
nesting — every one of them squeezed through a five-pin interface that a datapath eight bits wide
does not fit through even once.

So a CPU built from plates is not *tedious*, the way [memory-chips.md](memory-chips.md) §1 found
hand-built RAM to be. **It is not expressible.** That is a stronger fact than the labour argument
that already justified making RAM a chip, and it points the same way.

### 1.2 So: buy the chip — the same move, for the same reason, stated once more

`memory-chips.md` §1: *"Nobody etches their own RAM; they buy the chip."* Nobody etches their own
CPU either. A `PROCESSOR` part whose instruction set is implemented in Java is exactly as honest as
a `RAM` part whose sixteen cells are a `long` — and it is the only version of this that exists.

### 1.3 What this does **not** do: retire the gate tier

The plate/gate tier is not being replaced or apologised for. It keeps everything it is good at, and
the reference machine in §6 leans on it:

- Counters, registers, adders, decoders, latches — the whole path the counter tutorial already
  teaches, unchanged and still the honest way to learn what a machine is made of.
- **The glue around the processor is plate-built**: address decoding for a second framebuffer tile,
  a strobe divider, an input debouncer, a bar-graph driver. That is what discrete logic is *for* on
  a real board that already has a microcontroller on it.
- Anyone who wants to build a 4-bit machine entirely from gates still can — the counter *is* one,
  and the pin wall only bites when you try to address external memory.

The honest summary for the JEI page: **gates are how you build logic; the processor is how you run
programs.** Two different verbs (rule 8), not a ladder where the top rung deletes the others.

## 2. The chip

### 2.1 A microcontroller, not a bare CPU

The part holds **its program, its memory, its registers and its I/O on one die** — which is what a
microcontroller is (an ATtiny, a PIC), and is forced by the same bandwidth fact
[display.md](display.md) §3 already established: a part cannot fetch an instruction from an external
chip without spending a whole refresh on it, so an external program store would cap the machine at
four instructions a second no matter how fast its core ran.

| | |
|---|---|
| Data width | 8 bits |
| Memory | 256 bytes, unified — program and data in one space, von Neumann |
| Registers | `A` (accumulator, 8-bit), `PC` (8-bit) |
| Flags | `Z` (zero), `C` (carry) |
| Housing | 12×12, fourteen pads — the same footprint and pad count as `RAM`, so the board keeps one chip scale |

256 bytes is the whole of an 8-bit address space and it is not a placeholder: a program that draws
to the framebuffer, counts, branches and loops fits in well under a hundred bytes.

### 2.2 Pads — three 4-bit ports and two control lines

| Pad | Direction | Count | Meaning |
|---|---|---|---|
| `p0`–`p3` | out | 4 | output port 0 — the low nibble the last `OUT 0` latched |
| `q0`–`q3` | out | 4 | output port 1 — likewise for `OUT 1` |
| `i0`–`i3` | in | 4 | input port 0 — what `IN 0` reads |
| `stb` | out | 1 | strobe: pulses high for exactly one refresh when `STROBE` executes |
| `run` | in | 1 | high to execute; low holds the machine halted and resets `PC` on the next rise |

Fourteen pads, and **every 4-bit group is four collinear pads at pitch 2**, so a 4-lane ribbon
([bus.md](bus.md)) lands a whole port in one gesture. That is not a coincidence to be discovered —
it is why the ports are four bits wide rather than eight, and it is the payoff for building Phase 4
before this.

**Why three ports and a strobe is exactly enough to drive the framebuffer:** `p0`–`p3` → the
screen's `a0`–`a3`, `q0`–`q3` → its `d0`–`d3`, `stb` → its `clk`, its `we` tied to a closed switch.
Two ribbons and two short runs, and the machine can draw. That is the whole reference machine's
video wiring (§6).

## 3. The instruction set

One byte of opcode, then zero or one byte of operand. Accumulator-based, because that is what fits
one 8-bit register file and it is what real machines of this size did (6502, 8080, PIC).

| Opcode | Mnemonic | Bytes | Effect |
|---|---|---|---|
| `00` | `NOP` | 1 | nothing |
| `01` | `LDA #n` | 2 | `A = n` |
| `02` | `LDA n` | 2 | `A = M[n]` |
| `03` | `STA n` | 2 | `M[n] = A` |
| `04` | `ADD #n` | 2 | `A += n`, sets `C`,`Z` |
| `05` | `ADD n` | 2 | `A += M[n]`, sets `C`,`Z` |
| `06` | `SUB #n` | 2 | `A -= n`, sets `C` (borrow), `Z` |
| `07` | `SUB n` | 2 | `A -= M[n]` |
| `08` | `AND n` | 2 | `A &= M[n]`, sets `Z` |
| `09` | `OR n` | 2 | `A \|= M[n]`, sets `Z` |
| `0A` | `XOR n` | 2 | `A ^= M[n]`, sets `Z` |
| `0B` | `NOT` | 1 | `A = ~A`, sets `Z` |
| `0C` | `INC` | 1 | `A++`, sets `C`,`Z` |
| `0D` | `DEC` | 1 | `A--`, sets `C`,`Z` |
| `0E` | `SHL` | 1 | `A <<= 1`, top bit into `C` |
| `0F` | `SHR` | 1 | `A >>= 1`, bottom bit into `C` |
| `10` | `JMP n` | 2 | `PC = n` |
| `11` | `JZ n` | 2 | `PC = n` if `Z` |
| `12` | `JNZ n` | 2 | `PC = n` if not `Z` |
| `13` | `JC n` | 2 | `PC = n` if `C` |
| `14` | `JNC n` | 2 | `PC = n` if not `C` |
| `15` | `OUT p` | 2 | latch `A`'s low nibble onto port `p` (0 or 1) |
| `16` | `IN p` | 2 | `A = ` input port `p`'s four bits (port 0 only) |
| `17` | `STROBE` | 1 | pulse `stb` high for one refresh — **and end this refresh's slice (§4)** |
| `FF` | `HLT` | 1 | stop until `run` goes low and high again |

Assembler niceties, resolved at assemble time and carrying no opcode of their own: `label:`
definitions, `JMP label`, `; comments`, `.byte n` and `.org n` directives, decimal / `0x` hex /
`0b` binary literals.

**Undefined opcodes are a halt with a named reason, never a silent `NOP`.** A machine that quietly
ignores a byte it does not understand turns one bad assembler emit into a program that "just doesn't
work" — the exact failure shape rule 63's whole history is made of.

## 4. Execution: fast inside, four hertz at the pads

The rule, and it follows directly from [memory-chips.md](memory-chips.md) §3 rather than being a new
invention:

1. Each `WireTicker` refresh, the processor executes up to `INSTRUCTIONS_PER_REFRESH` instructions
   against its own memory and registers — pure internal work nothing outside can observe mid-flight.
2. The slice **ends early** on `STROBE` (the commit point), on `HLT`, or on a jump that would spin
   with no I/O in between (see the runaway guard below).
3. `OUT` and `IN` do *not* end the slice: they read and write latched port state, which is published
   once when the slice ends. Two `OUT`s to the same port in one slice means the world only ever sees
   the second — which is exactly what a real peripheral latching on a strobe sees, not a bug.

So the shape is: **set up the address port, set up the data port, `STROBE`** — one bus cycle per
refresh, four a second. Compute between strobes is effectively free.

**The numbers, stated plainly so nobody has to discover them:**

| | |
|---|---|
| Instructions per second, no I/O | `INSTRUCTIONS_PER_REFRESH` × 4 (≈ 256/s at 64) |
| Bus cycles (strobes) per second | 4 |
| Full 8×8 framebuffer redraw | 16 strobes ≈ **4 seconds** |
| One nibble changed on screen | 1 strobe = **0.25 s** |

Four seconds for a full frame is the identical number [display.md](display.md) §3 already committed
to, arrived at independently from the other end. That agreement is the sign the two designs share
one honest model of the machine rather than two hopeful ones.

**The runaway guard.** A program with an infinite loop and no `STROBE` would burn its whole
instruction budget every refresh forever. That is not a crash and not a bug — it is a program the
player wrote — so the budget simply expires, the slice ends, and the readout says *"running, no I/O
in the last N refreshes."* The chip never blocks a tick, because the budget is a hard count and not
a timeout.

## 5. Writing programs: the editor, and where ROM went

### 5.1 A code editor on the chip, exactly like the plate's schematic editor

Right-click the processor and a screen opens with the program source in it — the same shape
`CircuitEditorScreen` already establishes for `PLATE` (screen on the client, edit shipped to the
server as a payload, applied to the `WirePart` at a named address). `CircuitPlatePayload` is the
model for `ProcessorProgramPayload`; the multi-line text field extends the vanilla `EditBox` the
rename field already introduced.

**Save assembles.** Errors are refused with the line number and the reason (*"line 7: `JMP` needs a
label or an address"*), the program on the chip is left as it was, and nothing half-assembled ever
reaches the machine.

### 5.2 ROM is resolved by not building it

[memory-chips.md](memory-chips.md) §4 deferred ROM with a stated condition: *"Phase 6's assembler is
what makes 'write a program in, then treat it as fixed' a real distinction... building ROM before
that exists means building it twice, once wrong."*

The condition is now met, and the honest answer is that **the processor's own program store is the
ROM**. A separate ROM chip would be a second place a program can live and a second thing to keep in
sync with the assembler, for no capability the editor does not already give. §4's deferral is
therefore closed as *not needed*, not as *still pending* — and `computer.md` Phase 3's ROM line
should be struck rather than left looking unfinished.

### 5.3 New state on `WirePart`, following the pattern twice established

| Field | Why |
|---|---|
| `program` (String) | the assembly source. Source rather than assembled bytes, so re-opening the editor shows what was written; assembly is cheap and re-run on load |
| `machine` (byte[] or packed) | 256 bytes of memory, `A`, `PC`, `Z`, `C`, and the halted flag — the running state, reset when `program` changes |

Both `optionalFieldOf` with empty defaults in NBT and appended to the hand-written stream codec —
the identical backward-compatible move `name` and then `memory` already made, so every part saved
before this loads as a chip with no program in it, which is what an unprogrammed chip honestly is.

## 6. The reference machine (Phase 7)

Not new mechanics — a documented, known-good build, which is the whole of what Phase 7 asked for.

```
  [CLOCK] ──stb─┐                     ┌─ p0..p3 ──4-lane ribbon──> a0..a3 [FRAMEBUFFER]
                │                     │
  [SWITCH]──run─┤    [PROCESSOR]  ────┼─ q0..q3 ──4-lane ribbon──> d0..d3
                │                     │
  [SWITCHES]────┴──> i0..i3           └─ stb ────────────────────> clk
                                                    [SWITCH closed] ──> we
```

Four parts, two ribbon gestures, four short runs. Shipped as:

- **A codex page** with the block diagram above, the pad-by-pad wiring list, and the ISA table.
- **A worked example program** that reads the input switches and draws that value as a bar on the
  screen — short enough to type from the page, and it exercises `IN`, arithmetic, a loop, `OUT`
  and `STROBE`, which is every part of the machine a player needs to see working once.
- **A gametest that builds exactly this** and asserts the screen shows the right picture — so the
  documented machine is a thing the build proves, not a thing the documentation claims.

## 7. Closing out the tier

Named here so "finish the electronics" has an end rather than trailing off:

1. **Supersede `DisplayBlock`.** [display.md](display.md) §4 left the old block alone deliberately.
   Once the framebuffer has shipped, mark its JEI page superseded and remove the block in the
   following pass, with its addressing bug (§1.3 there) never fixed because it was never worth it.
2. **Correct `BACKLOG.md`'s wire section**, which still says a plate cannot remember — stale since
   `evaluateStateful` shipped, and a stale "can't be done" is worse than no note.
3. **Extend the counter tutorial artifact** with the processor: the ISA table, the reference
   machine's wiring, and the example program.
4. **`computer.md` gets its final status pass** — Phases 1–7 marked built, with the two places the
   roadmap was corrected in flight (Phase 5's shift register, Phase 3's ROM) marked as corrections
   rather than quietly edited.

## 8. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants (assembler)** | empty source; comments and blank lines only; every one of the twenty-four opcodes assembled and disassembled back; a forward label; a backward label; an undefined label (must refuse, naming the line); a duplicate label; an operand out of range (`OUT 7`, `LDA #300`); a program longer than 256 bytes; `.org` overlapping earlier output; decimal, hex and binary literals of the same value assembling identically |
| **Variants (machine)** | a program that halts immediately; one that runs the full instruction budget without I/O; `ADD` that carries; `ADD` that does not; `SUB` that borrows; `SHL`/`SHR` moving the bit into `C`; `JZ` taken and not taken; every jump kind; `IN` with all four input pads live and with none; two `OUT`s to one port in one slice; `STROBE` twice in one program; an undefined opcode reached |
| **Player behaviours** | types a program, saves, watches it run; edits it while running (machine state resets, and the readout says so); toggles `run` off and on (halted machine restarts from `PC = 0`); wires the reference machine of §6 and sees the bar move when the switches change; makes a typo and gets a line number rather than a dead chip |
| **World events** | a chunk saves and reloads mid-program — `program`, memory, `A`, `PC` and the flags all survive, or the machine silently restarts and the player's running state is gone; a part saved before this field existed loads as an unprogrammed chip; the chip is mined and re-placed (fresh, unprogrammed — a program does not ride the item) |
| **Expected** | assembled bytes match a hand-computed encoding for every opcode; the machine's arithmetic matches hand-computed results including both flags; exactly one strobe per refresh; port pads show the last `OUT` before the strobe; a refused assembly leaves the previous program untouched and running |

**The row that matters most:** *the assembler and the machine must agree about every opcode.* They
are the one pair in this design that can drift silently — a wrong encoding assembles cleanly, runs,
and produces a wrong answer with nothing to point at. So the sharpest test is not "does `ADD` work"
but a **round trip over the whole table**: assemble every mnemonic, execute it against a hand-built
expected state, and separately assert the byte it produced. `computer.md`'s own `CircuitFuzzTest`
proved the value of testing a table exhaustively rather than sampling it; this is the same move for
an instruction set.

**The second:** *a refused program must change nothing.* A failed assemble that half-writes the
chip, or that wipes the running program, turns a typo into lost work — and the player's own words
for this tier's worst failures have always been about things that silently stopped working.

### Mutations planned (rule 12 — a test never seen failing is unverified)

| Mutation | Must go red |
|---|---|
| One opcode's byte value changed in the assembler only (not the executor) | the whole-table round trip — and *only* that test, which is the point |
| `ADD` sets `C` on `> 0xFF` changed to `>= 0xFF` | the carry-boundary case (`0xFF + 0x00`) |
| `SUB`'s borrow flag inverted | the borrow case, and any program that branches on `JC` after `SUB` |
| `Z` set from the operand rather than from the result | `LDA #0` followed by `INC` — result non-zero, operand zero |
| `SHL` loses the shifted-out bit instead of putting it in `C` | the shift-into-carry case |
| Slice does not end on `STROBE` | the "exactly one strobe per refresh" assertion, and the reference-machine gametest (the screen would fill in a single tick instead of over four seconds) |
| `OUT` publishes immediately instead of latching until the slice ends | two-`OUT`s-to-one-port; the world would see the first value |
| Undefined opcode treated as `NOP` | the undefined-opcode halt test |
| `PC` not reset when `run` rises after a halt | the toggle-`run`-off-and-on scenario |
| `machine` state not persisted | the save/reload scenario |
| `program` not persisted | the same, one field over — and the editor would reopen empty |
| A refused assembly clears the stored program | the refused-assembly scenario |
| Instruction budget removed (loop until `STROBE`) | a no-I/O infinite loop must still return within one tick; without the budget the server hangs, which is the one failure a test has to catch before a player finds it |

## 9. Mutations run

*(to be filled in when built — rule 12)*
