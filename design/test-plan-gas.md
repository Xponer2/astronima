# Test Plan — the gas system

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–12 — rather than recalling them. Then decompose the
> work into sub-parts and write a plan for each (rule 10) before writing any code.
> Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Plan the test before writing it: enumerate the variants,
> player behaviours and world events first, then prove the test can fail (rule 12).

Status: **plan. Written before the tests it describes (rule 12).**

---

## 0. Why a plan for tests at all

Every test written so far came from the change in front of me, so it checked the path I
already had in mind. The valve passed its test while being decorative. The layout that
exposed it — six pumps on one room — was a configuration nobody had listed.

So: enumerate the space first, then write tests from the table. What follows is that
enumeration.

Legend: **✅** covered · **⬜** planned · **⛔** deliberately not covered, with reason.

---

## 1. Variants — every state a thing can be in

### 1.1 Room

| Variant | Expected | |
|---|---|---|
| Sealed, has gas | reads pressure, breathable if ppO₂ ≥ 16 kPa | ✅ |
| Sealed, vacuum | 0 kPa, suffocates unsuited | ✅ |
| Unsealed / open to space | cannot hold pressure, vents | ⬜ |
| Volume 1 block | works; no divide-by-zero | ⬜ |
| Enormous (unsealable) | reports unsealable, does not pretend | ⬜ |
| Split by placing a wall | becomes two rooms, gas divides by volume | ✅ |
| Merged by breaking a wall | becomes one room, gas totals add | ✅ |

### 1.2 Tank

| Variant | Expected | |
|---|---|---|
| Empty | gauge 0, pump can fill | ✅ |
| Part full | gauge proportional | ✅ |
| At working pressure | pump stalls, gauge full, **not** burst | ✅ |
| Beyond working (forced) | overpressure band, still not burst | ✅ fuzz |
| Broken while full | contents lost, no crash, no gas duplicated into the world | ✅ |
| Reloaded from save | contents survive exactly | ✅ |

### 1.3 Valve

| Variant | Expected | |
|---|---|---|
| Shut (0) | severs the run; pump stops | ✅ |
| Part open (1–3) | throttles to bore⁴ | ✅ |
| Full open (4) | unrestricted | ✅ |
| Two valves, different settings | tightest wins | ✅ |
| Changed while gas flowing | takes effect immediately, no burst of flow | ⬜ |

### 1.4 Pump

| Variant | Expected | |
|---|---|---|
| Both faces plumbed to one volume each | runs | ✅ |
| Zero volumes on a face | idle, says which face | ✅ |
| Two or more on a face | idle, says "two outlets" | ✅ fuzz |
| Facing reversed | moves gas the other way | ✅ |
| Several pumps, one room | each moves gas; total conserved | ✅ fuzz |
| Outlet already at rating | stalls, does not burst | ✅ fuzz |
| Inlet empty | moves nothing, no negative gas | ✅ fuzz |
| Broken mid-run | stops; no orphaned state | ⬜ |

---

## 2. Player behaviours — including the wrong and lazy ones

| Behaviour | Expected | |
|---|---|---|
| Follows the guide exactly | tank fills, room empties | ✅ |
| Puts the pump backwards | tank stays empty; big mouth visibly faces the tank | ✅ |
| Forgets the port entirely | Jade says "INTAKE: nothing connected" | ⬜ |
| Ports a room into itself (two ports, one room) | no flow — a room cannot pump into itself | ✅ |
| Chains two pumps in series | works, or says why not; must not multiply gas | ✅ |
| Points a port at solid rock | reads no room, no crash | ⬜ |
| Builds six pumps because more is better | works, conserves | ✅ fuzz |
| Closes a valve to stop a runaway | it stops | ✅ |
| Breaks a pipe to stop a runaway | it stops | ✅ |
| Opens the door with air stored | keeps the tank's air, loses only the room's | ✅ |
| Sleeps / goes far away and returns | chunk unload/reload does not lose or invent gas | ⬜ |

---

## 3. World events — no player involved

| Event | Expected | |
|---|---|---|
| Two pumps act in the same tick | conserved regardless of order | ✅ fuzz |
| Block entity destroyed and recreated | no stale reference keeps acting | ✅ (found by scenario tests) |
| Room re-scanned, `RoomState` replaced | no stale reference keeps being written | ✅ (found by scenario tests) |
| Chunk unloads mid-transfer | no loss, no duplication | ⬜ |
| Save and reload | tank contents survive; valve/pump state is blockstate, not entity | ✅ |
| Explosion removes several blocks at once | network re-resolves, no crash | ⛔ no explosives in the mod yet |

---

## 4. What gets written next, in order

The rows that are both **cheap** and **dangerous** first:

