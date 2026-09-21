# Leaf plan — the field remembers: real depletion storage, the meter, and the collector

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **built, 2026-08-30 — leaf 2 complete.** Roadmap leaf 2 of
[astra-field-live.md](astra-field-live.md) §5. Depends on that document's leaf 1
(`AstraFieldGeometry`, built) for the baseline every cell diffuses toward. Elaborates
[astra-systems.md](astra-systems.md) §3.1 (the field meter) and §4.2 (portable collector) into
real, reachable mechanisms — the point at which `sim/astra/AstraField`'s depletion/refill mechanic
(built 2026-08-29, never yet touched by real world state) finally gets somewhere real to act on.

**What §1 actually is now:** `sim/astra/AstraGrid` (pure grid-key packing, mutation-tested — the
`floorDiv`-versus-truncating-division claim proven to catch a planted mutation) and
`astra/AstraFieldStorage` (the real `SavedData`, per §1.1–1.3 below exactly as planned). Its own
headline claim — depletion survives a save/load — is proven by
`scenario_astra_depletion_survives_a_reload`, a real GameTest verified to actually run (the total
gametest count was confirmed to move 591 → 592 by physically removing its `test_instance` JSON and
restoring it, not assumed from the registration alone) and mutation-tested (dropping the saved
timestamp on reload was planted, confirmed to fail the scenario with a real, readable diagnostic,
then reverted). Both of §1.4's debug doors are real: `/astronima magic astra here` now reports the
real, depletion-aware density alongside the plain baseline, and `/astronima magic astra sweep`
performs a real sweep. [astra-field-live.md](astra-field-live.md)'s own ambient glow (leaf 1) was
also repointed through this storage, because leaving it reading only the un-depleted baseline once
depletion was real would have silently broken astra-phenomena.md §2.1's "burnt ground is visibly
dark" promise.

**What §2 and §3 actually are now:** two real, reachable items —
`astronima:astra_field_meter` (a right-click chat report, mirroring `CoherenceMeterItem`'s own
chat-fallback shape exactly, plus a live-while-held HUD, `client/AstraFieldHud.java`, reading the
same real `AstraFieldReadingPayload` the ambient glow already publishes rather than a second one —
closing the "no live HUD yet" gap this section's own text used to name) and `astronima:astra_collector` (a right-click sweep, holding what it collected in a
new `ModDataComponents.ASTRA_HELD` float component on the stack — §3.3's own named "tiny buffer,
no leak modelled" substitute for a real vessel). Both are craftable from the identical optics
palette (`baked_silicate`/`pure_nickel`/`hull_plate`/`iron_rod`) the spectrograph and coherence
meter already use, placed on the same tier rung for the same dependency-depth reason, with real
generated icons (`tools/textures.py`, the astra-blue reference hue shared with the ambient glow —
rule 46), a JEI usage note each, and full EN/RU localisation.

**Proven, not merely built.** `scenario_astra_collector_really_depletes_the_field` drives the real
`Item#use` door (rule 13, the same shape `spectrographExposesAPlateUnderOpenSky` already uses) and
asserts three facts agree: the item's own held amount, the real field's own post-sweep reading, and
`AstraField.swept`'s prediction for that exact baseline — not merely that a number appeared.
Mutation-tested: decoupling the collector's reported amount from what the field storage actually
recorded was planted, confirmed to fail with a real diagnostic naming the exact drift, then
reverted. Full suite green: 1821+ unit tests, 593 gametests (only the two pre-existing, unrelated
KilaGraph locale failures untouched by any of this).

**Decomposed into three sub-parts, per rule 10** — each below gets its own rule-10 table because
each is separately buildable and separately playable, but they share one test plan (§4) because
they share one mechanism and most of the dangerous rows are about how the three interact:

1. **§1 — Storage.** Real per-position depletion state, persisted, lazily refilled on read —
   infrastructure, given its own honest first consumer before either instrument exists (rule 13).
2. **§2 — The field meter.** A held instrument reading real density, including real depletion —
   the first thing that makes "the field remembers" visible to a player, per
   [astra-systems.md](astra-systems.md)'s own layer ordering (Reading before Extracting).
3. **§3 — The portable collector.** The first thing that actually depletes the field and gives the
   player something to show for it — a raw astra charge, held briefly (§5's vessels are a later
   leaf; the collector's own tiny internal buffer is this leaf's honest, named substitute, §3.4).

---

## 1. Storage — the field remembers what was taken

### 1.1 The shape, argued against the real precedent

`Atmosphere extends SavedData`, keyed by real `BlockPos`, rooms discovered lazily and revalidated
only when touched or stale (`freshRoomAt`) — this project's own established shape for "a spatial
simulation that must survive save/load and chunk reload without ticking every cell, every tick."
Astra's field has no rooms to scan, but it has the identical two real requirements: it must survive
reload, and it must not require the server to tick every worked-over volume in the world just to
keep its refill honest.

**Astra's own answer, smaller than a room scan:** because `AstraField.refilled` is already an
exact, closed-form function of elapsed time (not a per-tick simulation step), a cell's whole state
is two numbers — the density it was left at, and the game time it was left at — and its *current*
density is computed **on read**, lazily, exactly the way `Atmosphere` recomputes a room only when
asked and found stale. No per-tick work anywhere. This is smaller than `Atmosphere`'s own shape
because astra's model was already built closed-form (rule 46: reuse what `AstraField` already
proved, do not re-derive a stepped version of it here).

