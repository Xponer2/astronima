# Plan — Commissioning: the player binds the devices

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–17 — rather than recalling them. This document exists
> because of **rule 17**, which was written from it.

Status: **built.** C1–C7 all in. 434 unit tests, 60 gametests, runData clean.
**Owed to `runClient`:** the panel itself — see §6 and PLAYTEST.md.

The decision in §C3 was taken: **option 2, the wrench in a mode.** No new item; clicking a
terminal on the panel arms the wrench in hand for exactly one click. Two things forced by
it, both in §5.

Three things the build changed about this plan, each because writing the code found
something the plan had wrong. They are in §5, not edited into the text above, so the
reasoning stays legible.

---

## 0. What is wrong now

The airlock controller *searches* for its doors, its pump and its tank. `AirlockResolver`
walks outward from the controller and reports one of `NO_CHAMBER, NOT_SEALED,
NEEDS_TWO_DOORS, NO_PUMP, TOO_MANY_PUMPS, NO_TANK`.

Every one of those faults describes **our search**, not the player's build:

| They built | We said | What they heard |
|---|---|---|
| Both doors on the same wall | `needs two doors` | "the game is broken, I can see two doors" |
| A pump shared with the habitat line | `too many pumps` | "I am not allowed to reuse a pump?" |
| A tank a little further along the pipe | `no tank` | "…it is right there" |
| A chamber bigger than the search | `no chamber` | "I built a chamber" |

Reported directly:

> *"при любых обстоятельствах могу дёргать двери и ничего, просто аирлок сразу ломается и
> говорит что у него не две двери… а лучше сделать систему такую чтобы игрок сам настраивал
> всё"*

And they are right. The player knows which door is the outer one; we are guessing at it and
then blaming them for the guess.

## 1. What replaces it

**Commissioning.** The controller has named terminals. The player lands a device on each
one and the panel proves it. This is what the job actually is — a control panel is
commissioned by tagging each device and testing it — so the mechanic and the reality are
the same act.

The airlock panel is already a P&ID (`AirlockScreen` draws `CHAMBER → DOORS → PUMP → TANK`).
Those nodes stop being *things we found* and become **terminals you fill**.

### The loop

1. Right-click the controller → the schematic opens with its terminals, most of them empty.
2. Click a terminal — `OUTER DOOR`, say. The panel closes and that terminal is now *armed*.
3. Right-click the door in the world. It is bound; the panel reopens with it landed.
4. Repeat for `INNER DOOR`, `PUMP`, `TANK`.
5. `SCAN` proposes bindings for anything still empty. Proposals may be wrong; they are
   proposals.

---

## 2. Decomposition

```
C1  Binding model        MC-free: roles, bindings, and what makes one invalid
C2  Persistence          bindings survive save/load and chunk unload
C3  The binding tool     arming a terminal, then clicking a device
C4  Validation           a bound device that cannot do its job, named
C5  Panel                terminals, empty states, faults on the named device
C6  Migration + SCAN     existing airlocks keep working; scan proposes
C7  Guides               JEI and an advancement that teaches commissioning
```

---

## C1 · The binding model

| | |
|---|---|
| **Does what** | Holds `role → BlockPos` for one controller, and answers whether a binding is still valid |
| **Player does** | Nothing directly |
| **Player sees** | Through C5 |
| **Fails how** | A binding whose block is gone, or which never satisfied its role |
| **Proven how** | MC-free unit tests: a role holds one device; the same device cannot fill two roles; clearing a role empties exactly that one |

`sim/airlock/DeviceBinding` — a small MC-free type over an enum of roles and opaque
position longs, so the rules can be tested without a world. **Keep `AirlockCycle`
untouched**: it already takes a `Sense` record and knows nothing about where the gas came
from, which is exactly the seam that makes this change small.

## C2 · Persistence

| **Proven how** | The existing `scenario_airlock_phase_survives_a_reload` extended: bindings survive too, and a bound door broken while unloaded reports as missing rather than crashing |

## C3 · The binding tool

**Decision taken: option 2, the wrench in a mode.** The wrench already rotates blocks on
right-click, it is already "the tool you configure things with", and an airlock that needed
a second item crafted before it would run at all would put a wall in front of the one
machine this tier exists for. Consequences in §5.4.

Options as originally weighed:

1. A new item. Clean, but another thing to craft before an airlock works.
2. **The wrench, in a mode.** Arming a terminal in the panel puts the *wrench* into binding
   mode for the next click. No new item, no new verb to learn, and the wrench is already
   "the tool you configure things with".