1. ~~Save/reload~~ **done.** Mutation-checked: halving what the tank writes made it red.
2. ~~Room split and merge~~ **done.** Mutation-checked: losing 10 % on rescan made it
   red — and took two other tests with it, which is the invariant working.
3. ~~Port into a room already ported~~ **done.**
4. ~~Broken tank~~ **done**, and the first version of it was **vacuous**: the tank sat
   outside the room, where a broken vessel has nowhere to vent, so it could not have
   caught duplication even in principle. A mutant tripling the contents on removal
   passed it untouched. Moving the tank inside the room made the same mutant release
   1202 mol from a 400 mol vessel. **This is the clearest argument for mutation
   testing in the project so far — the test looked right and checked nothing.**
5. ~~Door between pressure and vacuum~~ **done.** Mutation-checked: making a shut
   bulkhead stop sealing failed it and `sealed_module` together.
6. **Chunk unload/reload** — genuinely awkward: gametests run in loaded chunks, so
   there is no honest way to exercise an unload from inside one. Needs either a
   dedicated harness or acceptance that it stays uncovered. **Not silently skipped.**
7. ~~Pumps in series~~ **done.** It also carries a self-check: gas must actually
   reach the far tank, or the conservation assertion is trivially true. That check
   exists because the broken-tank test proved a scenario can look correct and
   exercise nothing.
8. ~~**Broken pump mid-run**, **port into solid rock**, **one-block room**, and
   **enormous unsealable room**~~ **done.** The enormous room was already covered by
   `unsealable_holds_gas` (an over-cap enclosure reads unsealable and holds what it can);
   the other three are `scenario_breaking_a_pump_mid_run`, `scenario_port_into_solid_rock`
   and `scenario_one_block_room`. **The port-into-rock test caught a live bug on its first
   run:** `PipeNetworks` read the port's room with `roomTouching`, which scans every face
   *around* the target cell — so a port whose mouth was buried in a one-block wall quietly
   reached the room on the far side, a hole the player never drilled. Now `roomAt`: solid
   means not connected. (The broken-pump row's failure branches have not been forced red by
   a mutation — its invariant holds structurally, with the fill self-check guarding
   vacuousness — noted rather than claimed.)
9. ~~Leader-election walk cost~~ **done, MC-free.** Not a row from §1–§3 — a performance
   audit found `GasPortBlockEntity` resolving its whole run once per port every interval
   purely to elect a leader, so a run's real cost scaled with (ports) × (its own length)
   rather than with openings alone as `PipeNetworks`'s own doc claimed. `TickMemoTest`
   states the claim as a number rather than a feeling: 6 ports over 10 intervals must cost
   10 walks, not 60. **Mutation-checked**: reverting `TickMemo.get` to always call
   `compute` (skip the `containsKey` short-circuit) turns `severalCallersSharingAKeyInOneTickPayForTheWalkOnce`
   and `costScalesWithIntervalsNotWithIntervalsTimesPorts` red — the first from 1 to 5
   walks, the second from 10 to 60 — so the test is measuring the real mechanism, not a
   number that would stay green regardless. `PumpRoutingTest` is checked the same way: with
   the `!sameVolumeOnBothFaces` term dropped, `oneVolumeOnEachFaceIsNotUsableWhenItIsTheSameVolume`
   turns red — that mutation is the literal bug the Jade tooltip shipped with. And
   `GasPumpFormulaTest` fails the moment the hand-rolled `restriction * restriction *
   restriction * restriction` returns to `GasPumpBlockEntity`, which is the exact
   regression it exists to catch.

## 5. Deliberately not covered, and why

- **Explosions** — the mod has none yet. When it does, this row activates.
- **Multiplayer concurrency** — the server ticks block entities on one thread; there is
  no second writer to race with. Revisit if that ever changes.
- **Extreme temperature effects on stored gas** — the thermal tier (v0.4) is where
  temperature stops being a constant, and testing it now would test a placeholder.
- **That the valve handwheel actually renders** — the wheel ([animation.md](animation.md))
  is drawn by a block-entity renderer, and nothing in the automated gates draws a frame.
  Its *behaviour* is covered: `MovingPartsTest` proves the angle arithmetic against the
  three properties a turning wheel must have (arrives and stops, distinct per setting, shut
  never looks open), each mutation-checked. But whether the correct pixels reach the screen
  — the wheel appearing on top of the slim valve body and turning — is verified only by
  `runClient` and eye. This is the same gap already standing against the field indicators,
  and it is not silently skipped: closing it needs a screenshot harness (place blocks,
  capture, diff a reference), which is its own planned slice. Until then, the render is a
  human gate, not an automated one. (A pump impeller was tried and removed — it spun where
  no one could see it, so there is nothing left to verify there.)
