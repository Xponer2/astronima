# Leaf plan — B2, gravity toward the rim

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Every test is a player scenario (rule 11) entered through the
> door the player uses (rule 13); plan the test before writing it (rule 12) and prove it can fail.

Status: **leaf plan, written before code.** Second leaf of [asteroid-body.md](asteroid-body.md),
implementing §4.7. Depends on B1 (`AsteroidBody`, shipped —
[asteroid-body-b1.md](asteroid-body-b1.md)).

---

## 0. What B2 builds

Gravity's magnitude stops being the single constant `Microgravity.GRAVITY_MULTIPLIER` and becomes
a function of horizontal distance from the spin axis: full strength near the centre, falling
toward a floor at the rim, on the spin/centrifugal argument [asteroid-body.md](asteroid-body.md)
§4.7 already makes. **Direction stays −Y**, unchanged, a named simplification.

---

## 1. What checking the real code turned up

### 1.1 The boots are load-bearing, and a naive change breaks them silently

`GRAVITY_MULTIPLIER` is not only read by `AsteroidGravity`. `LocomotionAidEvents`'
magnetic-boots grip modifier computes `1.0 / GRAVITY_MULTIPLIER − 1.0` — an **exact algebraic
inverse** of the reduction `AsteroidGravity` applies, constructed so that gripping a metal deck
restores gravity to precisely vanilla. That inverse is only exact because both terms currently
read the same fixed constant.

**The moment gravity becomes position-dependent, this pairing must become position-dependent too,
or the boots quietly go wrong everywhere except the one point where the old constant still happens
to match** — over-correcting near the rim (lighter gravity, same fixed cancellation) and having no
effect at all near the centre if left alone. This is not a hypothetical: it is a real, already
shipped, already tested mechanic that a scope-narrow implementation of B2 would break without
anyone touching `LocomotionAidEvents` at all. Fixing it is in scope; leaving it broken would be an
unnamed regression, which rule 8 does not allow.

### 1.2 The real attribute formula, checked against decompiled sources (rule 2)

`AttributeInstance.calculateValue()`:

```
base   = getBaseValue() [+ ADD_VALUE modifiers]
result = base
result += base * amount        for each ADD_MULTIPLIED_BASE modifier   (sums against base, not compounding)
result *= (1.0 + amount)       for each ADD_MULTIPLIED_TOTAL modifier  (compounds sequentially)
```

With `AsteroidGravity`'s single `ADD_MULTIPLIED_BASE` modifier of amount `g(r) − 1`:

```
result = base + base·(g(r) − 1) = base · g(r)
```

With `LocomotionAidEvents`' `ADD_MULTIPLIED_TOTAL` grip modifier of amount `1/g(r) − 1`, evaluated
against **the same `g(r)` at the same position**:

```
result = base · g(r) · (1 + (1/g(r) − 1)) = base · g(r) · (1/g(r)) = base
```

**The cancellation is exact for any `g(r)`, not only for a constant one**, provided both sides are
evaluated from the same position in the same tick. This is what makes fixing §1.1 straightforward
rather than a redesign: the existing pairing already generalises, it only needed to stop assuming
its input never changes.

### 1.3 `GRAVITY_MULTIPLIER` has other honest consumers that stay untouched

`Microgravity.speedAfterFalling`, `freeFallDistance`, and `sim/sky/RegolithBallistics`' ejecta
range all read the flat constant to *predict* a fall or a throw, for the codex and for impact
debris. These remain scoped out of B2 — see §5.

---

## 2. The falloff

**Reuses `AsteroidBody.halfHeight`'s own curve rather than inventing a second one.** The same
"the body thins toward the rim" fraction that already fades surface relief
([asteroid-body-b1.md](asteroid-body-b1.md) §2.2) does the same job for gravity — which is exactly
[asteroid-body.md](asteroid-body.md) §4.7's own claim that a thinner spun-up body and weaker
effective gravity there are one phenomenon, not two.

