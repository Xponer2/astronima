# Leaf plan — B1, the bounded body

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Every test is a player scenario (rule 11) entered through the
> door the player uses (rule 13); plan the test before writing it (rule 12) and prove it can fail.

Status: **leaf plan, written before code.** First leaf of
[asteroid-body.md](asteroid-body.md). Scope is deliberately one thing: **the shape of the
world**. No core, no astra, no impacts. Everything below was checked against the real
`AsteroidChunkGenerator`, and §1 is what the checking turned up.

---

## 0. What B1 builds

The asteroid stops being an infinite plane and becomes a bounded oblate body: centre `(0, 16, 0)`,
polar radius 80, equatorial radius 240. Past the rim there is no terrain.

**That is all.** The core, the astra field, the richness gradient's tuning and impact delivery are
later leaves and are named here only where B1 has to leave room for them.

---

## 1. What reading the generator turned up

Three findings, two of which would have shipped as bugs.

### 1.1 The bound falls out of the existing loop for free

`fillFromNoise` is `for (int y = minY; y <= surface; y++)`. If `surfaceHeight` returns anything
below `minY` past the rim, **the loop simply does not execute and the column is empty**. No guard,
no early return, no second code path.

`getBaseHeight` and `getBaseColumn` both call the same `surfaceHeight`, so they stay consistent
without being touched. One function carries the whole bound.

### 1.2 **The ore gates are absolute Y, and they invert at the rim** — this is the real find

`selectBlock` gates every resource on absolute height:

```java
chlorate    y >= 40 && y <= surface - 4
hematite    y <= 60
ilmenite    y <= 40
metal-rich  y <= 45   (plus the ore-noise pocket)
ice lens    y >= 0 && y <= 80
```

That is correct for a flat world where "low Y" means "deep". **It is wrong the moment the surface
curves.** Near the rim the surface sits at y ≈ 20, so *every block in the column* is below 40, 45
and 60 at once — and the thin rim would generate as the richest ground on the asteroid, with
hematite, ilmenite and metal seams all eligible in the same few metres.

That is exactly backwards from [asteroid-body.md](asteroid-body.md) §4.3, whose whole load-bearing
claim is **richness rises toward the centre**. Shipped naively, the rim would be a strip mine and
the design's answer to finite resources would be dead on arrival.

### 1.3 A flat bottom would make a plateau, not a body

Changing only `surfaceHeight` gives a curved top over a flat floor at y−64 — a dome on a slab. The
rim becomes an 80-block vertical cliff rather than a tapering edge. The body needs a **bottom
curve** too, which means the fill loop's *start* moves as well as its end.

---

## 2. The shape

### 2.1 Constants

| Name | Value | Why |
|---|---|---|
| `CENTRE_Y` | 16 | so the top pole lands on the existing `SURFACE_BASE_Y = 96` |
| `POLAR_RADIUS` | 80 | so the bottom pole lands on the existing `getMinY() = −64` |
| `EQUATORIAL_RADIUS` | 240 | [asteroid-body.md](asteroid-body.md) §6.1 — the one number that wants a playtest |

The first two are not chosen; they are the values that make the generator's own existing constants
the poles of this body.

### 2.2 The half-height, and why relief has to fade

```
r     = hypot(x, z)
half  = POLAR_RADIUS * sqrt(1 − (r / EQUATORIAL_RADIUS)²)        [0 past the rim]
```

Surface and floor are `CENTRE_Y ± half`, with the existing noise relief riding on the top —
**scaled by `half / POLAR_RADIUS`**.

The scaling is not cosmetic. Unscaled, ±24 blocks of relief where the body is two blocks thick
produces terrain above and below a rim that has no room for it: holes, floating shelves, and a
boundary that reads as broken rather than as an edge. Fading the relief with thickness makes the
rim converge cleanly to a line.

### 2.3 The shell coordinate — one number replaces every depth gate

The fix for §1.2. For an oblate body the honest "how deep am I" is the **normalised ellipsoidal
radius**:

```
t = sqrt( (r / EQUATORIAL_RADIUS)²  +  ((y − CENTRE_Y) / POLAR_RADIUS)² )
```

`t = 0` at the core, `t = 1` at the skin, everywhere, in every direction.

Every gate in `selectBlock` is re-expressed in `t` instead of absolute `y`:

| Was | Becomes | Reads as |
|---|---|---|
| `y > surface − 3` (regolith) | `t > 0.97` | the weathered skin |
| `y ≥ 40 && y ≤ surface−4` (chlorate) | `0.72 < t < 0.95` | shallow crust |
| `y ≥ 0 && y ≤ 80` (ice) | `0.45 < t < 0.85` | the middle depths |
| `y ≤ 60` (hematite) | `t < 0.80` | below the ice |
| `y ≤ 45` (metal-rich) | `t < 0.62` | deep |
| `y ≤ 40` (ilmenite) | `t < 0.55` | deeper still |

The bands are chosen so that **a column at the centre generates approximately what it generates
today** — the early game keeps its character and the existing ore chain keeps its pacing. What
changes is that the same bands now curve with the body, so §4.3's richness gradient is true by
construction rather than by tuning.

**Thresholds are first estimates, not results.** They are the leaf's own playtest number.

---

## 3. Rule-10 plan

