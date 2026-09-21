# Leaf plan — the field, live: astra at a real position, and its first visible consequence

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **◐ built, 2026-08-30, not yet verified in `runClient`.** Parent frame:
[astra-core.md](astra-core.md), elaborated by [astra-systems.md](astra-systems.md) §3.1/§3.2
(layer I, reading) and [astra-phenomena.md](astra-phenomena.md) §2.1/§2.2 (fluorescence and
colour). Geometry: [asteroid-body.md](asteroid-body.md) §5 (the field's gradient is radial distance
from the core at `(0, 16, 0)`). Sim already built: `sim/astra/AstraField` — this leaf does not
change it, it gives it somewhere real to read from. Does **not** touch `AtlasUi.java` or add a
single item — both are later leaves (§7).

**What is actually built, §1 and §2 both:** `sim/astra/AstraFieldGeometry.baselineDensity` — pure,
reusing `AsteroidBody.shellCoordinate` for the radial term and `SkyEventOverride.resolveFlareIntensity`
for the solar term exactly as §1.2 specifies, mutation-tested (`AstraFieldGeometryTest`, both real
claims — monotonic fall to the rim, a flare genuinely thickening the field — proven to catch a
planted mutation, run red, then reverted). Given two honest consumers per rule 13:
`/astronima magic astra here` (the debug door, matching every prior system's own first step) and
`AstraFieldReadingPayload` — a real server→client sync on the coherence meter's own cadence, to
every player in the asteroid dimension, consumed by `client/render/AstraGlowFx`: a player-anchored
Photon effect (`EntityEffectExecutor`, the same "one relayed particle" recipe `RetortPhotonGlow`
already proved out, verified against Photon's real decompiled sources before use, not assumed)
whose size tracks the synced density. **Colour is a named simplification** (§2.3): one fixed
placeholder hue, not yet the real per-position mineral colour crust sounding will eventually give
it. **Not yet done:** anything past this — no per-position depletion/refill storage, no collector,
no item (leaf 2 and later, unchanged from the plan below). **The one thing this status note cannot
claim:** whether the glow actually reads correctly on screen — rule 4/15's own point, that no
automated gate here draws a frame. A `runClient` pass is still owed before this leaf is called done.

---

## 0. Why this leaf, and only this leaf, is first

Three independent documents — [astra-content.md](astra-content.md) §10, [astra-phenomena.md](astra-phenomena.md)
§4, and [astra-systems.md](astra-systems.md) §2 — converge on the identical answer to "what do you
build first," for the identical reason: **everything else in the tier reads a position's astra
density.** The collector, the meter, the sounder, the well, every phenomenon in
`astra-phenomena.md` §2 — all of them are consumers of one query that does not exist yet:
*given a real position in the world and the current moment, how much astra is here?* Building that
query once, and giving it one honest, cheap first consumer, is worth more than starting on any
single machine, because every later leaf inherits it instead of re-deriving it (rule 46).

**What this leaf deliberately is not.** No collector, no extraction, no depletion, no vessel, no
item, no block, no ritual, no Atlas tab. Those all need something to act *on* — a place that can be
swept and can run out — and that is next (§7). This leaf builds the thing under all of them: the
field itself, real, queryable, and its first, cheapest, most honest visible consequence.

---

## 1. The query: astra density at a real position

### 1.1 What already exists, read from the source, not assumed

`AstraField.densityAfterSweep`/`swept`/`refillTimeConstantSeconds`/`refilled`/`isBurnt` are pure
functions of `currentDensity` and `baselineDensity` — they take a baseline as a parameter and know
nothing about where it comes from. `/astronima magic astra <baseline_density>` (the current
honest-first-consumer) supplies that baseline by hand, exactly as documented in its own class
comment: "the field's own world geometry... is a separate, larger leaf... deliberately not this
one's job." **This leaf is that job's first half.**

### 1.2 What this leaf adds: `baselineAstraDensity(position, gameTime)`

A new pure function — MC-free where it can be (a 3D position and a radial distance are plain
doubles; only the caller that resolves a real `BlockPos`/`ServerLevel` into those numbers touches
Minecraft types, matching every other sim class's split). Two real inputs, per
[astra-core.md](astra-core.md) §3's own list of what the field's baseline actually depends on:

1. **Radial distance from the core.** [asteroid-body.md](asteroid-body.md) fixes the core at
   `(0, 16, 0)`; distance is plain 3D Euclidean distance from that point (not from the surface, not
   depth — the resolved geometry replaced "deeper is richer" with "closer to the core is richer"
   and this is where that replacement actually lands in code for the first time).
2. **Solar phase.** [astra-core.md](astra-core.md) §2.2/§3: core output — and therefore the whole
   field — tracks solar activity. Whatever the sky system's existing solar-activity reading is
   (flare forecasting's own state, or the sky schedule's solar-cycle phase — **verify the actual
   class and API against the decompiled/real source before wiring this, rule 2, not by name from
   this document**) becomes a multiplier on the radial curve, not a second independent gradient.

**The curve's shape is a rule-41 number, stated as what the player experiences, not guessed as a
formula:**

- **At the rim** (`r` near or past [asteroid-body.md](asteroid-body.md)'s equatorial radius),
  density reads as astra-core.md §3 already promises for the game's opening hours: **imperceptibly
  low.** This is not a simplification of that claim — it is exactly where the game begins, so the
  claim has to hold there without qualification.
- **At ordinary working depth** — where a player digs in the game's early-to-mid hours — the field
  is faint but real: an instrument built later (§7) reads it plainly, and (§2 below) the ground
  itself carries an honest hint before any instrument exists.
- **Near the core** — depths past where anyone currently has a reason to dig — density rises
  sharply and non-linearly, so that most of the traversable rock reads as "working depth" rather
  than the curve being a gentle ramp from one extreme to the other. This is the same shape
  [asteroid-body.md](asteroid-body.md) §4.3 already commits to for ore richness (concentration
  rising toward the centre); astra's curve should be steeper, because unlike ore the player is
  never meant to *casually* reach a rich astra site early — the whole three-act arc
  ([astra-core.md](astra-core.md) §4.2) depends on richness being a real destination, not the
  default.

The exact function (which monotonic curve, what floor, what the solar multiplier's range is) is an
implementation decision for whoever writes the leaf's code, tuned by playtest — this section fixes
the *shape* only, per rule 41, the same way `AstraField`'s own class comment already treats
`SWEEP_FRACTION` as "not settled here."

### 1.3 What this leaf does not add

**No persisted depletion state.** Nothing can deplete the field yet — there is no collector — so
there is nothing to save. `baselineAstraDensity` is a pure read of world geometry and the sky
clock, computed fresh every call, exactly like `Atmosphere`'s room lookups are computed fresh and
cached rather than eagerly ticked. The `SavedData`-backed per-cell depletion store (mirroring
`Atmosphere`'s own `SavedData`/lazy-touch shape) is §7's leaf 2 problem, and it is a **smaller**
problem once this leaf exists, because leaf 2 only has to add "subtract what has been swept from
this baseline," never re-derive the baseline itself.

---

## 2. The first visible consequence: ambient fluorescence

### 2.1 Why this, and not a block or an item, is the second half of the same leaf

[astra-phenomena.md](astra-phenomena.md) §2.1 and §4 both call this "the cheapest large visual win
in the whole design... the tier stops looking like a physics mod before a single machine exists."
It is also the leaf's own honest consumer (rule 13): a query with no reader is dead code by
`sim/physio`'s own precedent (rule 14's guard), and fluorescence is a reader that needs no new item,
block, or recipe to exist.

**What it is:** a faint, local, density-driven glow near the player — not a world-visible landmark
(that needs a fixed installation, §7's later leaves), a **personal** signal that the ground here is
different from the ground twenty blocks back. Real precedent already in this codebase for exactly
this "runtime-injected Photon effect driven by a model value every frame" shape:
`RetortPhotonGlow` — a `ParticleEmitter` whose `setStartSize`/`setStartColor` are overwritten from
`SolarRetortBlockEntity.Glow`'s live state, not baked into the authored asset. This leaf follows
that shape, anchored to the player instead of a block.

### 2.2 The cheap-query requirement, named rather than assumed away

[astra-phenomena.md](astra-phenomena.md) §6 and [astra-content.md](astra-content.md) §12 both name
"the field query's budget" as an open question needing a prototype before any phenomenon is built,
with rules 53–55 open. This leaf answers it **for this one consumer, not in general**: the client
does not evaluate `baselineAstraDensity` itself every frame. The server computes it **at the
player's own position**, at the same cadence `CoherenceReading` already syncs a held instrument's
reading, and pushes one small value to the client — the identical "compute server-side, publish,
read on the client" shape rule 26 already requires of every instrument in this mod. **This
sidesteps the hard version of the open question** (many arbitrary sample points per frame, for a
true volumetric render) entirely, because a personal ambient effect only ever needs one point: the
player. The hard version — a well visible from a ridge, §7's later work — is exactly where that
open question has to be answered for real, and this leaf does not pretend to have done that.

### 2.3 Colour — simplified, named per rule 8

[astra-phenomena.md](astra-phenomena.md) §2.2 wants the glow's colour to be the crust-sounding
signature — what mineral column is under the player. **That system does not exist yet** (it is
branch 3, a later leaf, §7). Building a fake version of it here to make this leaf prettier would be
exactly the mistake rule 46 warns against — a second, throwaway copy of a model that has not been
designed yet. **Simplified, honestly:** this leaf's glow carries **one fixed reference hue** — the
core's own characteristic colour, standing in for "the signal before the crust does anything to
it" — via `sim/magic/WavelengthColor`, the same real, already-guarded port every other coloured
thing in this tier uses. Brightness is the only variable, and it is density. Colour becomes
meaningful (the mineral-column payoff [astra-phenomena.md](astra-phenomena.md) §2.2 actually wants)
once the Sounding leaf lands.

---

## 3. Rule-10 plan

| | |
|---|---|
| **Does what** | Gives the astra field a real position to be read at — radial distance from the resolved core location, modulated by solar phase — and gives that reading its first, cheapest visible consequence: a faint personal glow whose brightness is the density there |
| **Player does what** | Nothing new to learn or operate. They dig, as always. Near the rim, nothing is different. As they go inward and down, over many play sessions, the ground starts to look subtly different at night — before they own a single instrument or know why |
| **Player sees what** | A faint ambient tint near the player, strength tied to how close to the core they are and to the solar cycle's current phase. Imperceptible at the rim, matching astra-core.md §3's own claim exactly where the game begins |
| **Learns it how** | Nothing is explained yet — this is deliberately pre-instrument, pre-codex. It is the same "notices something is off" beat astra-core.md §12's own rule-10 table names as the tier's opening move, now with something real underneath it for the first time |
| **Fails how** | If the query is wrong, the glow reads as flat or random rather than tracking real geometry — which is exactly what the test in §4 below is built to catch, not a runtime failure the player would see as an error |
| **Proven how** | `baselineAstraDensity` is pure and exhaustively testable without Minecraft: monotonic in radial distance, tracks the solar multiplier, matches the imperceptible-at-rim and rising-near-core shape stated in §1.2. The client consequence is a `runClient` check plus a held-arithmetic guard (rule 15/46): the synced density at a known test position must equal the model's own value for that position, not a client-side re-derivation of it |

---

## 4. Test plan (rule 12), written before any test

**Variants.** Radial distance at: the rim, a representative working depth, near the core, and past
the rim (outside the body entirely — must not read as *richer* than the rim, a real risk if the
curve is a naive function of distance alone rather than distance-*inside-the-body*). Solar phase at
minimum and maximum activity, and at a flare peak. The four cardinal directions and two diagonals
from the core (asteroid-body.md §8's own guard against a term that secretly only depends on one
axis). A player standing exactly at the core's coordinates (must not divide by zero or blow up).

**Player behaviours.** Walks in a straight line from the rim to the centre and back. Stands still
through a solar cycle. Leaves the asteroid body entirely (past the rim, into space) and checks the
reading does not lie. Digs straight toward the core out of curiosity long before any instrument
would tell them to.

**World events.** The player's dimension changes (must not report a stale reading in the wrong
world). A flare firing while the player stands still (must move the reading, not just log it). The
sync payload arriving out of order or being dropped for one tick (must not desync into a stuck
glow — matches rule 26's existing discipline for every other instrument in this mod).

**Expected outcome.** The headline claims: density at the rim reads as imperceptible; density
strictly increases as radial distance strictly decreases, at every sampled direction, not just one
axis; density outside the body is at or below the rim's own reading, never higher; the value the
glow renders from equals the value the model reports for that exact position and moment, not an
approximation drifting from it.

**Deliberately uncovered.** Whether the glow *looks* magical rather than merely present —
`runClient` and a `PLAYTEST.md` entry, per every other purely visual claim in this tier's own test
plans (astra-core.md §13, astra-phenomena.md §5).

**Then prove each test can fail (rule 12's second half).** Flatten the radial term to a constant
and confirm the monotonicity test goes red. Make the curve depend on `x` alone (dropping `y`/`z`)
and confirm the diagonal samples catch it — the exact mutation asteroid-body.md §8 already found
necessary for its own radial term. Remove the solar multiplier and confirm the flare-response test
catches it. Desync the client reading from the server model by one stale tick on purpose and
confirm the held-arithmetic guard catches it, not just a visual "looks about right."

---

## 5. What comes after this leaf — the roadmap, not yet planned in leaf detail

Per rule 10, none of the following is planned in code-ready detail here — each gets its own
leaf-plan document before it is built. This section exists so the sequence is visible and nothing
gets built out of order by accident.

| # | Leaf | Unblocks | Depends on |
|---|---|---|---|
| **2** | The collector, the field meter, and real depletion/refill storage. **Built, 2026-08-30:** [astra-extraction-loop.md](astra-extraction-loop.md) | The actual extraction loop — sweeping, burning, refilling, for real, in the real world. astra-core.md §13's "does depletion survive save/load and chunk reload" claim is now proven | This leaf's query |
| **3** | Crust sounding — the eleven-band alphabet, the sounder instrument, and the "unaccounted band 11" discovery hook. **Built, 2026-08-30:** [astra-crust-sounding.md](astra-crust-sounding.md) — real per-position glow colour is the one piece still deferred | The tier's real aspect system, the prospecting payoff, and the honest reason a player first suspects a core exists | Leaf 2 (an instrument to build the sounder from) |
| **4** | Precipitation — the tier's first material, raw asterium, from concentrated astra. **Built, 2026-08-30:** [astra-precipitation.md](astra-precipitation.md) | The materials roster's first real, reachable member (astra-core.md §6, resolved 2026-08-30) — now a real item, `asterium_grains`. Later alloys and the ritual grammar's anchors can build on it | Leaf 2 (something has to concentrate astra enough to precipitate it) |
| **5** | A first-pass ritual grammar vocabulary and the first real ritual (the Precipitation Rite), proving astra-core.md §5.1's live-draw/deplete/stall mechanic against real code. **Mechanic built, 2026-08-30 — the multiblock itself still to come:** [astra-ritual-grammar.md](astra-ritual-grammar.md) | The "rituals" half of this session's ask — the live-draw/stall outcome is real and mutation-tested; a player still cannot build one yet | Leaf 4 (a ritual needs materials to be built from) |
| **6** | The Atlas's new realm — [astra-atlas-scope.md](astra-atlas-scope.md)'s resolved scope, built for real: The Rock tab, and astra nodes inside the generalised Understanding tab | "Pulling astra content into the Atlas," this session's other headline ask | Leaves 2–5 (there has to be real content to show) |

**Why the Atlas is last, not first, stated plainly.** Every other leaf produces something a player
experiences directly, in the world, with the existing debug-command-then-instrument pattern this
project has used for every prior system (`/astronima magic astra` → the meter → the screen). Building
the Atlas's new realm before any astra content exists to put in it would be building a screen for
data that does not exist yet — the same mistake `CelestialAtlasItem` itself already made once,
recorded honestly in [astra-research.md](astra-research.md) §5.2 as "an idea... not a rule-10 leaf
plan," and worth not repeating in the other direction.

---

## 6. Open questions carried forward, not resolved by this leaf

1. **The exact baseline curve function** (§1.2) — a playtest number, per rule 41, not fixed here.
2. **The real API for reading current solar/flare phase** (§1.2) — needs verifying against the
   actual sky/flare source before this leaf's code is written (rule 2).
3. **The harder field-query-budget question** (§2.2) — a true multi-point volumetric render, needed
   once fixed installations (wells, the fixed extractor) exist and need to be visible at range. Not
   solved here; this leaf's single-point sync sidesteps it rather than answering it.
4. **Whether fluorescence should ever be real block light versus particles/fog**
   ([astra-phenomena.md](astra-phenomena.md) §2.1's own named fallback) — this leaf assumes
   particles from the start rather than attempting block light first, since the performance risk is
   named and understood in advance; worth confirming with a `runClient` spike before committing
   further phenomena to the same approach.