### 1.2 The grid, and why it is not per-block

**A "worked-over volume" is a place, not a block.** [astra-core.md](astra-core.md) §4.1's own
language — "a worked-over volume is burnt" — and
[asteroid-body.md](asteroid-body.md) §5's "sites end up 80–160 blocks apart" both describe
something site-scaled, not block-scaled. Storing one density value per `BlockPos` would let a
player sweep one block, step sideways, and find fresh ground — which is not scarcity, it is a
rounding error shaped like a mechanic.

**The grid cell size is a real rule-41 number, stated as a player experience:** a sweep should feel
like it affects *the ground around you*, not a single block, and multiple sweeps from different
spots within the same rough area should draw on the same shared, thinning supply. Proposed first
pass: **32-block cubes** — big enough that walking a few steps to "reset" the field reads as
obviously cheesing it, small enough that several cells fit inside one 80–160-block site, so a site
is a small neighbourhood of cells rather than one giant one. Tuned by playtest, not fixed here,
exactly like `AstraField`'s own `SWEEP_FRACTION`.

**The key:** a packed `long` from the cell's integer grid coordinates
(`Math.floorDiv(x, CELL_SIZE)`, etc.) — `floorDiv`, not integer division, because a naive `/`
truncates toward zero and gives negative coordinates two different cells on either side of the
origin the wrong sizes; this is exactly the class of off-by-one a radial or grid coordinate
silently gets wrong at zero, the same family of mistake [asteroid-body.md](asteroid-body.md) §8
already tests for on its own axis-collapse mutation.

### 1.3 What a cell stores, and what it does not

Two fields: **the density it was left at**, and **the game time it was left at**. Nothing else.
The baseline is never stored — it is `AstraFieldGeometry.baselineDensity`, a pure function of
position, recomputed on every read (rule 46: one fact, the field's own geometry, read fresh, never
a second copy drifting in a save file). A cell with no entry has never been touched and reads
exactly at baseline — not zero, not an error.

### 1.4 Reachability of the read/write operations, not an item yet

This leaf's own honest first consumer (rule 13), before either instrument exists: extend
`/astronima magic astra here` to report the **real** density (baseline modified by real depletion
state, if any), and add `/astronima magic astra sweep` to actually perform a sweep at the player's
position and report what was collected — the identical escalation `/astronima magic coherence` →
the coherence meter already proved out, and the identical shape `/astronima research reachable`
already uses for "prove the mechanism before the block exists."

### 1.5 Rule-10 plan