3. Click the device bare-handed while armed. Fewest steps, but a bare-hand click is also
   how doors open — it would fight itself.

**Fails how:** arming a terminal and then clicking something that cannot fill the role must
say so at the moment of the click — *"a gas tank cannot be an outer door"* — not silently
do nothing.

## C4 · Validation — the part we keep

Binding is intent; **validity is still ours**, and this is where rule 17's split lives:

| Checked | Fault reads |
|---|---|
| The door touches the chamber volume | `OUTER DOOR — not on the chamber` |
| The two doors are different blocks | `INNER DOOR — same door as the outer` |
| The pump can reach the tank | `PUMP — no route to the tank` |
| The tank is a tank and still exists | `TANK — missing` |
| Nothing else is driving that pump | `PUMP — in use by another controller` |
| Nothing else is driving that door | `OUTER DOOR — in use by another controller` |

Every fault names **a device the player chose**, which is the whole gain: it points at
something they put there on purpose.

**Added later: the last row was missing entirely.** The pump's "in use" check
(`GasPumpBlockEntity#heldBy`) shipped with C4; the door had nothing equivalent —
`DoorLatches`' lease registry recorded only a door's last-renewed tick, never who renewed it,
so two controllers bound to the same physical door both validated clean and fought over its
latch every tick nothing arbitrated between them. Closed with a claim registry in
`AirlockCommissioning` mirroring the pump's `claim`/`release`/`heldBy` exactly, reusing
`Problem.IN_USE` — the same word the player already reads for a contested pump. See
[door-interlock.md](door-interlock.md) §K2.1 for the mechanism; proven by
`scenario_two_controllers_one_door`.

## C5 · Panel

- Empty terminals draw as **empty**, clearly — a dashed outline and `— bind —`, never a
  blank that looks like a loading state.
- A bound terminal shows the device and its offset (`DOOR ⌂ 2E 1U`) so two doors are
  distinguishable without walking to them.
- A faulted terminal is red **on that node**, with the fault beneath it.
- `SCAN` and, per terminal, `CLEAR`.

## C6 · Migration and SCAN

An airlock built before this **must not break**. On first tick with no bindings, run the
existing `AirlockResolver` once and write the result in as bindings. That is the migration
and the `SCAN` button in one piece of code — which is also the argument for keeping the
resolver rather than deleting it.

## C7 · Guides

Rule 17 says the guide is our half of the deal:

- JEI: *"Open the panel. Click a terminal. Click the device. That is all."*
- The advancement for a first cycle becomes an advancement for a **commissioned** airlock.
- The first faulted terminal is itself the tutorial, because it names a device.

---

## 3. Test plan (rule 12 — before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | nothing bound; partly bound; fully bound and valid; bound to a block that is now gone; bound to the wrong kind of block; the same door bound to both roles; two controllers bound to one pump |
| **Player behaviours** | binds in the wrong order; arms a terminal then wanders off; rebinds a role that is already filled; breaks a bound door mid-cycle; presses SCAN on a fully-bound controller; builds an airlock with both doors on one wall (**the build the old resolver refused**) |
| **World events** | save/load with bindings; bound device in an unloaded chunk; bound device replaced by a different block of the same type |
| **Expected** | a cycle runs only when every role is bound and valid; every fault names its device; an unusual-but-correct build works |

**The row that matters most:** *both doors on the same wall must work.* That is a legitimate
build the old resolver rejected, and if it still fails, the change has bought nothing.

**The second:** *breaking a bound door mid-cycle must fail safe and say which door*, not
strand the chamber.

**Mutations planned:** let a role bind any block type → the wrong-kind test goes red; skip
the validity check → the "door not on the chamber" test goes red; drop the migration →
the pre-existing-airlock test goes red.

---

## 4. Deliberate simplifications, named

- **One controller owns its bindings.** No shared device registry. If two controllers want
  the same pump, the second is told it is in use — behaviour that already exists.
- **Roles are fixed per machine.** No user-defined roles; an airlock has exactly four.
- **Only the airlock, for now.** The forge and the retort need no external devices yet.
  When something does — a reactor and its loops — it uses this, and the binding model is
  written to be shared rather than airlock-specific.

---

## 5. What the build changed, and why

### 5.1 The reported bug was not the one this document names

