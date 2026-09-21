# Leaf plan — M2a: object nodes on the sky

Status: **built.** `sim/optics/SkyProjection`, wired into `AtlasUi` as real object-node markers
reading `ResearchState`; `SkyProjectionTest`, mutation-verified. The rest of M2 (the block, the
branch rail, the node pane, §6.1's real backdrop) is still open.

Parent: [astra-research.md](astra-research.md) §12's phase table, M2 row ("nodes at real
positions, static sky chart"). M2 as a whole is large — a block, a three-pane screen, and a real
procedural all-sky texture (§6.1). This leaf is the first, smallest slice of it: **where a node
draws**, not the block, the branch rail, or the real starfield background. Named so the rest of M2
(the archive block, the branch rail, §6.1's real galactic-band/star texture) is deferred on
purpose, not silently skipped.

---

## 1. Scope

- `sim/optics/SkyProjection` — Minecraft-free (rule 1): equirectangular projection from a fixed
  sky-space `SkyRotation.Vec3` direction to normalised chart coordinates `(u, v) ∈ [0,1]²`.
  **Static**, per M2's own row — `SkyRotation.currentDirection`'s time-based rotation is M3's
  "drift" (§6.2), not applied here.
- `AtlasUi` gains real markers: the four `NamedSkyObjects.Placement` entries, each drawn at its
  projected position, coloured by whether the viewing player has identified it
  (`ResearchState.identified`) — a real read of M1's state, not a placeholder.
- **Not this leaf:** the plate_archive block (§5, and itself an open question per §5's own
  revision note); the branch rail and node pane (need a claim registry, M4's); the real
  galactic-band/star/nebula backdrop (§6.1 — the existing `build_atlas_panel` static art stands
  in, unchanged); drift, twinkle, live events (§6.2, M3).

## 2. Rule-10 table

| | |
|---|---|
| **Does what** | Places each of the tier's four known deep-sky objects at its real fixed sky direction, projected onto a flat chart, instead of at an arbitrary layout position |
| **Player does what** | Opens the atlas (the item already does this). Looks at the chart |
| **Player sees what** | Four markers on the chart: a faint, colourless smudge for an object not yet identified, a coloured dot (the colour of a real line it shows) for one that is — reading `ResearchState` live, so granting `sun`/`orion_nebula` etc. via `/astronima research identify` changes what the atlas shows without reopening it |
| **Learns it how** | Nothing new is taught by this leaf alone — no codex link, no tooltip yet. The reading itself (a dim smudge vs a coloured mark) is astra-research.md §3.1's own "the unresolved smudge is the load-bearing state" |
| **Fails how** | An object whose projected position is wrong reads as a marker in the wrong place on a *static* chart — nothing hides this, since there is no other cue (name, tooltip) yet to contradict it |
| **Proven how** | `SkyProjectionTest` — the maths, arithmetic-held against known directions (straight up, straight down, the four cardinal azimuths), monotonicity, and the seam. The identified-vs-not colouring is `runClient` (rule 4) — there is no automated gate that draws a screen, named honestly rather than skipped |

## 3. Projection choice

§14 open question 1 leaves equirectangular vs a two-circle planisphere undecided "with a drawing,
not in prose." Equirectangular is chosen for this leaf specifically because it is the simplest
correct mapping and unblocks the rest of M2 — a planisphere is a legitimate follow-up redesign of
this one function's body, not of anything downstream (every other M2/M3 piece consumes `(u, v)`,
not the projection method), so choosing simple-and-correct now is reversible.

`u`: longitude from `atan2(z, x)`, mapped `[-π, π] → [0, 1]`. `v`: latitude from `asin(y)`, mapped
so straight up (`y = 1`) is `v = 0` (top of the chart) and straight down is `v = 1` (bottom) — the
usual screen convention, `y` growing downward.

## 4. Test plan (rule 12)

**Variants.** Straight up `(0,1,0)`. Straight down `(0,-1,0)`. The four axis directions
`(±1,0,0)`, `(0,0,±1)`. A direction near the `u=0`/`u=1` seam on each side. An already-normalised
vector and a non-unit one (the function must normalise, not assume).

**Player behaviours.** N/A — this is pure geometry with no player-facing verb of its own yet; its
consumer (§2) is what a player sees.

**World events.** N/A for the same reason.

**Expected outcome.** Straight up → `v = 0`; straight down → `v = 1`. The four axis directions
land at `u ∈ {0.0, 0.25, 0.5, 0.75}` in some rotation (exact values asserted, not just "differ").
Sweeping a direction from up to down at fixed longitude increases `v` monotonically. Two
directions with longitude `π − ε` and `−π + ε` (adjacent in reality, opposite in `u`) land near
`u ≈ 1` and `u ≈ 0` respectively — asserted as the *expected* seam discontinuity, not a bug.
Normalising is checked by projecting a scaled copy of the same direction and asserting an
identical result.

**Deliberately uncovered.** Whether the marker's actual on-screen pixel position (chart pane size
× `(u,v)`) looks right — that is `runClient`, the same as §7's own "deliberately uncovered" row.

**Then prove the test can fail.** Swap `asin(y)` for `acos(y)` (a real, easy-to-make substitution
between the two inverse-trig conventions) and confirm the up/down variants go red. Drop the
seam-wrap term (`+ π` before dividing) and confirm straight-ahead `(1,0,0)` no longer lands at
`u = 0.5`.

## 5. Mutation record

| Guard | Mutation | Result |
|---|---|---|
| `SkyProjectionTest` (up/down) | `asin(y)` → `acos(y)` | red |
| `SkyProjectionTest` (cardinal azimuths) | dropped the `+ Math.PI` seam-wrap offset before normalising `u` | red |