```
shapeFraction(r) = halfHeight(r) / POLAR_RADIUS        [1 at the centre, 0 at and past the rim]

g(r) = GRAVITY_MULTIPLIER · ( RIM_GRAVITY_FLOOR + (1 − RIM_GRAVITY_FLOOR) · shapeFraction(r) )
```

At `r = 0`: `g = GRAVITY_MULTIPLIER` (unchanged from today). At `r ≥ EQUATORIAL_RADIUS`:
`g = GRAVITY_MULTIPLIER · RIM_GRAVITY_FLOOR` — never zero, by construction, matching
[asteroid-body.md](asteroid-body.md) §4.7's explicit requirement.

`RIM_GRAVITY_FLOOR` is proposed at **0.15** — rule 41's kind of number, stated as the experience
it should produce ("at the rim you cannot stay down without boots") rather than derived, and it
wants a playtest before it is treated as final.

---

## 3. Where it lands in code

- **`Microgravity.gravityMultiplierAt(double r)`** (new, `sim/gravity`) — the pure function above.
  Minecraft-free, calls `AsteroidBody.halfHeight` (a cross-package `sim/` reference, both already
  Minecraft-free — not a rule-1 violation). `GRAVITY_MULTIPLIER` itself is untouched and remains
  correct as `gravityMultiplierAt(0)`.
- **`AsteroidGravity`** — the modifier's *value* stops being a `static final` constant and is
  computed per tick from `Math.hypot(entity.getX(), entity.getZ())`. The presence check becomes a
  presence **and value** check: if the applied modifier's amount differs from the freshly computed
  one by more than a small epsilon, remove and re-add rather than leaving it stale. Everything else
  — the dimension gate, the per-tick re-check for resilience, `addPermanentModifier` — stays as it
  is.
- **`LocomotionAidEvents`** — `GRIP_GRAVITY` stops being `static final` for the same reason and is
  built per tick from the same `gravityMultiplierAt(r)` call, at the same position, in the same
  tick, so §1.2's cancellation identity actually holds in play rather than only on paper.

**Why not update every tick unconditionally:** `GRAVITY` is a synced attribute — vanilla movement
prediction runs client-side from it. Replacing the modifier every tick regardless of whether the
value moved would mean a sync packet every tick for every entity in the dimension, standing still
or not. The epsilon check keeps the common case (a player who has not moved appreciably) a no-op,
exactly as the original presence check already did for the constant case.

---

## 4. Rule-10 plan

| | |
|---|---|
| **Does what** | Makes gravity's strength fall from full at the centre toward a floor at the rim, and keeps the magnetic boots' grip an exact cancellation of whatever the local value actually is |
| **Player does what** | Walks outward and feels themselves get lighter — longer jumps, flatter arcs, a stumble carrying further. Puts on magnetic boots near the rim and feels normal weight return |
| **Player sees what** | Nothing new to render — this is felt through movement, not drawn. The rim reads as dangerous through how the player's own body behaves there |
| **Learns it how** | By walking out and noticing the change build gradually, the same way B1's shape teaches itself |
| **Fails how** | A player who overcommits to a jump near the rim without boots carries further than they expect and is more likely to leave the ground for good. This is the vacuum-death failure mode the mod already has, arrived at by a new route |
| **Proven how** | `MicrogravityTest` (extended) — pure arithmetic: full strength at `r=0`, the floor at and past the rim, monotonic between, never reaching zero. A new algebraic test pinning §1.2's cancellation identity directly: for a spread of `r` values, `gravityMultiplierAt(r) · (1 + (1/gravityMultiplierAt(r) − 1)) == 1.0`, so a future refactor of either side cannot silently break the pairing without a red test. Real in-game weight is a named gap — see §5 |

---

## 5. Test plan (rule 12)

**Variants.** `r` = 0, `EQUATORIAL_RADIUS`/4, /2, 3/4, −1, exactly, +1, 2×. The cancellation
identity checked at each of those. `RIM_GRAVITY_FLOOR`'s boundary itself (does the floor ever
round to something that reads as zero in practice — a multiplier of `0.15 × 0.22 ≈ 0.033`, about
1/30th of vanilla, still comfortably nonzero).

