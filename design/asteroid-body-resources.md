# Leaf plan — resource floors for the bounded body

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Every test is a player scenario (rule 11) entered through the
> door the player uses (rule 13); plan the test before writing it (rule 12) and prove it can fail.

Status: **leaf plan, written before code, implemented.** Answers a real question raised after
B1 shipped: *the asteroid is now finite — is there still enough ore?* Depends on B1
([asteroid-body-b1.md](asteroid-body-b1.md)).

---

## 0. The question, answered with real numbers first

Bounding the world ([asteroid-body.md](asteroid-body.md)) makes every ore's total supply a real,
computable number instead of an unbounded one. Before writing any code, the actual numbers:

| Ore | Band | Exact band volume | Expected total at today's probability |
|---|---|---|---|
| Chlorate | 0.72 < t < 0.95 | 9,344,593 | **93,446** |
| Hematite | t < 0.80 | 9,882,596 | **118,591** |
| Ilmenite | t < 0.55 | 3,211,361 | **28,902** |
| Metal-rich | t < 0.62, × real noise-pass fraction | 4,600,194 × ~0.4–0.7% | **~4,000–7,000** |

The first three are exact — `bandVolume`'s `T³` scaling is a real geometric identity, not an
approximation (§1). Metal-rich needs the ore-noise field's actual exceedance fraction above its
`0.62` threshold, which has no closed form; **measured directly** by constructing a real
`ImprovedNoise` from a bare `RandomSource` (needs no game bootstrap — confirmed from its
constructor) and sampling it across a large grid at the generator's real `1/34` scale, across four
seeds: **0.39%–0.68%**.

**The honest answer: none of the four ores are actually scarce at today's radius (240) and
thresholds.** `ExpeditionTest`'s own accounting for one real recipe chain needs 7 hematite; the
totals above are one to two orders of magnitude beyond anything a playthrough will spend. The
worry that prompted this leaf does not hold up numerically as stated.

---

## 1. What gets built anyway, and why

A worry not materializing today does not mean the mechanism asked for is pointless. **The real
risk is a *future* change** — a smaller `EQUATORIAL_RADIUS`, a narrowed t-band — silently
reintroducing scarcity because nobody re-ran this arithmetic by hand. So the fix is not a one-time
tuning pass; it is making the probabilities **self-correct**, so a future geometry change cannot
regress supply without the code itself noticing.

### 1.1 `AsteroidBody.bandVolume` — exact, not sampled

`{t < T}` is itself an oblate spheroid, scaled by `T` in all three axes from the whole body
(because `shellCoordinate` is linear in both `r` and `y − CENTRE_Y`). A uniform linear scaling of
a solid by `T` scales its volume by `T³`. So `bandVolume(tLow, tHigh) = (tHigh³ − tLow³) ·
totalVolume()` is a real identity — the same reasoning [asteroid-body-b1.md](asteroid-body-b1.md)
already used for the shape itself, applied to its volume.

### 1.2 `ResourceFloor.probabilityForFloor` — a pure `max`

`probability = max(baseProbability, minimumTotalCount / bandVolume)`. Never lowers a probability
that was already generous; only raises one that would fall short of a declared floor. Minecraft-
free (`sim/ore`, rule 1).

### 1.3 The one ore the formula cannot pin exactly

Metal-rich's band is also gated by the ore-noise field, whose real pass-fraction is per-world
(seed-dependent) and unknowable at generation time by a per-block check. The floor uses the
**worst of the four sampled seeds** (0.39%) as a deliberately conservative stand-in — named as an
approximation, not presented as exact the way the other three are.

---

## 2. Rule-10 plan

