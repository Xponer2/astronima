# Plan — The Door Interlock (L1, properly)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–19 — rather than recalling them.

Status: **built.** K1–K5 all in. 450 unit tests, 64 gametests, runData clean.
**Owed to `runClient`:** the latch texture and the clunk — see §6.

---

## 0. What is wrong now

[design/airlock.md](airlock.md) states the property the whole block exists to provide:

> **The inner door never unlocks while the outer door is open, and vice versa.**

and then, in the same document, admits how it is actually enforced:

> *"no LOCKED blockstate on the door — the controller force-shuts the locked door every tick
> instead… the cost is a one-tick window if a player hand-opens a 'locked' door mid-cycle,
> accepted for now and revisitable as L1 proper."*

So the invariant is not enforced, it is **repaired**. Every tick the controller looks at the
door it considers locked and, if the player has opened it, shuts it again. Three things
follow, and all three were reported:

| What the player does | What actually happens |
|---|---|
| Yanks the "locked" door mid-cycle | It opens. It shuts again up to a tick later. Gas moves in between. |
| Looks at a locked door | Nothing about it looks locked. There is no latch, no colour, nothing |
| Tries the door and it snaps shut | Reads as *the game fighting me*, not as *this door is interlocked* |

> *"при любых обстоятельствах могу дёргать двери и ничего"*

The commissioning work fixed the half of that report about the panel losing sight of open
doors. **This is the other half:** a door that is supposed to be locked can still be pulled.

**And there is a fourth problem, which is the one that makes this worth building rather than
patching:** redstone and pistons never went through the repair at all. The controller only
force-shuts on its own tick, so a comparator-driven door beside an airlock was never
interlocked in any sense.

---

## 1. The real mechanism

A crewed airlock's doors are **mechanically interlocked**: a physical latch, driven by the
sequencer, that will not release while the other door is not in its safe position. It is not
a rule the operator is asked to follow, and it is not a control that undoes itself after the
fact. On Quest, the hatch simply will not turn.

Two consequences worth modelling, because both are the reason interlocks are built this way:

1. **It refuses, it does not correct.** A latch that let the hatch swing and then pulled it
   shut would be a machine that fights the crew. The door does not move at all.
2. **The refusal is legible.** You can see a thrown latch, and you feel it when the handle
   will not turn. An interlock nobody can read is an interlock people work around.

---

## 2. Decomposition

```
K1  The lock itself      a bulkhead door that will not open, and cannot be made to
K2  Who holds it         the controller, on a lease — so a dead controller frees the door
K3  The instrument       how a player knows this door is held, before and after trying it
K4  Every route in       hand, redstone, piston: all three, or it is not a lock
K5  Verification
```

## K1 · The lock itself

| | |
|---|---|
| **Does what** | A `LOCKED` state on the bulkhead door. Locked, it refuses to open — the state never changes, so there is no window in which gas can move |
| **Player does** | Tries the door during a cycle. It does not move |
| **Player sees** | The door stays shut, with the heavy clunk of a latch that will not release. Per K3 it also reads as locked before they touch it |
| **Learns it how** | A door that refuses, once, at the moment they expected it to open. That is the whole lesson and it takes one attempt |
| **Fails how** | If it could be opened, the interlock is decoration. If a lock could outlive the thing holding it, the player is sealed in — K2 |
| **Proven how** | Gametest: a player uses a locked door and it is still shut. Mutation: drop the refusal, watch it open |

**Why a blockstate rather than a side table.** Two reasons, and the second is the decisive
one. The lock has to be *visible*, and only a blockstate reaches the client without inventing
a sync channel for it. And the lock has to survive the door being asked to open by something
that is not the controller — redstone resolves against the block state, not against a map the
controller keeps.

## K2 · Who holds it, and for how long

| | |
|---|---|
| **Does what** | The controller sets and clears the lock as the cycle's door table says, and **renews it**. A lock nobody renews lapses |
| **Player does** | Nothing. Or: mines the controller mid-cycle and walks out |
| **Player sees** | The latch releases a few seconds after the controller is gone |
| **Fails how** | A permanent lock with nothing left to release it is a softlock, and this project has a softlock invariant it cares about |
| **Proven how** | Gametest: lock a door, destroy the controller, assert the door frees itself and opens |

Same shape as the pump's claim, deliberately: a **lease**, renewed every controller tick,
expiring a few seconds after the renewals stop. Breaking the controller, the chunk unloading,
the server stopping mid-cycle — all of them end the same way, with the door free, without any
of them needing to be handled separately.

**K2.1 · The lease held no name, and two controllers on one door found that out.** "Same
shape as the pump's claim" was true only for the decay half. The pump's claim also *refuses a
second claimant* — `GasPumpBlockEntity.claim`/`heldBy` — and `DoorLatches`' `LeaseRegister`
never grew that half: it records a door's last-renewed tick and nothing about who renewed it,
so any controller's `renew()` extends the same lease regardless of caller. Two controllers
commissioned onto the same physical bulkhead door would both validate clean and both decide
the door's `LOCKED` state from their own, unrelated cycles every tick — whichever one ticked
last on a given server tick would win, which makes the interlock's real state a coin flip
rather than the guarantee this document opens with. Closed by a claim registry in
`AirlockCommissioning` (`claimDoor`/`releaseDoor`, same lease window as the latch itself),
consulted as `Problem.IN_USE` — the exact fault the pump already gives a second claimant.
Proven by `scenario_two_controllers_one_door`, the door's half of
`scenario_two_controllers_one_pump`.

