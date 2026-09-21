# Plan — Getting a Poison Back Out of the Air

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–21 — rather than recalling them.

Status: **built, wired and gated.** Opened by an audit rather than a report: several finished
phases turned out to share one missing counter.

---

## 0. The audit, and it is worse than it looked

The mod models **eleven gases**. Exactly **two** can be got back out of a room:

| Gas | Removed by | |
|---|---|---|
| CO₂ | LiOH scrubber | ✅ |
| H₂O | dehumidifier | ✅ |
| **CO** | — | ❌ hazard, ailment, no remedy |
| **CH₄** | — | ❌ |
| **H₂S** | — | ❌ |
| **SO₂** | — | ❌ |
| **NH₃** | — | ❌ |
| **Cl₂** | — | ❌ shipped last phase with a thousandfold-lower threshold |
| **H₂** | — | ❌ explosive |
| O₂, N₂ | — | (you want these) |

Every one of the ❌ rows already has toxicity thresholds, an ailment that names it, and a
readout on the analyzer. **So rule 7 is satisfied in the letter and broken in the spirit:** the
player is told precisely what is killing them and given nothing to do about it. A gas pocket
breached into a habitat, a fire that ran rich, or one overcooked chlorate charge, and that room
is poisoned for the rest of the save.

That is a debt sitting under several phases marked ✅, and it was not found by playing — it was
found by listing what consumes each gas and noticing that nine of the eleven answers were
"nothing".

## 1. The real remedy is not a filter

The instinct is another cartridge. It is wrong on the science and wrong on rule 8.

**Filters handle chronic loads; a release is dumped.** A scrubber exists because crew make CO₂
continuously and forever, and a bed of lithium hydroxide takes it out at the rate they make it.
Nothing on a spacecraft filters a *spill*: the contingency for a serious atmospheric
contamination is **isolate the module, dump its atmosphere, repressurise from stores**. Every
crewed vehicle ever flown carries the valve for it.

And it is different *work*, which is what rule 8 asks:

| | The pump | The purge valve |
|---|---|---|
| **Verb** | store | **discard** |
| **Costs** | time, a tank | **the whole atmosphere** |
| **For** | keeping air you will want back | air you must never breathe again |

A cartridge that absorbed chlorine would be the scrubber with a different constant — one
mechanic reskinned, which is precisely what rule 8 forbids.

**And the cost is what makes it a decision rather than a button.** After the oxygen work an
atmosphere is expensive: a 196 m³ module holds 1287 mol of oxygen at the breathable floor,
which is twenty-three chlorate crystals through the retort. Dumping it is a real loss, and
choosing to dump it anyway is the moment the mechanic works.

## 2. The chain, and every link but one already exists

1. **Isolate** — shut the bulkhead. *(v0.33.6)*
2. **Dump** — open the purge valve. **← the missing link**
3. **Refill** — port, pipe, pump, stored tank. *(v0.3)*

So one block makes six shipped hazards survivable, and gives the plumbing tier a second reason
to exist. That ratio is the argument for doing this before opening a new phase.

## 3. Decomposition

```
C1  The verdict     MC-free: which gas is the problem, and what the player should do about it
C2  The instrument  the analyzer names the contaminant and the remedy          ← rule 7
C3  The purge valve a hull fitting that dumps the room it is in, to space
C4  Verification
```

### C1 · The verdict

| | |
|---|---|
| **Does what** | Reads a room's composition and answers two questions: *is anything in here going to hurt me*, and *what is the thing to do about it* |
| **Player does what** | Holds the analyzer they already carry |
| **Player sees what** | One line, naming the gas and the remedy. Same shape as `ThermalVerdict`, deliberately — the player has learned to read that line |
| **Fails how** | A readout that lists eleven partial pressures and lets the player work out which one matters is a table, not an instrument |
| **Proven how** | Unit tests: the worst gas wins, a clean room says nothing, a scrubbable gas is told to scrub rather than to purge |

**The one judgement it makes:** CO₂ and humidity have machines, so it must *not* tell you to
dump the atmosphere over them. Purging is the answer for the gases with no other answer, and an
instrument that reached for the biggest hammer every time would train the player to ignore it.

