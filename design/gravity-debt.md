# System Design — Physiology II: Gravity Debt (v0.78)

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) rather than recalling them. Decompose into leaf plans before code
> (rule 10). Every test is a player scenario, never an assertion on a number the code just
> computed (rule 11). Name every simplification (rule 8).

Status: **Parts A (osteopenia) and B (exercise/LBNP counters) built and gated; Part C (the
centrifuge habitat) scoped at survey level and deliberately deferred** — the same "split into real
parts, build the smaller ones first" shape `design/hydroponics.md` §0 already used for A1/A2.
Checked against the real source tree, not memory, on 2026-09-18.

## 0. Why split, and the real g this part actually measures

PLAN.md's own line: *"Osteopenia: cumulative time below ~0.5 g slowly lowers max HP... the real
fix — the centrifuge habitat: a motorized rotating torus multiblock... **Our first true
megastructure.**"* That last sentence is checked against the real source tree, not assumed: no
multi-position, persistently-simulated, continuously-rendered structure exists anywhere in this
codebase today. The one adjacent precedent, the astra ritual altar
(`design/astra-ritual-grammar.md`), validates a shape once and *consumes* it — it never stands
as a real object afterward, never re-validates, never animates. A centrifuge that persists, that a
player walks and sleeps inside, and that visibly spins (the pump-impeller lesson,
`client/render/MovingParts.java`'s own reverted attempt: *"an animation with no viewer is not an
animation"*) is genuinely new ground on three axes at once (structure, simulation, rendering).
Building the debt mechanic and its two "slow, real" counters first — both of which reuse
`sim.physio.Chronic`'s already-proven shape end to end — is the honest, lower-risk order; the
megastructure gets the leaf-plan rigor this document's own §5 already promises the *rest* of this
system, once it is picked up on its own.

**The real g this part measures is honest, not the gameplay one.** `sim/gravity/Microgravity.java`
is explicit: the mod's own surface gravity (`GRAVITY_MULTIPLIER = 0.22` of vanilla) is a real,
named playability compromise — *"the honest figure for the body in the lore is about 1/70th"* of
real Earth g. Real bone loss is a real biological response to real gravitational loading, not to
how floaty a jump feels, so osteopenia's own threshold check must read the honest number, not the
gameplay one — reusing the wrong constant here would silently mean two different things share the
name "gravity" (rule 16). At an honest 1/70 g everywhere the mod's own gravity field reaches
(`AsteroidGravity` applies uniformly to every entity in the asteroid dimension, indoors and out,
regardless of the room around them), **the entire asteroid is always far below any real 0.5 g
threshold** — there is no honest way to stand somewhere on the surface today and be exempt. This
is not an oversight to route around; it is the real, coherent reading of "gravity debt" this whole
part is about: outdoors on the asteroid, it always accrues, the same real fact real ISS crews live
with for their whole mission. The two counters below are real, but partial, exactly as PLAN.md's
own wording says ("slow", "halts") — only a working centrifuge (Part C, generating *real*
sufficient g through real rotation) is "the real fix." Modelling the honest value's own small
rim-vs-centre falloff (`Microgravity.gravityMultiplierAt`'s own shape) would be real precision this
mechanic has no way to use yet — named here rather than built silently (§7).

## 1. The real tension with `Chronic`'s own doctrine, resolved and named

`sim/physio/Chronic.java`'s own class doc argues directly against what PLAN.md asks for: *"A
chronic condition changes the shape of a system, it does not subtract from a bar... The obvious
version is a permanent debuff... That is a punishment."* Scarred lungs raise a floor; marrow
damage slows a rate. PLAN.md's own osteopenia line asks for exactly the shape that doctrine
argues against: *"slowly lowers max HP."*

This is named, not smoothed over: **osteopenia is a deliberate, reasoned exception**, not a
second instance of the pattern the doctrine warns about. The real reason the other two conditions
each move one specific line is that their real cause damages one specific, localized system
(alveolar membrane; marrow's white-cell output). Real skeletal loss from disuse is not localized
the same way — it is a real, diffuse loss of structural integrity across the whole body, with no
single instrument reading it moves. A flat reduction in how much total harm a body can absorb is
the *more* honest representation of *this specific* real condition, not a shortcut around finding
its "real line" — there is no single line; the whole frame weakens. The accumulation and recovery
machinery is still the exact same proven shape (`strain`/`rest`/`SCARRING_THRESHOLD`); only the
*effect* of crossing further into it differs, and that effect is continuous (proportional to
accumulated insult), not a single threshold flip like the other two conditions' own permanent
scarring.

## 2. The real mechanism

1. **Accrual.** Every real second spent below the honest gravity threshold (§0: always true
   outdoors on the asteroid today) that is not actively countered (§3) strains
   `Chronic.Condition.OSTEOPENIA` at the same real `INSULT_PER_SECOND` every other condition
   already accrues at.
2. **Recovery.** A `rest` call already reduces every non-scarred condition when nothing is
   currently insulting the body — extended (§4) so a condition that *is* currently accruing does
   not also get rested away the same tick, a real bug the naive one-shared-boolean shape already
   in `Chronics.tick` would otherwise cause the moment a second, independent real cause exists.
   **Being LBNP-countered is excluded from `rest` too, not just from strain** — real standing
   gravity is what actually earns recovery, and the LBNP bag only compensates for its absence
   without producing it; a body still on the low-gravity asteroid, merely wearing the bag, has not
   earned that back. Leaving it eligible for `rest` was a real bug caught while writing this
   document's own test plan (§6): a naive single `lowGravity` boolean cannot tell "no longer in
   low gravity at all" (should rest) apart from "still in low gravity, compensated this tick"
   (should do neither) — so `Chronics.tick` takes the two as separate booleans.
3. **Effect.** Unlike the other two conditions' binary `hasScarred`, osteopenia's real max-HP
   cost scales continuously with `insultOf(OSTEOPENIA) / SCARRING_THRESHOLD` — a real, gradual
   loss of resilience, capped at a real, named maximum fraction of max HP (not zero: rule 41's own
   "never zero on purpose" reasoning applies here exactly as it does to `RIM_GRAVITY_FLOOR`).
   Applied as a real vanilla `Attributes.MAX_HEALTH` modifier, re-derived and reapplied every
   tick — the identical pattern `gravity.AsteroidGravity.onTick` already proves for
   `Attributes.GRAVITY` (a fixed `Identifier`, `addPermanentModifier`, an epsilon guard against
   needless resync), not a second attribute-modifier shape invented for this one case.

## 3. The two real, partial counters (Part B)

- **Exercise equipment**: a real, interactive block. Using it for a real session gives a real,
  fixed recovery credit against accumulated osteopenia insult specifically — real ISS crews
  exercise roughly two hours daily specifically to slow (not stop) bone and muscle loss; this is
  the "slow" counter PLAN.md names, an *active* claw-back a player has to keep doing, not a
  passive shield.
- **LBNP sleeping bag**: a real device (Lower Body Negative Pressure — a real, documented
  spaceflight countermeasure that draws blood toward the legs, simulating part of what real
  standing gravity does to fluid distribution). While equipped and sleeping in it, new osteopenia
  strain is skipped entirely for that stretch — real "halts progression," not real recovery: it
  prevents the debt from growing while worn, the same real distinction PLAN.md's own wording
  draws between "slow" and "halt," and it does not touch already-accumulated insult the way real
  standing gravity (or Part C's own centrifuge) would.

## 4. Leaf breakdown (rule 10)

### 4a · `sim/physio/Chronic.java` extension

| | |
|---|---|
| **Does what** | Adds `Condition.OSTEOPENIA`; adds `rest(double seconds, Set<Condition> excluding)` (the existing `rest(seconds)` becomes a `rest(seconds, Set.of())` delegate) so an independently-accruing condition is never also rested away the same tick; adds `restCondition(Condition, double seconds)` for exercise's own targeted, boosted recovery; adds `maxHealthFactor()`, continuous (not binary), mirroring `immunityFactor()`'s own real shape |
| **Real science** | §0, §1, §2 |
| **Fails how** | `maxHealthFactor()` never reaches zero (rule 41's "never zero on purpose") |
| **Proven how** | Unit tests: osteopenia accrues at the same real rate every other condition does; excluding a condition from `rest` actually protects it while every other non-excluded, non-scarred condition still recovers; `restCondition` reduces only the named condition; `maxHealthFactor` is continuous and reaches its real floor only at the real scarring threshold, never below it |

### 4b · `physio/Chronics.java` facade extension

| | |
|---|---|
| **Does what** | `tick(...)` gains `boolean lowGravity, boolean lbnpCountered` parameters. Being in low gravity at all always excludes `OSTEOPENIA` from the per-tick rest set (§2's own correction); it only strains when *not* LBNP-countered — the same shape §4a's new `rest` overload exists to make correct; a new `exercise(Player, double sessionSeconds)` calls `restCondition(OSTEOPENIA, ...)` at a real, named boosted rate; a new `maxHealthFactor(Player)` reads §4a's continuous value |
| **Proven how** | Covered by the gametest (§4d) — this class is wiring over an already-tested model, not a new decision |

### 4c · `gravity/OsteopeniaEffect.java` (the attribute-modifier applier)

| | |
|---|---|
| **Does what** | Every player tick: computes `Chronics.maxHealthFactor(player)`, applies it as an `Attributes.MAX_HEALTH` modifier by the exact real pattern `AsteroidGravity.onTick` already proves (fixed `Identifier`, `ADD_MULTIPLIED_BASE`, epsilon-guarded resync, removed outside the asteroid dimension) |
| **Real science** | §2 |
| **Proven how** | Gametest: accumulating real insult measurably lowers a real player's own `Attributes.MAX_HEALTH` value; resting it back down removes the modifier's effect proportionally |

### 4d · Exercise equipment (block) and LBNP sleeping bag (block)

| | |
|---|---|
| **Does what** | Real, interactive blocks; using each calls into §4b's own new façade methods — no new mechanic invented beyond "a real verb calls a real, already-tested façade method" |
| **Player does what** | Right-click to use (exercise, a real timed session) / sleep in (LBNP bag, real vanilla sleep interaction repurposed) |
| **Proven how** | Gametest: using the exercise equipment measurably reduces accumulated osteopenia insult; sleeping in the LBNP bag while otherwise-accruing conditions hold prevents new osteopenia insult for that stretch, while an untreated control player under the identical real forced low-gravity condition keeps accruing |

## 5. Part C — the centrifuge habitat (survey only, not built now)

A motorized rotating torus multiblock: real artificial gravity from real rotation (the standard
real proposal for practical long-duration artificial gravity), tunable by spin rate and radius to
real g the honest formula in §0 can then read as genuinely *above* threshold — the first place in
this mod gravity would be generated by something other than the asteroid's own mass. Real open
questions this document deliberately leaves to its own leaf plan rather than guessing now: how a
multi-position structure gets validated and kept valid as a persistent, standing object (nothing
in this codebase does that yet — §0); whether "sleeping" inside needs a new interaction or repoints
vanilla's own bed mechanic (no bed of any kind exists in this mod's fiction so far, checked against
the real source tree); how continuous rotation actually renders somewhere a player positioned
inside can see it turn, learning directly from the reverted pump-impeller's own real lesson; and
the real spin-up power draw and standing maintenance load PLAN.md's own text already commits to.

## 6. Test plan (rule 12)

1. **`Chronic.rest(seconds, excluding)`**: an excluded condition is completely unaffected while
   every other non-excluded, non-scarred condition still recovers normally — the row that matters
   most, since this is the real bug fix a second independent real cause needed before it could
   exist safely.
2. **`Chronic.maxHealthFactor()`**: continuous with accumulated insult, reaches its real floor
   exactly at `SCARRING_THRESHOLD` and never below it.
3. **`Chronics.exercise`**: reduces osteopenia insult by the real, named amount and touches no
   other condition.
4. **End to end (gametest)**: a player forced into real low gravity with no counter accrues
   osteopenia and measurably loses max HP over real simulated time; an identical player who uses
   the exercise equipment partway through accrues less; an identical player sleeping in the LBNP
   bag accrues none for that stretch, while the diagnosis correctly reads only `OSTEOPENIA` (never
   `SCARRED_LUNGS`/`MARROW_DAMAGE`, which have no cause present).

**Mutations, performed and reverted:** `rest(seconds, excluding)` changed to ignore the excluding
set entirely — `restExcludingLeavesTheNamedConditionUntouchedButRestsEverythingElse` failed exactly
as expected. `maxHealthFactor` changed to a binary `hasScarred`-style flip instead of a continuous
fraction — `maxHealthFactorIsContinuousAndNeverReachesZero` failed exactly as expected. Both
reverted after confirming the failure.

## 7. Deliberate simplifications, named (rule 8)

- **The honest gravity threshold is checked as a flat dimension fact (asteroid = always below),
  not `Microgravity.gravityMultiplierAt`'s own position-dependent rim-vs-centre falloff** — every
  real value that curve can produce is already far below a real 0.5 g threshold, so modelling the
  shape here would be precision this mechanic cannot yet use (§0). Part C's own centrifuge is where
  a real position-dependent g value first matters, and it gets its own real formula there.
- **Osteopenia is a deliberate, named exception to `Chronic`'s own "move a line, not a bar"
  doctrine** (§1), not a second instance of the pattern the doctrine argues against.
- **The exercise session's own recovery credit is a fixed, named amount per real use, not a
  continuous passive rate** — real countermeasure exercise is something an astronaut actively
  does, on a schedule, not a passive aura.
- **No neutral "which counter is enough" balance number is claimed** — PLAN.md's own "slow" vs
  "halts" vs "the real fix" ordering is a real, relative claim about *kind* of effect, and this
  document keeps it that way rather than inventing false precision about exact rates before any
  playtest.