| | |
|---|---|
| **Does what** | Remembers, per real grid cell, how depleted the astra field is there, and answers "what is really here right now" lazily, without ticking anything the player is not standing in |
| **Player does what** | Nothing new yet — this is infrastructure. The debug commands (§1.4) are its own first real door, exactly as `AstraField`'s own model got before it |
| **Player sees what** | Not yet — the meter (§2) is the first thing that shows this to a player without a command |
| **Learns it how** | N/A at this sub-leaf; taught by the meter and the collector once they exist |
| **Fails how** | A cell that was never touched must read exactly at baseline, never a stored zero or a stale value from a coordinate collision |
| **Proven how** | A scenario that sweeps a real position, saves/reloads the level, and asserts the depletion is still there — astra-core.md §13's own headline claim, finally testable for real (§4) |

---

## 2. The field meter — the tier's first real instrument

### 2.1 What it reads, and the honest limit of a first pass

Density at the player's position, real depletion included — the same reading
`/astronima magic astra here` already reports, now on a held item with a live HUD, following the
coherence meter's own exact precedent (`CoherenceMeterItem` / `CoherenceHud` /
`CoherenceStatusPayload`). **Simplified, named per rule 8:** [astra-systems.md](astra-systems.md)
§3.1 also wants the two gradients (depth and solar phase) legible on the same instrument; this
first pass shows the number, not yet a Pareto-style decomposition — that refinement is a real
future leaf once there is more than one term to decompose (crust sounding, §7 of
[astra-field-live.md](astra-field-live.md), is what actually gives this instrument a second term
worth showing separately).

### 2.2 Rule-10 plan

