# System Design — Water Plumbing (v0.6)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose the work into sub-parts
> and plan each before writing code (rule 10). Every test is a player scenario, never
> an assertion on a number the code just computed (rule 11).

Status: **built.** PLAN.md's v0.6 line names water plumbing as shipped;
`block/entity/DehumidifierBlockEntity` — this document's own named consumer — exists.

## 1. What "water plumbing" turned out to mean

v0.6's own line names five things: "electrolyzer, reduction furnace, Sabatier, water
plumbing, sulfur chain." Four of those are now built (`design/chemistry-loop.md`). This
is the fifth, and it does not mean what the other four's own gas plumbing set (pipe,
port, valve, pump, tank — `design/plumbing.md`) might suggest at first: a parallel
liquid-carrying pipe network, mirroring pressure-equalizing gas pipes but for water.

**That reading was tried and rejected here, for a real reason.** Gas plumbing works
because gas genuinely equalizes across a connected volume — pressure is a property of
the whole shared space, and a pipe network is just where that equalization is allowed
to happen. Liquid water does not behave that way, and real spacecraft plumbing already
proves it: the ISS does not run open water lines between modules the way it runs air
handling. Water moves in sealed, pumped, closed loops precisely *because* free liquid
in a shared volume is unmanageable — no gravity to keep it where you want it, and
nothing analogous to partial pressure to make "equalize" a sensible verb for it. This
mod does not model liquid volumes at all (no `FluidStack`, checked before writing this
document), and inventing one now to move something that is a discrete bottled item
everywhere else in the mod would be two competing representations of water for no
player-visible benefit.

**What the roadmap line actually names, read against the rest of v0.6, is automation.**
Every other machine in the regenerative loop and the sulfur chain is a real
`ProcessingBlockEntity` — a hopper below can pull its product and a hopper above (or
beside) can feed it, because that shared base class already gives every one of them a
`WorldlyContainer` with a feed-in, product-out shape (rule 20). There is exactly one
water-related block in the mod that a hopper cannot touch at all:
`DehumidifierBlockEntity`. It does not implement `Container` in any form — its own
`collectBottles(Player)` hands bottles directly into `player.getInventory()`, so
drawing water out of a sealed habitat is the one step in the whole loop that a player
must personally walk over and right-click, every time, forever. That is the real gap
"water plumbing" was named for: not a missing pipe medium, a missing slot.

## 2. The fix, minimally

Give the dehumidifier a real one-slot output `Container`, hopper-pullable from below —
the same convention `ProcessingBlockEntity`'s own `getSlotsForFace` already established
("in from the top and sides, out from the bottom", the grammar the vanilla furnace
already teaches every player). Condensed water materializes into that slot the moment
a whole bottle's worth has collected, the same tick loop that already tallies
`collectedMol` today.

**What must not change.** `takingWaterFromTheCondenser` (`PlayerScenarios.java`) is a
real, passing gametest asserting the exact player-facing contract this block already
has: an empty unit hands over nothing and leaves the reservoir alone; a saturated room
eventually hands over real bottles with the reservoir visibly emptied. The block's own
doc comment is explicit that this was a deliberate rework — chat replaced with "the
click is a withdrawal" — and that intent is not up for revision here. `collectBottles`
keeps its exact signature and exact observable contract (no chat, the same two sounds,
0 returned when nothing is ready); it changes from *computing* bottles out of
`collectedMol` at the moment of the click to *taking whatever the tick loop has already
materialized into the slot*. A player right-clicking the block and a hopper pulling
from its bottom face are now the same operation from two different callers, which is
exactly the property every other machine in this mod already has.

**Conservation, not a cap.** If the slot is full (64 bottles, nobody has come to empty
it) and the room keeps producing condensate, `collectedMol` keeps accumulating rather
than being discarded — a full reservoir backs up, it does not overflow into nothing.
The next tick with room in the slot resumes materializing from the backlog. This is the
same "never destroy accumulated matter" rule the ore-processing and gas-plumbing chains
already hold to.

## 3. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | empty unit clicked; a saturated room clicked once real bottles exist; a hopper placed under the unit with no player present at all; the slot already holding 64 bottles while more condensate accumulates |
| **Player behaviours** | build the unit into a habitat wall, seal the room, wait, right-click for a bottle by hand — the existing loop; place a hopper (and a chest, or a pipe to the electrolyzer) under it instead and never touch it again |
| **World events** | the room losing its seal mid-collection; the output slot filling completely while the unit keeps running |
| **Expected** | a hopper below the unit accumulates real water-bottle items with nobody clicking anything; `collectBottles`'s own contract (sounds, no chat, 0 when empty) is unchanged; no condensed water is ever discarded, only delayed, when the slot is full |

**Mutations planned:** revert `getSlotsForFace`/`canTakeItemThroughFace` so the slot is
reachable from the top instead of the bottom → a hopper *above* the unit (which nothing
in this design intends to support) starts working while the correct bottom-fed rig
stops, and the new gametest goes red; drop the "materialize only when the slot has
room" guard → a full reservoir silently discards condensate instead of backing up, and
a long-run conservation check goes red; break `collectBottles` into reading
`collectedMol` directly again instead of the slot → the existing
`takingWaterFromTheCondenser` gametest desyncs from what a hopper sees and both cannot
stay green at once.

## 4. Deliberate simplifications, named

- **No liquid volume model.** Water is, and stays, a discrete bottled item everywhere
  in this mod. This document's own §1 is the reasoning for why that is not a gap to
  close, not an oversight.
- **One slot, not a buffer with its own gauge language.** The existing `bottlesReady()`
  gauge already reads as "how many bottles exist right now"; making it read the slot
  directly rather than a second, parallel count is the same "one source of truth" the
  gas-plumbing set's own indicators already hold to.