| | |
|---|---|
| **Does what** | Guarantees each ore's expected total across the whole body never falls below a declared floor, computed from the body's real geometry rather than hand-tuned once |
| **Player does what** | Never notices, today — the floors don't currently engage. Would notice a future geometry change *not* silently starving them of an ore, which is the point |
| **Player sees what** | Nothing different right now, by design (§0's numbers) |
| **Learns it how** | N/A — this is infrastructure, not a taught mechanic |
| **Fails how** | If the floor were ever wrong, the failure mode is "an ore feels rarer than intended," which is a balance question, not a hard block — the softlock invariant (PLAN §1.0.2) does not depend on any one ore |
| **Proven how** | Pure arithmetic on `AsteroidBody.bandVolume`/`totalVolume` and `ResourceFloor.probabilityForFloor` — both Minecraft-free, both directly testable. The generator's own four constants cannot be read from `src/test/java` (that sourceset has no Minecraft classpath at all — confirmed, not a gap specific to this leaf), so wiring is checked by source-text inspection, the same pattern `MicrogravityWiringTest` already uses for code that cannot be executed from a plain JUnit test |

---

## 3. Test plan (rule 12)

**Variants.** `bandVolume` at `T=0` (zero), `T=1` (the whole body), a mid value, and confirm
additivity: `bandVolume(0, 0.5) + bandVolume(0.5, 1) == bandVolume(0, 1)`. Out-of-range `T` (< 0,
> 1) clamped rather than producing a nonsensical negative volume. `probabilityForFloor` with a
band volume so large the floor never engages, one so small it must multiply the base
substantially, and the zero/negative-volume guard.

**Player behaviours.** N/A — no player-facing behavior to script; this is a numeric safety net
checked by its own arithmetic.

**World events.** N/A for the same reason.

**Expected outcome.** `totalVolume()` matches the closed-form ellipsoid formula. `bandVolume`'s
three pieces sum to the whole. `probabilityForFloor` never returns less than the base probability
and always returns at least what the floor demands when the band is small enough to need it.

**Deliberately uncovered.** That the generator's four derived constants equal what hand
computation predicts — verified once, by hand, in §0's table (cross-checked against a real,
bootstrapped-game-required reflection attempt that failed for the honest reason recorded in §2,
then against direct Python arithmetic mirroring the Java formula) rather than by an automated
guard, because no test in this codebase can execute `AsteroidChunkGenerator`'s static
initializers without a full Minecraft bootstrap.

**Then prove each test can fail (rule 12's second half). Done, and the second mutation found a
real gap in the test suite itself, not just in the code:**

1. **Mutated `probabilityForFloor` to return `baseProbability` unconditionally**, ignoring the
   floor. Two tests went red (`raisesAProbabilityThatWouldFallShort`,
   `theFloorScalesInverselyWithBandVolume`) — confirmed the floor logic is actually exercised.
2. **Mutated `bandVolume` from `T³` to `T²`, expecting the additivity test to catch it. It did
   not.** Every existing volume test stayed green. The reason: `bandVolume(0,0.5) +
   bandVolume(0.5,1) == bandVolume(0,1)` is a telescoping difference,
   `(f(b)−f(a)) + (f(c)−f(b)) = f(c)−f(a)`, true for *any* power law — and every other test in the
   class only ever compared `T=0` or `T=1`, where every exponent agrees (`0ⁿ=0`, `1ⁿ=1` for all
   `n`). **None of the five original volume tests actually pinned the cube**, despite all five
   passing and looking like real geometry coverage.
3. **Fixed by adding `aFractionalBandMatchesTheCubeLawExactly`**, which checks
   `bandVolume(0, 0.5)` against the closed-form `0.5³ · totalVolume()` directly — a value check
   the T² mutation gets numerically wrong by a factor of two, not merely a shape check. Re-ran
   the same mutation: this test, and only this one, went red.
4. Restored clean, full suite green. Both mutations reverted before commit.

This is recorded in full because it is exactly rule 12's own point: a green suite that never
actually distinguishes the claim it is supposed to protect is a green suite reporting on nothing,
and the only way to find that out is to actually break the thing and watch what does — and does
not — turn red.

---

## 4. Open questions

1. **The floor constants themselves** (50,000 / 50,000 / 20,000 / 2,000) are chosen generous
   relative to real demand, not derived from a formula — rule 41's kind of number.
2. **Metal-rich's conservative fraction (0.39%)** is the worst of four sampled seeds, not a proven
   lower bound. A genuinely adversarial seed could still sample lower; the floor is a strong
   safety margin, not a mathematical guarantee, for this one ore only.
3. **Whether a real bootstrapped-game check should exist** for the generator's own derived
   constants (a gametest, or a `runData`-based assertion) rather than relying on hand
   cross-checking. Named here as future work, not attempted in this leaf.
