# Plan — Barotrauma

> **Before working from this document:** re-read the architecture rules in
> [PLAN.md](../PLAN.md) — rules 1–14 — rather than recalling them. Design before code
> (rule 8), sim first (rule 1), test the player and not the number (rule 11), plan the test
> before writing it and prove it can fail (rule 12), enter through the same door the
> player does (rule 13), and when a scenario cannot be staged move the assertion rather
> than dropping it (rule 14).

Status: **built and mutation-verified — see §5.**

---

## 0. Why this exists

[LORE.md](../LORE.md) log #18 promises it — *"вскроете переборку в лоб, вас швырнёт потоком
и порвёт лёгкие перепадом"* — and the code did not deliver. Opening a bulkhead between a
pressurised sector and vacuum simply equalised the two rooms. Found by auditing the lore
against the simulation.

But the real reason is bigger than a broken promise:

> **Nothing makes the airlock necessary.** While a door onto vacuum costs nothing, the whole
> chain — port, pipe, pump, tank, controller — is optional decoration. A player who can just
> open the door and walk out has no reason to build any of it, and the entire plumbing tier
> never pays off.

This is the rule-7 hazard that the airlock is the instrument for. It is deliberately the
*last* piece of that tier rather than the first: the instruments (analyzer pressure readout,
the airlock panel showing both sides) already shipped, so the warning exists before the
danger does.

## 1. The real mechanism

Two distinct injuries, and only one of them is already modelled:

| Injury | Cause | Timescale | In the mod |
|---|---|---|---|
| Decompression sickness ("the bends") | dissolved N₂ leaving solution as bubbles | minutes | ✅ `DecompressionModel` |
| **Pulmonary barotrauma** | gas in the lungs cannot vent as fast as the surroundings drop | **instant** | ⬅ this |

They are not the same mechanic with different constants (rule 8): the bends are about a
*history* of saturation and are fixed by ascending slowly; barotrauma is about the *rate*
of a single event and is fixed by not opening that door.

**The physics.** Lungs vent through a finite airway. Below roughly 10 kPa/s the glottis
keeps up and nothing happens; past that the transpulmonary difference climbs and the alveoli
tear. Real rapid-decompression research puts injury around a differential the lungs cannot
equalise and lethality where decompression is effectively instantaneous. Two consequences
worth having as gameplay:

- **Rate matters, not absolute pressure.** Standing in vacuum is survivable in a suit;
  *arriving* in vacuum in a quarter of a second is not. This is why an airlock — which bleeds
  the difference off slowly — is the answer rather than a thicker door.
- **A sealed suit is the mitigation**, because you keep the suit's pressure and the
  differential lands on the suit rather than on you.

## 2. The one plan (rule 10)

| | |
|---|---|
| **Does what** | Injures the player when the pressure around them falls faster than their lungs can vent, scaled by how far past that rate it goes |
| **Player does** | Opens a bulkhead onto vacuum without cycling it — or gets caught in a chamber that vents. With a sealed suit, nothing happens |
| **Player sees** | Damage with its own death message, plus the biomonitor ailment; the pressure they were about to cross was already on the analyzer and on the airlock panel |
| **Learns it how** | Log #18 at a wrecked airlock states the rule before the player can meet it; the airlock exists as the safe way to do the same thing |
| **Fails how** | Opening a door onto a big differential hurts, immediately and legibly, and the airlock stops hurting — which is the lesson |
| **Proven how** | MC-free unit tests on the rate curve; a gametest where a player beside a venting chamber is hurt, **and the same player in a sealed suit is not** — the second half is what stops it being a test of "damage happens sometimes" |

## 3. Decomposition

```
B1  sim/physio/Barotrauma    the rate curve, MC-free and unit-tested
B2  Ambient pressure history what the player's surroundings were last tick
B3  Application              damage type, suit mitigation, biomonitor ailment
B4  Verification             unit tests + the suited/unsuited gametest pair
```

**B1 first and alone**, per rule 1: the curve is the part that must be provable, and it has
no business knowing what a player is.

## 4. Test plan (rule 12 — before the tests)

| Enumerate | Rows |
|---|---|
| **Variants** | no change; slow bleed under the safe rate; a drop just past it; a full 101→0 kPa in one step; a *rise* in pressure (repressurising) |
| **Player behaviours** | opens the bulkhead onto vacuum unsuited; the same in a sealed suit; cycles the airlock properly instead; stands in a room that someone else vents |
| **World events** | a chamber pumped down around them by an airlock (slow — must not hurt); a wall broken open to space (fast — must hurt) |
| **Expected** | injury only when the *rate* exceeds the airway limit, never on a rise, never through a sealed suit |

**The row that matters most:** *pumping a chamber down around the player must not injure
them.* An airlock that hurt the person inside it would make the safe route as bad as the
unsafe one, and the mechanic would teach nothing. That is the assertion this design most
needs, so it is the one written first.

**Mutation checks planned:** make injury scale with absolute pressure rather than rate → the
airlock-is-safe test goes red; ignore the suit → the suited half goes red; drop the sign
check → repressurising injures.

---

## 5. Built — what was actually proven, and what could not be

Status: **done.** `Barotrauma` (`sim/physio`), `ModDamageTypes.BAROTRAUMA`,
`Ailment.BAROTRAUMA` on the biomonitor, `ModAttachments.LAST_AMBIENT_KPA`, and
`AtmosphereEvents.applyBarotrauma` inside the physiology tick.

**The three planned mutations, all run:**

| Mutation | Result |
|---|---|
| injury scales with absolute pressure rather than rate | 5 unit tests red **and** the airlock scenario red — *"Cycling an airlock injured the person inside it (18.0 damage)"* |
| ignore the suit | `aSealedSuitIsUntouchedByTheWorstOfIt` red |
| drop the sign check, so `\|ΔP\|` is used | `risingPressureNeverInjures` red |

**A fourth, added after the fact and worth more than the other three:** deleting the single
`applyBarotrauma(…)` line from `tickPhysiology` — the whole mechanic gone, and every test
above still green, because they all enter through the model rather than the tick. That gap
is now closed by `PhysiologyWiringTest`, which is itself mutation-verified against exactly
that deletion. This is rule 13 in miniature: the maths had four tests and the *wiring* had
none.

**What could not be staged** (rule 14): a test player in a sealed suit. Equipment slots are
granted on join and no harness player joins, so every one of them reports an empty suit
however it is fitted — `SuitLoadout.fit` on a mock or a fake player silently does nothing.
The suit branch therefore lives in `Barotrauma.damage(boolean sealedSuit, …)` and is asserted
both ways in `BarotraumaTest`; the lookup it wraps is covered by the suit scenarios. The
scenario says so at the point it stops short rather than quietly omitting the half.

**Still owed to this feature:** nothing automated can show that the *player* loses hearts —
`hurtServer` needs a real `ServerPlayer`. Breaking a wall open next to yourself unsuited, in
`runClient`, is the check that this actually reaches a person.