§0 blames the resolver's *search radius* for `needs two doors`. Building the fix found the
actual mechanism, and it is worse than that: `Atmosphere.boundaryMatching` collects the
**solid** blocks bounding a room, and **an open door is not solid.** So the instant a player
pulled a door, that door stopped being on the boundary and the count dropped — which is
exactly the report, word for word:

> *"при любых обстоятельствах могу дёргать двери и ничего, просто аирлок сразу ломается и
> говорит что у него не две двери"*

Both doors were standing right there. We had lost sight of them because they were open.

Commissioning fixes it by construction — a door the player named stays named — but only if
validation does not ask the same question again. So `AirlockCommissioning.touchesChamber`
asks the **room scan** instead: is either half of this door in the chamber's air, or beside
it? An open door merges into the room it was sealing; a shut one abuts it; both are "on the
chamber". A door open during a cycle is then what it really is — a reason the cycle cannot
*start*, named by `AirlockCycle.Fault.DOORS_OPEN`, with the build still whole.

Covered by `scenario_airlock_names_the_device_you_bound`, which opens a door and asserts
both terminals stay clean, then shuts it and asserts the panel comes straight back.

### 5.2 Two of §C4's checks were dropped, and dropping them was the right call

§C4 lists *"the pump can reach that tank"* and, by implication, that the pump draws from the
chamber. Both were written, and both were removed before they shipped. **Reachability is not
a property of the build — it is the current position of every valve on the line.**

A player who shuts a valve would have been told their *pump binding* was wrong. That is a
lie: the pump is exactly where they put it and the pipe is right there. Worse, it is a
commissioning fault, so it resets the cycle instead of stalling it — which would have
silently gutted `scenario_airlock_shut_valve_stalls_not_hangs`, the one test that ties the
valve to the airlock after the valve shipped decorative once already.

**The rule that replaced them:** commissioning answers *"is that the right kind of block,
and is it yours"*; the cycle answers *"is gas actually moving"*, and it already does, by
stalling into `PUMP_TOO_SLOW`. The cost is honest and named: a player who binds a pump that
is not plumbed to the chamber gets "pump too slow" rather than something sharper. That is a
worse message than it could be and a far better one than a machine that refuses a correct
build. `scenario_airlock_shut_valve_stalls_not_hangs` now commissions on a working line
*first* and shuts the valve *after*, which is also the real order of events.

### 5.3 Validation does not bail out on a chamber fault

The first version returned early when the room did not read, marking every terminal clean.
It looked harmless. It is precisely backwards: **a door broken mid-cycle opens the chamber**,
so at the exact moment the panel most needs to name a device, it would have gone quiet and
reported nothing wrong with any of them. Every terminal is now checked whatever the chamber
is doing; only the one question that genuinely needs a chamber — *is this door on it* — is
skipped. Found by `scenario_airlock_broken_door_mid_cycle` failing.

### 5.4 Two consequences of choosing the wrench

- **The door had to let the click through.** Interaction order is `useItemOn` →
  `useWithoutItem` → the item's `useOn`, and a door's `useWithoutItem` swings it. Without a
  `PASS`, a player commissioning an airlock would click their outer door and watch it open
  while the terminal stayed empty. `BulkheadDoorBlock.useItemOn` now passes the click
  through **only while the wrench is armed** — a wrench in hand is not otherwise a reason a
  door should refuse to open.
