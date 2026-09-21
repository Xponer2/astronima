# System Design — Procedural Mold Growth (v0.28 follow-up)

Status: **built** — `sim/MoldGrowth` and `sim/MoldBranching` (both Minecraft-free), their test
plans and mutation records below, `/astronima mold status`/`grow`, and the real block (`MoldBlock`'s
`AGE_3` property, `AttachFace`/`FACING` for floor/wall/ceiling — §3a — and a live
`MoldBlockEntityRenderer` drawing a genuinely procedural per-position shape — §3c) are all in and
green. PLAN.md v0.28 shipped mold as a binary spread/die-back block; this closes the gap reported
live across three rounds of feedback: *"check mold and fix it i didnt see it in game also command
for it and i want it to be procedural so it grow procedural,"* then, once the first pass shipped
floor-only, *"wtf is carpet-shaped model it need to be not only on floor,"* and finally, once that
was multi-face but still four baked stage models, *"текстура должна быть полностью процедурной а
не заранее сделаной"* (the texture must be fully procedural, not pre-made) — see §3c for what
"procedural" ended up actually meaning here.

---

## 1. The gap

`MoldBlock` (v0.28) already had real spread and die-back — `randomTick` rolls a chance to spread
to a neighbouring floor cell, or to die back when the room dries out (`sim/Humidity.moldFavourable`,
Magnus-formula RH). But every colony cell was a single, all-or-nothing state: the moment it
existed, it rendered at full coverage. A colony did not visibly *grow* — it popped into existence
fully formed and popped out of existence the same way. That is the opposite of what a mold colony
actually looks like, and it is also why the visibility bug below went unnoticed for as long as it
did: a full-cube placeholder model and an instantly-full colony are both "there's just mold now,"
with no intermediate state to look wrong.

A second, unrelated bug shared the same blast radius: `ModModelProvider` gave `MoldBlock` a
`createTrivialCube` model, rendering its real 1-pixel-tall floor-film shape
(`Block.box(0,0,0,16,1,16)`, `.noOcclusion()`) as a solid 16×16×16 block sitting on the floor. Fixed
separately (`ModelTemplates.CARPET`, vanilla's own thin-floor-covering geometry) before this design
was written, and folded into the same per-stage model work below rather than left as one fixed
model plus four more later.

## 2. The real biology

Common indoor mould genera on wet building substrates (gypsum board, wallpaper paste, organic
dust film — *Cladosporium*, *Aspergillus*, *Penicillium*, *Stachybotrys*) extend radially at
roughly **1–5 mm/day** under sustained favourable humidity and temperature, a range widely cited in
building-mycology literature; this design uses **3 mm/day** as a representative mid-range figure.
Growth is not instant-to-full: a colony passes through a real **vegetative growth phase** —
radial hyphal extension outward from the point of establishment — before it enters a
**sporulation phase**, where it is mature enough to actually produce and disperse the spores that
found a new colony elsewhere. That two-phase real biology is the direct model for the two-phase
game mechanic below: a colony grows in place through several visible stages, and only once mature
does it spread to a neighbouring cell.

## 3. The mechanic

`MoldBlock` gains `BlockStateProperties.AGE_3` (vanilla's own four-stage integer property, `0..3`
— the same property sweet berry bushes use). Each age is a denser, more-branched colony shape —
see §3c for what actually draws it — a colony occupies roughly the same cell footprint at every
stage (real fungal spread density increases before it spreads far), so the `VoxelShape` (§3a) does
not change per age, only the amount of visible growth.

### 3a. Not floor-only

First pass shipped the coating flush against the floor only (`ModelTemplates.CARPET`,
`canSurvive` checking only the block below) — reported live as *"it need to be not only on
floor."* That objection is also the more scientifically correct one: real indoor mould is
frequently *worse* on a wall or ceiling than a floor, because those are exactly the cold surfaces
where `Humidity`'s own Magnus-formula saturation curve (`sim/Humidity.saturationPressureKPa`,
vapour pressure falling steeply with temperature) predicts the local air right at the surface
crosses 100 % RH and condenses first, even while the room's *average* RH sits comfortably under
the 70 % threshold — condensation finds the coldest surface, not the biggest one.