### C2 · The instrument

Falls out of C1: one more line on the analyzer HUD, drawn only when there is something to say.

### C3 · The purge valve

| | |
|---|---|
| **Does what** | A hull fitting. Opened, it dumps the atmosphere of the room behind it to space, and stops when the room is empty |
| **Real?** | Yes — every crewed vehicle has one, and the contingency this models is the standard response to a toxic release |
| **Player does what** | Builds it into an outside wall, gets out or suits up, opens it. Then shuts it and repressurises |
| **Player sees what** | Its state on the block, open or shut (rule 9) — and the pressure falling on the analyzer |
| **Fails how** | Built into an interior wall, where there is no vacuum to dump into. **That must say so** (rule 18): a valve that silently does nothing is indistinguishable from a broken one |
| **Costs what** | Everything in the room. That is the point |
| **Proven how** | A scenario contaminating a sealed room, purging it, and asserting the poison is gone *and* so is the air |

## 4. Test plan (rule 12 — written before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | room clean / one toxin / several / a scrubbable one and a toxin together; valve shut / open; outward face on vacuum / on rock / on another room; room already empty |
| **Player behaviours** | opens the valve on a poisoned room; opens it by accident on a good one; builds it in an interior wall; forgets to shut it before repressurising |
| **World events** | the room being resealed mid-purge; the valve broken while open |
| **Expected** | an open valve on vacuum empties the room and then stops; on rock it refuses and says why; the verdict names the worst gas and prefers a scrubber where one exists |

**The row that matters most:** *purging removes the poison.* If it does not, six shipped
hazards remain permanent and this whole slice is a block that looks like a remedy.

**The second:** *the verdict prefers the scrubber for CO₂.* An instrument that answers "dump
your atmosphere" to every question is one the player stops reading, and CO₂ is the gas they will
see most often by far.

**Deliberately uncovered:** partial purging — venting to a chosen pressure rather than to
nothing. It wants a controller and a setpoint, which is the airlock's job and would be that
mechanic a second time.

**Mutations planned, and one of them exposed a hole in the plan itself:**

| Mutation | Went red |
|---|---|
| The valve ignores what is physically in front of it | `scenario_a_purge_valve_with_no_vacuum_refuses` |
| The valve stops caring whether the far side is a sealed habitat | `scenario_a_purge_valve_onto_another_habitat_refuses` |
| The verdict takes the first offending gas rather than the worst | `theWorstGasWinsAndNotTheLargestOne` |

**The second row did not exist when this plan was written.** Mutating the reading check produced
*no failure at all*, because the rock-face scenario is caught by the solid block in front and
never reaches the atmosphere question. One branch of the refusal was untested and looked
covered — so a scenario for a valve opening onto the room next door was written to reach it,
which is also the worse failure of the two: a valve onto rock is merely useless, one onto a
neighbour works perfectly and poisons two habitats.

## 5. What building it changed

**Three faults, and all three were mine rather than the design's.**

`facesVacuum` first asked for `openToSpace`, which sounds like "is there space out there" and is
in fact a much narrower flag: a vented pocket or an over-cap tunnel is neither sealed nor
formally open to space, and both are perfectly good places to dump an atmosphere. The valve
refused nearly everywhere, reporting itself open and doing nothing — *precisely* the symptom
rule 18 says this block must never produce. The right question is `!sealed()`.

**The valve took whichever room the lookup found first.** A purge valve sits in a shell with a
habitat behind it and vacuum in front, so it touches two volumes; `roomTouching` landed on the
exterior every time, and the valve spent its ticks emptying the void into the void. It has a
facing — it has to pump from the inward side.

**And the test drove it wrong twice, both rule 13.** First with helper-local coordinates where
the real ticker hands absolute ones, so it operated on a valve thousands of blocks away. Then by
calling `serverTick` four hundred times inside a single game tick, when the block — like every
machine here — only acts on the atmosphere's cadence, so all four hundred calls returned
immediately. Both restaged onto the world's own ticker, which is the one driver that cannot
disagree with the game.