- **An armed wrench says so.** Binding mode changes what the next click does, and a mode the
  player cannot see is a trap. The wrench's tooltip reads `Binding: OUTER DOOR — click the
  device` while it is armed.

---

## 6. Verification — what was run, and what was not

**434 unit tests · 60 gametests · runData clean.** Five new scenarios, seven mutations, each
seen red before this was called done (rule 12):

| Mutation | Went red |
|---|---|
| Any block type may fill a door terminal | `names_the_device_you_bound` |
| Skip the "door is on the chamber" check | `names_the_device_you_bound` |
| Drop the migration | `migrates_an_old_build` |
| Migrate *every* controller, including a fresh one | `migrates_an_old_build` |
| Door no longer passes the click to an armed wrench | `commissioned_by_hand` |
| No fail-safe reset when a bound device is gone | `broken_door_mid_cycle` |
| Remove the "same door on both terminals" check | **survived** — see below |
| Unsort SCAN's door order | `airlock_resolves` (3 runs of 4 — see below) |

**The one that survived is the point of doing this.** `SAME_DOOR` was written, was covered
by a unit test of the *model*, and had no test of the *validation*: one door on both
terminals would have made the interlock hold a single door as both ends of the airlock — an
open path from habitat to vacuum wearing the interlock's own colours — and every gate would
have stayed green. A row was added to `names_the_device_you_bound` and the mutation now goes
red.

**A second one nearly slipped through the same way.** SCAN's inner/outer proposal came off a
`HashSet`, so which door it proposed varied between game sessions — found by this build's own
test flaking one run in three. The first guard written for it re-scanned the same chamber five
times and compared, and **passed against the broken code**: a hash set iterates identically
within one JVM, so repetition can never see a wobble that happens between sessions. The guard
now asserts the property — the order is sorted — and the mutation goes red 3 runs in 4 (a
two-element set comes out the right way round half the time by luck, which is stated here
rather than papered over). Both faults became PLAN rules 18 and 19.

### Deliberately not covered, and where the assertion went instead (rule 14)

- **The panel click that arms the wrench.** It needs a `ServerPlayer` with an open menu,
  which the harness cannot give (`reference-gametest-harness-limits`). `commissioned_by_hand`
  therefore sets the component the ARM packet sets and drives the rest of the loop — a real
  wrench, a real `useOn`, real blocks. The packet handler itself is owed to `runClient` and
  is in PLAYTEST.md.
- **The panel drawing.** Nothing in the build draws a frame (PLAN rule 4). Terminals, dashed
  empty sockets, offsets, SCAN and right-click-to-CLEAR all need eyes.
- **Chunk unload mid-cycle.** Inherited gap, same as `design/airlock.md` §L7.

---

## 7. Follow-up: the panel was undiscoverable (client)

Reported after §6 shipped:

> *"airlock говорит нажать на какой-то терминал а потом на девайс но ключ просто поворачивает
> все я не знаю как нажимать"*

The server loop is exactly the one §5.4 built and it works — arm on a terminal click, then a
wrench `useOn` binds. The failure is entirely in the panel: **a terminal is a button and it
did not look like one.** It was drawn as a P&ID symbol — a door, a pump, a vessel — and a
diagram part gives no sign it can be pressed. So the player did the one thing that *is* always
available with a wrench in hand — right-click the device in the world — and got the wrench's
other job, rotation. *"Ключ просто поворачивает все."* They never learned the terminal is
clicked **in the open panel**, because nothing said the terminal was clickable at all.

This is the same class as an invisible indicator (PLAN rule 15's family), turned inward: not a
readout the player cannot see, but a **control the player cannot see is a control.** Written up
as **PLAN rule 23.**

**The fix, all in `AirlockScreen` (no server change):**

| | |
|---|---|
| **Affordance** | each terminal is seated on the same bevelled `knob` plinth the CYCLE and SCAN buttons use, so it reads as a control rather than a diagram part. The four plinths are drawn from `TERMINAL_BOXES`, the one map that already drove clicking. |
| **Hover** | the terminal under the pointer gets a highlight outline (`MachineFrame.outline`), the plainest *this-is-clickable* signal a UI has. |
| **Tooltip** | hovering a terminal spells the loop out — *"Click to arm the wrench, then click the outer door in the world"* — and names what is already bound, its offset, or its fault. `right-click to clear` is stated where it was previously only a shipped gesture nobody was told about. |
| **Instruction** | the panel's one-line prompt now names the wrench: *"Click a terminal, then wrench its device."* |
| **Hold-a-wrench hint** | arming needs a wrench **in hand**, so with none held the prompt becomes *"Hold a wrench to commission"* and the terminal tooltip adds *"Hold a wrench first."* — shown **before** a click, where §5.4's `need_wrench` message only appeared on the action bar *after* one. |

**One region for four jobs.** Plinth, hover, tooltip and click all test the same
`TERMINAL_BOXES` box, widened by one `TERMINAL_PAD` to the plinth (PLAN rule 20), so what the
player sees, points at and presses cannot drift apart — a terminal cannot be clickable without
also being drawn as a button and carrying its tooltip.

**Verification.** No automated gate draws a frame (PLAN rule 4), so this is owed to `runClient`,
recorded in PLAYTEST.md §AB.4 / §D. `MenuScreenCoverageTest` stays green — the menu↔screen
registration is untouched. The wrench-in-hand condition is deliberately the *same* predicate
the ARM packet checks, so the panel never promises what a click would refuse.