**Player behaviours.** Walks straight out from the centre and stops periodically to jump, watching
the arc lengthen. Puts boots on before leaving and takes them off at the rim. Sprints off the edge
without boots. Stands still near the rim for an extended time (checks the epsilon-gated update
does not spam).

**World events.** A player teleported directly to the rim (skipping the gradual walk) still gets
the correct value on the very next tick — the resilience the original per-tick re-check was built
for must survive becoming value-aware. Two players at very different radii on the same server tick,
confirming each gets their own value rather than one leaking into the other.

**Expected outcome.** The headline claims: `gravityMultiplierAt(0) == GRAVITY_MULTIPLIER` exactly;
the value is monotonically non-increasing as `r` grows; it never goes below
`GRAVITY_MULTIPLIER · RIM_GRAVITY_FLOOR`; and the cancellation identity holds at every sampled `r`
to floating-point tolerance.

**Deliberately uncovered — named, not hidden.** Whether a real player's actual in-game weight
changes correctly at a real position needs a live `LivingEntity` with a real `GRAVITY` attribute
instance, which the pure-math test above cannot exercise. `AsteroidGravity`'s half (no equipment
needed) is gametest-able in principle — spawn an entity at a known position, tick, read the
attribute. **The boots half is not**: the project's own harness limitation
(`reference-gametest-harness-limits.md`) is that no harness player can wear equipment, and the
grip mechanic is specifically about worn boots. So the boots-at-the-rim claim is verified only by
hand, and is named here rather than quietly assumed correct because the math checks out on paper.

**Then prove each test can fail (rule 12's second half). Done, on the built `MicrogravityTest`:**

1. **Removed the floor term entirely** (`return GRAVITY_MULTIPLIER · shapeFraction` with
   `RIM_GRAVITY_FLOOR` dropped from the mutation). Two tests went red at once:
   `atAndPastTheRimItSettlesOnTheFloorAndNeverBelowIt` (the rim read `0.0` instead of `0.033`,
   as predicted), and — more usefully — `theBootsGripModifierExactlyCancelsThisFunctionAtEveryRadius`
   also failed, since `1/0` breaks the cancellation identity outright. One mutation, two honest
   failures, for the reason they are the same underlying claim.
2. **Simulated the cancellation drift directly**: temporarily made the identity test compute the
   grip amount from the flat `GRAVITY_MULTIPLIER` instead of `gravityMultiplierAt(r)` — the exact
   shape of the regression named in §1.1, where the boots quietly stop reading the local value.
   The identity test went red at every sampled radius except `r = 0`, where the flat constant and
   the local value still coincide by construction — matching the javadoc's own prediction of
   where such a regression would hide.
3. Restored clean, full suite green. Both mutations reverted before commit.

**A correction to this plan's own earlier claim, found while doing the work honestly:** the
original wording said mutating `LocomotionAidEvents.java` itself would flip the identity test red.
**That is not true** — the identity test re-derives the grip amount from
`Microgravity.gravityMultiplierAt(r)` directly and never calls `LocomotionAidEvents` at all, so a
real regression in that file's Java source would currently pass every automated test. Mutation #2
above instead simulated the regression *inside the test*, which proves the test's own logic is
sound but does **not** prove the production wiring is covered. That gap is exactly what §5's
"deliberately uncovered" paragraph already names for the boots — this correction just makes the
scope of that gap precise rather than leaving the "prove it can fail" section overclaiming past it.

---

## 6. Open questions

1. **`RIM_GRAVITY_FLOOR = 0.15`** — a playtest number, not an argument. Section 2.
2. **Whether `speedAfterFalling`/`freeFallDistance`/`RegolithBallistics`' ejecta range should
   become position-aware too** (§1.3). Left as a flat, centre-accurate approximation for now;
   revisit if the rim's degraded prediction accuracy turns out to matter in play.
3. **The epsilon for value-staleness detection** in §3 — small enough not to feel stepped, large
   enough not to spam sync packets while walking slowly. A number, not yet chosen precisely.