| | |
|---|---|
| **Does what** | Makes the world a finite oblate body: a curved top, a curved underside, a rim past which nothing generates, and every resource band following the body's shape instead of absolute height |
| **Player does what** | Walks outward. The ground falls away, the sky opens, and eventually there is an edge with space under it. Digs inward instead of only down, because inward is where the bands are |
| **Player sees what** | The horizon dropping as they walk out; a rim that tapers rather than a cliff; over the edge, nothing. Ore that gets better toward the middle of the rock rather than merely lower |
| **Learns it how** | By walking. The shape teaches itself and needs no page — the cheapest teaching available anywhere in this mod |
| **Fails how** | Walking off the rim is a vacuum death the mod already models fully. Thin rim rock breaking under you is the same. Neither needs a new failure mode |
| **Proven how** | `AsteroidBodyTest` — pure arithmetic over the shape functions, no world needed: nothing past the rim in any direction, terrain everywhere inside, the surface matching the spheroid within the relief band, `t` behaving at the poles and the equator, and direction-agnosticism pinned directly (`hypotCollapsesDirectionToOneNumber`). **Real generated chunks are a named gap, not a silent one** — see §4 |

---

## 4. Test plan (rule 12)

**Variants.** `r` = 0, R/4, R/2, 3R/4, R−1, R, R+1, 2R. **Eight directions** — a radial term
written against `x` alone passes every one-axis test, which is the single most likely bug in this
change. `y` at the top pole, `CENTRE_Y`, the bottom pole, one below `minY`. `t` at the centre, on
the axis at the pole, on the equator at the rim, and outside. Ore bands sampled at each `t`
threshold and just either side.

**Player behaviours.** Walks a straight line from origin to past the rim. Digs straight down at
r = 0 (160 blocks of rock) and at r = 0.9 R (a few). Stands on the rim edge. Builds out past it.
Mines a neighbourhood out and goes looking for the next.

**World events.** Chunk generation at the rim from both sides, and at a chunk boundary that
straddles it. Reload of a rim chunk. A world generated before this change, loaded after (§6).

**Expected outcome.** The headline claims:

1. **No block generates at any `(x, z)` with `hypot(x,z) > EQUATORIAL_RADIUS`, in all eight
   directions.**
2. Terrain generates at every `(x, z)` inside it.
3. Surface height at sampled radii equals `CENTRE_Y + half(r)` within `±SURFACE_RELIEF·half/POLAR`.
4. The body has a curved underside: the lowest solid block at r = R/2 is above the lowest at r = 0.
5. Ore band membership is ordered by `t` and matches §2.3 — and **metal-rich density at r = 0
   exceeds that near the rim**, which is §4.3's claim and the one a naive port gets backwards.

**Deliberately uncovered.** Whether 480 blocks across *feels* right — `PLAYTEST.md`, and it is the
most important thing to check by hand in this change. Whether the rim *looks* like an edge rather
than a bug (rule 4's `runClient`).

**Then prove each test can fail (rule 12's second half). Done, on the built `AsteroidBodyTest`:**

1. **Removed the `ratio >= 1.0` clamp in `halfHeight`**, letting it go negative-under-the-root
   (NaN) past the rim instead of zero. `pastTheRimHalfHeightStaysZeroRatherThanGoingNegative` went
   red. Confirms the rim test is not merely sampling inside the body.
2. **Dropped `shellCoordinate`'s axial term**, collapsing it to `a` alone — the direct analogue of
   "the radial term written against one axis only." Four tests went red at once
   (`theTopPoleIsOne`, `theBottomPoleIsOne`, `isNotClampedPastTheShell`,
   `hypotCollapsesDirectionToOneNumber`), confirming the poles and the direction-agnosticism check
   both actually depend on the axial term rather than passing by construction.
3. Restored clean, full suite green. Both mutations reverted before commit.

**What remains undone, named rather than hidden:** the ore-gate richness ordering (mutation #3 in
the original plan — "restore one gate to absolute `y`") and the real-chunk rim sampling (mutation
#4 — relief-scaling holes) both need a bootstrapped `ChunkGenerator`, which **nothing in this
codebase does yet from a plain JUnit test** (checked: no existing test instantiates
`RandomState`/`ChunkGenerator`). Building that harness is bigger than this leaf. Until it exists,
those two claims are verified only by manual play — walking outward from spawn and watching ore
density change, and looking over the rim — which is `PLAYTEST.md`'s job, not a substitute for it.

---

## 5. What B1 deliberately leaves out

- **The core.** `(0, 16, 0)` is the centre of the shape and nothing is placed there yet.
- **Astra.** The field's radial gradient will use the same `t` and is a later leaf.
- **Impacts.** [asteroid-body.md](asteroid-body.md) §4.4 needs `ImpactSchedule` wiring of its own.
- **Bedrock or a floor guard.** The body's underside now curves away from `minY` everywhere except
  the exact centre, so falling out of the world becomes reachable in a way it was not. **Whether
  that is a hazard or a bug is a real question and it is not answered here** — it is the first
  thing the rim leaf has to decide.
- **Gravity.** [asteroid-body.md](asteroid-body.md) §4.7 decides it — direction stays −Y as a named
  simplification, magnitude falls toward the rim on the spin argument — but B1 ships the *shape*
  only. **This ordering is deliberate and worth stating:** shipping curved terrain under uniform
  gravity for one leaf is a working, playable state (the rim is a steep hill you walk down), while
  shipping the gravity gradient without the shape would be a number with nothing to explain it.
  Gravity is **B2**, and it is the natural next leaf.

---

## 6. The one thing that must be answered before this ships

**Existing saves.** Terrain generation is being changed, so every already-generated world gets a
seam where old chunks meet new ones — old chunks keep their flat infinite terrain, new ones curve
away and stop.

The assumption this plan proceeds under, stated rather than assumed: **the mod is
`1.0-SNAPSHOT` with no public release, so existing worlds are development worlds and are
disposable.** B1 ships with that stated in the changelog and no migration.

**That assumption expires the day the mod is released to anyone.** After that, this change needs
either a world-version gate or an explicit "new world required" notice, and it is cheaper to
decide then than to discover it from a bug report.