`MoldBlock` now extends `FaceAttachedHorizontalDirectionalBlock`, the base class vanilla's own
buttons and levers use for exactly this "one thin thing, stuck to a floor, wall, or ceiling"
shape, carrying `AttachFace` (`FLOOR`/`WALL`/`CEILING`) and a horizontal `FACING` alongside
`AGE_3`. `canSurvive`, `getStateForPlacement` and shape-invalidation-on-neighbour-change all come
free from that base class — the exact "is there a solid surface behind this face" question a
floor-only custom `canSurvive` used to hand-roll for one of the three cases.

No per-face geometry was authored at all: §3c's renderer builds every colony in one canonical
"floor" local frame (local +Y is "away from whatever it is attached to") and applies one outer
rotation mapping that local +Y onto the block's own real `awayDirection` — floor, wall or ceiling
alike, the exact same branch shape, just turned to face the right way.

Spread (§3, point 2 below) now tries a random one of the *six* face-adjacent neighbour cells, not
only the same-level floor ring, and `tryEstablish` tries that neighbour's floor, then ceiling,
then all four walls in turn — a spore does not know in advance which surface it will land
against, so the establishment logic asks the world rather than assuming floor.

Per favourable `randomTick` (`Humidity.moldFavourable`), two independent things can happen, exactly
mirroring the existing single-roll style of `SPREAD_CHANCE`/`DIE_BACK_CHANCE`:

1. **Growth** — if not yet at `AGE_3`, roll `GROWTH_CHANCE`; on a hit, advance one stage.
2. **Spread** — only once `AGE_3` (`MoldGrowth.canSpread`, the sporulation-phase gate above): roll
   the existing `SPREAD_CHANCE` to place a new neighbour at age 0, unchanged from v0.28 otherwise.

Per unfavourable `randomTick`, die-back is staged the same way in reverse — real colonies recede as
their outer hyphae desiccate before the substrate is clear again, not all at once. A `DIE_BACK_CHANCE`
hit now retreats one age stage; the block is only actually removed once a stage-0 colony takes
another hit (`MoldGrowth.diedBack` returning below zero).

**Pacing.** Vanilla's own random-tick statistics (`randomTickSpeed` positions sampled per 16³
section per game tick, default 3) give a specific placed block roughly one `randomTick` every
~68 real seconds — the same statistic that makes vanilla crops take tens of minutes to mature.
`GROWTH_CHANCE = 0.2` puts a stage transition at an expected ~5.7 minutes of sustained favourable
conditions, so a neglected leak grows a visible colony from spore-fleck to full coverage over
roughly 15–20 minutes of continuous occupation — "hours, not seconds" for the room to start
mattering, "minutes, not instantly" for the colony itself once it does, matching the original
v0.28 comment's own intent for the *room* while finally giving the *colony* a real timeline too.

### 3c. Actually procedural: live geometry, from nothing but a seed

The second pass (§3a) still shipped four *baked* stage models — real geometry work, but a fixed
palette of four looks shared by every colony in the world, reoriented onto whichever surface it
sat on. Called out directly: *"текстура должна быть полностью процедурной а не заранее
сделаной."* An audit pasted alongside that note suggested a bespoke mesh/shader pipeline
(marching cubes, custom vertex/fragment shaders, a `BlockEntityRenderer` rebuilding a cached VBO)
— the right instinct, sized for a different engine. This mod already has three real
`SubmitCustomGeometryEvent`/`BlockEntityRenderer` precedents (`WireRenderer`, `TelescopeBlockEntityRenderer`,
`DisplayBlockRenderer`), and the one that matters here is `WireRenderer`'s own recipe: **one tiny
baked unit shape, submitted many times with a different transform each time**, computed fresh
from real per-instance data rather than chosen from a small pre-made set. That recipe already
solves "genuinely different every time," at a fraction of the engineering cost a custom mesh/shader
pipeline would have asked for, and without introducing a rendering technique nothing else in the
codebase uses.

**The shape.** `sim/MoldBranching` (Minecraft-free) walks a small random tree of thin,
axis-aligned twigs from a `long seed` — never diagonal, so no twig ever needs a rotation to look
right, the same reason vanilla's own chorus plant reads as organic using nothing but plain boxes.
`MoldBlockEntity` derives that seed from the block's own world position
(`Mth.getSeed(x,y,z)`, the same utility vanilla uses for per-position foliage/grass variation) and
caches the resulting twig list (key: age plus which edges are biased — §3d) — so no two colonies
in the entire world are the same shape, the same position always regrows identically, and the
walk is not re-run every frame.