## K3 · The instrument

Rule 9 wants the state on the block. A door has no block entity and will not be getting one —
there can be hundreds of them — so this is a **texture variant on the existing geometry**: the
same model, a latch drawn thrown across it. No new shape means nothing for
`BlockModelIntegrityTest` to catch and nothing new to get wrong (rule 15), and the state is
genuinely readable in world at a distance.

Plus the two things a real hatch gives you: the **clunk** when it refuses, and the crosshair
readout naming *what* is holding it.

## K4 · Every route in

A lock that only stops the hand is not a lock. Three ways a door opens in this game:

| Route | Where it is refused |
|---|---|
| A player's hand | `useWithoutItem` |
| Redstone | `neighborChanged` — the door must not follow the signal while locked |
| A piston | The door is made immovable while locked |

**The redstone one is the one that was never covered at all**, and it is the one a player
building a nice base is most likely to hit.

---

## 3. Test plan (rule 12 — before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | locked shut; unlocked shut; unlocked open; locked while already open (must not be reachable — the controller shuts before it locks); lease fresh / lapsed |
| **Player behaviours** | pulls the locked door; pulls it repeatedly; powers it with a lever; mines the controller and then pulls it; mines the door itself |
| **World events** | controller broken mid-cycle; save/reload while locked; the cycle advancing to a phase where the other door locks instead |
| **Expected** | a locked door does not move by any route; a lock with nobody renewing it lapses; the two doors are never both openable |

**The row that matters most:** *a locked door does not open when a player uses it.* That is
the sentence the whole block exists to be able to say.

**The second:** *breaking the controller frees both doors* — because the alternative is a
player sealed in a two-block chamber.

**Mutations planned:** let the hand open it → the first test goes red; let redstone open it →
the redstone test goes red; make the lease permanent → the softlock test goes red.

---

## 4. Deliberate simplifications, named

- **The lock is not saved.** It is a lease, and a lease that survives a restart with nothing
  to renew it is exactly the softlock K2 exists to prevent. A door reloads free, and the
  controller re-locks it within a tick if the cycle is still running.
- **Only bulkhead doors.** Ordinary doors leak around the frame in any state, so they are
  never part of an airlock; giving them a latch would be decoration.

---

## 5. Built — what it turned into

**K1.** `BulkheadDoorBlock.LOCKED`, vanilla's own property. The controller no longer
force-shuts anything: it shuts the door once when the latch goes on and then the door
genuinely cannot move.

**K2.** `sim/airlock/LeaseRegister` (MC-free, unit-tested including the two clock cases —
a restart, and a world restored from an older save) behind `airlock/DoorLatches`, which is
deliberately **not** saved. The blockstate is saved, so a locked door reloads locked; the
register does not, so the first check finds no holder and releases. A live cycle re-claims
within a tick, long before the check comes round. Nothing has to run on shutdown, which is
what makes it right for the ways a controller can vanish that nobody enumerated.

**K3.** A texture variant on the same eight door models — a bolt shot across the plate and
a lamp lit in the viewport, so it reads with the bottom of the door hidden behind a crate.
The 64 blockstate variants are generated, and `BlockStateVisibilityTest` now pins two
properties of that table: locking **changes** the model (or the latch is invisible) and
changes **nothing else** (or the latch turns the door).

**K4.** Hand, redstone, piston — all three.

### 5.1 The bug the redstone route was hiding

Blocking redstone is easy. What was not obvious: a locked door ignores the signal, so a
lever held on the whole time never produces a *change* for `neighborChanged` to react to.
The door would come out of the interlock **shut, and stay shut**, until the player went and
toggled the lever — indistinguishable from a latch that never released.

So the release re-reads the line once and applies it (`applySignalAfterRelease`). If the
wiring says open, the door opens the moment the interlock lets go.

**Found by a test's own self-check, not by reasoning**, and that is the part worth keeping:
`scenario_redstone_cannot_open_a_latched_door` releases the latch at the end and asserts the
*same* redstone now opens the door. Without that half it passed against a rig where the
redstone was never connected to anything — which is exactly what the first version of it
was (`helper.setBlock` puts blocks in the test's own rotated frame, so a position derived
from an absolute block position landed somewhere else entirely). A test that only ever
asserts "nothing happened" cannot tell "the latch held" from "nothing was ever pushing".

---

## 6. Verification

**450 unit tests · 64 gametests · runData clean.** Three new scenarios, each
mutation-verified:

| Mutation | Went red |
|---|---|
| Let the hand open a locked door | `a_latched_door_does_not_open` |
| Let redstone through | `redstone_cannot_open_a_latched_door` |
| Make the lease permanent | `a_latch_outliving_its_controller_lets_go` |

### Deliberately not covered (rule 14)

- **The latch texture and the clunk.** Nothing in the build draws a frame or plays a sound.
  The *state* is checked as data (`BlockStateVisibilityTest`), which catches the failure a
  person cannot see — a wrong quarter-turn in one orientation of one hinge side — but that
  the latched texture reads as latched needs eyes. In PLAYTEST.md.
- **A piston pushing a locked door.** `PushReaction.BLOCK` is a one-line declaration with no
  branch of ours to get wrong, and staging a piston against a door inside a sealed chamber
  is a lot of rig for a constant. Named here rather than quietly skipped.