| | |
|---|---|
| **Does what** | Shows the player the real astra density where they stand, including whatever their own past sweeps (or nobody's) have done to it |
| **Player does what** | Holds the meter, walks, watches the number move — the exact same "notices something is off, now with a real number under it" beat [astra-core.md](astra-core.md) §12 names as the tier's opening move |
| **Player sees what** | A live reading, and — the meter's one real payoff over the ambient glow — a number that visibly drops after a sweep and visibly recovers over real time, at the same spot |
| **Learns it how** | The instrument itself: reading, sweeping (once §3 exists), reading again is the whole lesson, no codex page required to understand it |
| **Fails how** | A meter with a dead battery or no signal is not this tier's failure mode yet (no power cost decided); the only failure worth naming here is a stale reading, guarded the same way `CoherenceHud`'s `STALE_AFTER_MS` already guards its own |
| **Proven how** | A scenario driving the real `Item#use`/held-tick path (rule 13), asserting the published reading matches `AstraFieldState`'s own real query for that exact position and moment |

---

## 3. The portable collector — the first machine that actually takes something

### 3.1 What it does

Sweeps the field at the player's position (or a small volume around them — a first-pass number, per
[astra-systems.md](astra-systems.md) §4.2's "a small volume around you, slowly"), calling
`AstraFieldState`'s sweep operation for real, and holds what it collected.

### 3.2 What it does *not* do — vessels are a separate, later leaf

[astra-core.md](astra-core.md) §5 gives astra its own small, leaky vessels, and
[astra-precipitation.md](astra-precipitation.md) already depends on a real vessel existing. That is
a real leaf of its own (containment, the leak rate, the precipitation threshold) and this leaf does
not build it.

### 3.3 The honest substitute, named rather than skipped

The collector needs *some* way to hold what it just swept, or its own honest first consumer has
nothing to show. **This leaf gives the collector a tiny internal buffer with no leak modelled** —
explicitly a simplification, not a preview of the real vessel, the same way A1's spectroscopy slice
named its own shortcuts plainly rather than quietly building a permanent placeholder. The buffer's
contents are consumed the moment a real vessel exists to receive them (leaf 3/4's own wiring), and
until then the collector's debug/tooltip readout is its only door.

### 3.4 Rule-10 plan

| | |
|---|---|
| **Does what** | Sweeps the field at the player's position, depleting it for real (persisted, per §1) and holding what it collected in a small, unleaking, temporary buffer |
| **Player does what** | Carries the collector, activates it somewhere the meter (§2) said was rich, watches the ground read poorer afterward |
| **Player sees what** | The exact "ground reads dead" language [astra-core.md](astra-core.md) §4 already promises: the same position, read again with the meter, visibly lower — and recovering, visibly, if they wait and come back |
| **Learns it how** | The meter before, the meter after — the collector teaches by making the meter's own number move, which is the loop closing for the first time |
| **Fails how** | A collector used on already-burnt ground yields nothing and says so plainly (`isBurnt`), not a silent zero |
| **Proven how** | A scenario entering through the real interaction (rule 13): activate the collector, assert the field's own persisted state actually changed by exactly what `AstraField.swept` predicts, and assert the collector's own held amount matches what left the ground — no double-booking, no astra created or destroyed |

---

## 4. Test plan (rule 12), shared across all three sub-parts

**Variants.** A cell never touched, touched once, swept to burnt, swept to burnt and partly
refilled. Two positions in the same grid cell (must share state) versus two positions one cell
apart (must not). A sweep at the exact cell boundary (floor/ceiling of the grid math). A sweep
during a flare peak versus none. A meter reading with no collector ever used nearby versus one that
has been swept dry. A collector used on ground already fully burnt.

**Player behaviours.** Sweeps the same spot twice in a row with the collector. Reads the meter,
walks 31 blocks (still the same cell), reads again, expects no change from movement alone. Walks 33
blocks (a different cell), expects a real difference tied to position, not to having moved. Leaves
a swept site and returns after a real wait, reading it richer. Sweeps right at a grid cell's edge,
from both sides.

**World events.** Chunk unload and reload with a partly depleted cell — **does depletion survive,
astra-core.md §13's own headline claim, now checkable for real for the first time.** Save/load
across a solar cycle boundary. A flare arriving between two reads of the same cell. Two players
sweeping the same cell from different positions inside it at nearly the same moment (must not
double-collect or lose one player's sweep).

**Expected outcome.** The headline claims: a cell's real density, read lazily, matches exactly what
`AstraField.refilled` predicts from its last known state and the real elapsed time — not an
approximation, not a per-tick accumulation error. Depletion survives save/load and chunk reload
byte-for-byte. Two positions in the same grid cell always agree; two positions in different cells
are only equal by coincidence, never by construction. The collector's own held amount, the field's
own recorded loss, and `AstraField.swept`'s prediction are the same number, always.

**Deliberately uncovered.** Whether 32 blocks is the right cell size, and whether the meter/
collector loop *feels* like discovery rather than bookkeeping — `PLAYTEST.md`, per every other felt
claim in this tier.

**Then prove each test can fail (rule 12's second half).** Make the grid key use truncating
division instead of `floorDiv` and confirm the negative-coordinate scenario catches it. Make a
cell's stored state persist across a save/load incorrectly (drop the game-time half, keep only
density) and confirm the reload scenario catches the resulting refill-from-the-wrong-clock bug.
Make the collector read the field without writing back the depletion and confirm the "ground reads
poorer afterward" scenario goes red — this is rule 11's own trap, restated for this leaf: a
collector whose sweep does not persist is decoration, and only a scenario that reopens the level
(or re-queries the same `AstraFieldState` instance fresh) can tell the difference from one that
does.

---

## 5. Open questions

1. **The grid cell size** (§1.2) — a playtest number, not fixed here.
2. **The collector's real sweep radius/rate and the meter's decomposition** — both named as
   first-pass simplifications above, both playtest numbers.
3. **When the real vessel leaf lands**, the collector's temporary buffer (§3.3) is replaced by a
   real hand-off — a small, real piece of rework named now so it is expected, not rediscovered.
4. **Whether the collector needs power** — this tier has not yet said whether extraction costs
   anything beyond the field itself; [astra-systems.md](astra-systems.md) §4.1's compression
   cascade implies yes, eventually, but a *portable* first-act collector per that same document's
   own three-act table may honestly cost nothing but time, matching real handheld field
   instruments. Undecided, not blocking this leaf.