**Growth is a prefix, not a re-roll.** Every age shares one seed and walks the exact same sequence
of random choices; only the element budget differs (`{6, 14, 26, 45}` per `AGE_3` value, the same
escalation §2's biology already motivated). Age 1's shape is therefore *exactly* age 0's shape
with more growth appended, never an unrelated pattern — a real colony does not discard what it
already built to grow further, and neither does this one.

**The colour.** No texture file at all: `MoldModels.TWIG` bakes one unit cube against
`WireModels.WIRE_TEXTURE` (plain near-white, already used for exactly this "tint carries the real
colour" purpose), and each twig's own colour comes from a `shade` value `MoldBranching` draws from
the *same* deterministic walk that built its geometry — decided by code, at the moment the branch
is grown, never sampled from a baked image. `MoldBlockEntityRenderer` only maps that `0..1` value
onto an actual ARGB colour (`ARGB.srgbLerp` between a dark and a light mould-green); it does not
decide it.

**The turn onto a wall or ceiling.** `MoldBlock.awayDirection` exposes which real-world direction
is "away from the surface" (floor → `UP`, ceiling → `DOWN`, wall → `FACING` — exactly
`FaceAttachedHorizontalDirectionalBlock.getConnectedDirection`, made callable from the renderer).
Because a random branching clump has no meaningful "front" to preserve (unlike a button), the
renderer does not need the button-style compound rotation table §3a's own second draft borrowed —
it solves the single, simpler fact directly: a rotation mapping local +Y onto that one direction,
one 90-or-180-degree turn per case, pivoted at the block's own centre.

`MoldBlock.getRenderShape` returns `INVISIBLE`; `ModModelProvider` still emits one placeholder
trivial-cube model (matching `GAS_POCKET_CORE`'s own precedent) because a real model has to exist
on disk even when nothing ever actually renders it — the true visual is entirely
`MoldBlockEntityRenderer`'s.

### 3d. Reaching across the seam - both to a neighbour, and around a corner

Even with §3c's live shape, two adjacent colonies still looked unrelated — each one's tufts start
at a random point drawn independently of anything next door, so nothing ever grew toward the
block beside it. Reported live twice, from two different angles: *"между блоками никак не
соединяется просто тупо в центре появляется"* (between blocks nothing connects, it just dumbly
appears in the centre), and separately, about the sharpest case of the same gap — a floor colony
meeting a wall colony at the base of a wall — *"почему он не может рости одновременно на полу и
на стенке, он ростёт либо на полу либо на стенке в одном блоке выглядит ужасно"* (why can't it
grow on the floor and the wall at once, growing on only one of them at a time looks awful).

The tempting fix for the second complaint is real `MultifaceBlock`-style multiple simultaneous
attachments per block (vanilla's own sculk vein and glow lichen do exactly this) — rejected here
because it would mean `AGE_3` and every growth/spread/die-back rule stops being one value per
block and becomes one *per attached face*, a state-model rewrite for a problem that has a much
smaller fix: a floor cell and the wall cell at the base of it are ordinary horizontal neighbours,
the exact same relationship as two adjacent floor cells. One mechanism handles both complaints:

`MoldBranching.EdgeBias` (four flags: which of the local +X/-X/+Z/-Z in-plane edges have
somewhere to reach toward) biases that many tufts to start within `EDGE_BAND` (2.5 px) of the
named edge instead of the usual random mid-cell range — still the same seed, same walk, just
where it is *anchored*. `MoldBlockEntity.neighbourBias` builds those four flags by checking the
real world: `MoldBlock.awayDirection` plus a small derived table (§3c's own rotation, read
backwards — each local in-plane axis maps to one specific real-world direction per attachment,
worked out directly from the rotation formulas rather than re-guessed) says which real
neighbouring cell each local edge actually is, and the check for "does that neighbour count" is
deliberately loose: **any** mold block there, regardless of its own attached face. A wall
colony's neighbour-toward-the-floor and a floor colony's neighbour-toward-the-wall are the same
corner cell pair, checked from both sides, so each one's growth reaches toward the other across
the seam — not one shape spanning both faces at once, but two shapes that visibly meet where they
touch, which is what the report was actually asking to see.

A tuft's very first step was also forced horizontal (never `UP`) while this was being fixed — a
second, smaller instance of the same "does not obviously touch its own surface" complaint,
reported as *"может расти в воздухе"* (it can grow in mid-air): a root segment that happened to
pick "up" as its very first move still started exactly at the surface, so it was never actually
disconnected, but a thin vertical twig with nothing else near its base reads as floating rather
than rooted. Forcing every tuft's root horizontal guarantees a visible "footprint" on the surface
before anything rises from it.

**What this does not fix.** A colony already at `AGE_3` does not retroactively reach toward a
neighbour that appears afterward — bias is recomputed alongside age, and a mature colony's age
stops changing, so its shape does too (named rather than silently accepted: a future die-back/
regrowth cycle, or a periodic bias recheck, would close this, and neither is built).

## 4. What is simplified, and said so (rule 8)

**Growth chance is a single constant tuned to a target real-time pace, not a literal mm/day
simulation.** Converting the cited 3 mm/day radial rate into an exact per-`randomTick` probability
would need to know a colony's real diameter-per-block-cell and vanilla's true random-tick arrival
statistics precisely — both fair simplifications a Minecraft floor cell already makes fuzzy
(a cell's mold is a coverage density, not a literal drawn radius). The real number grounds the
*order of magnitude* of the target timeline (real building mold visibly fills a damp patch of
substrate over days to weeks; this mod's neglect-cycle compresses to minutes without pretending to
model individual hyphae).

**Spread still requires only that the source is at `AGE_3`, not that it has been mature for any
elapsed time.** Real sporulation is not instantaneous either, but adding a second timer here would
double the state this block already tracks for a distinction no player-visible behaviour needs.

## 5. What is not simplified

The two-phase biology is real and load-bearing, not decorative: `MoldGrowth.canSpread` is the one
gate between growth and spread, and it is exactly the vegetative-growth-then-sporulation split real
fungi go through, not an arbitrary "must be big first" rule invented to pace the game.

## 6. Threading

- `sim/MoldGrowth.java` (Minecraft-free): `MAX_AGE`, `canSpread(age)`, `grown(age)`,
  `diedBack(age)` — the whole state machine, independent of `MoldBlock`'s own world calls
  (`randomTick`'s random rolls, `setBlockAndUpdate`) the same way `RunDiagnosis` already separates
  ordering logic from `PipeSurvey`'s own world reads.
- `sim/MoldBranching.java` (Minecraft-free): the branch-walk itself — a seed, an age and an
  `EdgeBias` in, a list of axis-aligned, per-twig-shaded `Segment`s out (§3c, §3d).
- `block/entity/MoldBlockEntity.java`: also builds that `EdgeBias` by checking the real world
  neighbours `awayDirection` and the local-axis table (§3d) say matter, and includes it in the
  cache key alongside age.
- `block/MoldBlock.java`: extends `FaceAttachedHorizontalDirectionalBlock` (`AttachFace` +
  horizontal `FACING`) plus its own `AGE_3` property; `randomTick` calls `MoldGrowth` for the
  age-stage transition and only touches the world to apply it; `tryEstablish` is the shared
  floor/ceiling/wall placement search both `trySeed` and spread call into; `getRenderShape`
  returns `INVISIBLE`; `awayDirection` exposes the base class's own connected-direction fact for
  the renderer to use.
- `block/entity/MoldBlockEntity.java`: exists purely to cache one colony's `MoldBranching` result,
  keyed on `AGE_3` — nothing here is saved (rule 5 does not apply: no real state lives here that
  the blockstate does not already carry).
- `client/model/MoldModels.java` / `client/render/MoldBlockEntityRenderer.java` /
  `client/render/MoldRenderState.java`: the one baked unit twig, and the renderer that positions,
  stretches, tints and turns it per segment (§3c).
- `datagen/ModModelProvider.java`: one never-rendered placeholder `createTrivialCube`, matching
  `GAS_POCKET_CORE`'s own precedent for an `INVISIBLE`-shape block.
- `command/AstronimaCommand.java`: `seed`/`status`/`grow` (as before), plus `dieback` (one manual
  thinning step, `grow`'s mirror image), `favour`/`unfavour` (set the room to a real sustained
  mold-favourable or -unfavourable reading in one call instead of two manual `temp`/`humidity`
  calls), `rush <ticks>` (replays `MoldBlock.simulateFavourableTick` — the exact same
  `randomTick` dice, just rolled as many times as asked instead of waiting for vanilla's own
  random-tick lottery), and `outbreak <radius>`/`clear <radius>` (seed-and-rush, or remove, every
  mold-eligible cell in a cube around the player — a whole room's worth of colonies in one call,
  and the cleanup counterpart to reset a test area again). Every one of these calls the same
  production code path `randomTick` itself uses (`MoldGrowth`, `simulateFavourableTick`,
  `tryEstablish`) rather than a separate shortcut implementation, so a debug-command result is
  provably what the real mechanic does, just compressed in real time.
- `command/AstronimaCommand.java`: `/astronima mold status` now also reads and reports the AGE of
  the mold block at the player's feet, if any; `/astronima mold grow` force-advances it one stage
  — the honest first non-sim consumer AND the debug-command rule's own "read and set its state" in
  one.

## 7. Test plan (rule 12)

1. **`canSpread` is false below `AGE_3` and true at it** — the sporulation gate, both sides.
2. **`grown` advances by exactly one stage and clamps at `MAX_AGE`** — it never skips a stage and
   never overflows past mature.
3. **`diedBack` retreats by exactly one stage and signals removal below zero** — the mirror image,
   including the boundary that actually removes the block.
4. **The two are inverses on the closed interval** — growing back what was just lost returns to the
   same age, the property that makes "thins under a bad spell, recovers under a good one" behave
   sanely rather than drifting.

§3a's `AttachFace`/`FACING` addition gets no new sim test: `canSurvive`/`getStateForPlacement` are
inherited from `FaceAttachedHorizontalDirectionalBlock` unchanged, so the claim being made is "this
is vanilla's own already-tested attachment logic," not a new formula this mod invented.

**`MoldBranching` (§3c), separately:**

5. **Every segment stays within the block** — no coordinate outside `[0,16]`, nothing above
   `MAX_HEIGHT`, nothing below the attached surface (`loY >= 0`) — the exact bug class the
   boundary-clamp mutation below targets.
6. **A higher age's shape is always an exact prefix of the next age's** — the "grows from what was
   already there" claim in §3c, checked structurally rather than by eye.
7. **The same seed always regrows the same shape**, and **different seeds usually produce
   different shapes** — determinism and genuine per-position variety, both load-bearing claims of
   §3c, both directly checkable.
8. **Every age produces at least one segment** — a placed colony is never invisible.

**`EdgeBias` (§3d), separately:**

9. **A biased edge actually grows something near that edge** — the whole point of the mechanism,
   checked directly rather than trusted by inspection.
10. **The prefix property (test 6) still holds under a fixed, non-empty bias** — biasing where a
    tuft starts must not break the "grows from what was already there" guarantee test 6 already
    makes for the unbiased case.
11. **Every tuft's first step is horizontal** — the "может расти в воздухе" guard: the very first
    segment of a fresh colony (age 0, small enough that it reliably *is* a tuft root) has a height
    span no taller than the maximum twig thickness, never a tall vertical rise from nothing.

`MoldBlockEntity.neighbourBias`'s own local-axis table gets no sim test (it lives in a
Minecraft-coupled class by necessity — it reads real `BlockPos`/`Direction`), verified instead by
the same direct algebraic derivation as the renderer's rotation, in this doc's own §3d/§3c working.

The renderer's own rotation math (mapping `awayDirection` onto local +Y) gets no sim test either,
for the same reason as `canSurvive` above: it is six hardcoded single-axis rotations, verified by
inspection against the algebra in this doc's own derivation, not a formula worth re-deriving in a
test. **Not yet checked in a running client** — this needs a real playtest to confirm the
wall/ceiling turns actually look right, not just that they compile.

## 8. Mutation, performed and reverted

`MoldGrowth.grown`'s clamp was changed from `Math.min(MAX_AGE, age + 1)` to a bare `age + 1`, and
`grownNeverExceedsMaxAge` failed exactly as expected (an `AGE_3` colony would have rolled a state
with no matching model). Reverted after confirming the failure.

`MoldBranching.segment`'s post-padding boundary clamp was the actual bug this test plan caught for
real, not a synthetic mutation: the first version only clamped the Y axis after thickness padding
(carried over from an earlier floor-only draft), and `everySegmentStaysWithinTheBlock` failed
immediately with concrete out-of-range coordinates on the X axis (`seed 1 age 3: x out of [0,16]
(-0.067..1.067)`) the moment segments near the walker's own horizontal margin got padded. Fixed by
clamping all three axes after padding, not just Y — the exact same shape of bug as `loY` going
negative through the floor, just on an axis nobody had reason to expect it on until the test found
it.
