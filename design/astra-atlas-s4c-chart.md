# Sub-leaf plan — S4c: the chart tab, and the projection it lives on

Status: **sub-leaf plan, written before code.** Three decisions inside it, one of which
(S4c-1, the projection) the parent design explicitly forbids deciding in prose: *"Decide with a
drawing, not in prose."* This document therefore does not decide it — it stages the decision, and
the decision is a drawing shown to the user before S4c-2 is built.

Parent: [astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md) §S4c. Grandparent:
[astra-atlas.md](astra-atlas.md) §S4.

---

## 1. What this sub-leaf inherits, already decided

- The chart tab is *The Sky* and keeps **real sky positions** (S4 §2) — the tab whose law is
  astra-research §2's.
- The field pans and zooms under a fixed frame (S4a/S4b); the chart is one field among four.
- The backdrop is baked, not shader-rendered: umbrella §2.3's `ShaderTexture` stub closes the
  in-GUI shader door, and the parent's §6.1 already reached the same answer for its own reason —
  *an atlas is a projection of the whole sky, not a view from a point in it*. A camera render
  is the wrong shape even if it were cheap.
- [astra-research.md](astra-research.md) §6.1 designed the layer sources; they are all real and
  all built: the galactic band shader's noise, the six-bucket starfield, `NamedSkyObjects`' three
  nebula pipelines plus `galaxyDisk`. §6.1's own cost rule stands: **bake once, re-bake only on
  change — never per frame** (rules 53/54/55's exact territory).

## 2. S4c-1 — the projection decision, staged not guessed

The parent's §14 open question 1, still open, and deliberately unresolved by [astra-research.md](astra-research.md)
§6.1 itself — which names equirectangular for its *layers* while the question remains about the
*chart*:

- **Equirectangular**: simple, the classic all-sky strip, badly distorted at the poles, pans
  naturally left-right.
- **Two-circle planisphere** (the classic north/south hemisphere polar charts): more beautiful,
  more correct in shape, worse to pan across — and panning is S4b's whole verb.
- **A single stereographic disc**: one circle, no seam, moderate distortion, zooms toward the
  edge naturally.

The three options differ in what they do to **node positions**, not just to the backdrop:
`SkyProjection`'s current `(u, v)` output is equirectangular-shaped, and the claim-stroke
segmentation (`AtlasGeometry.Segment`) works in that space today. A disc projection changes what
`u, v` mean and therefore what every node position and every stroke endpoint is. **That is why
this is a decision with a drawing and a spike, not a preference:**

1. Bake the *same* starfield/band data into all three projections at thumbnail size (one
   afternoon of `tools/textures.py` work — the layers are already separable data).
2. Put the five `NamedSkyObjects` nodes on each, at real positions, with two claim strokes drawn.
3. **Show the user the three drawings and the two pan behaviours.** The parent's instruction is
   explicit that this decision is not mine to close in prose.

The spike's deliverable is the drawings and a written recommendation; the choice, the size of
the baked texture, and whether the band's diagonal sweep (§6.1's own words: "that is what an
all-sky map looks like") survives the projection, are all consequences the user's choice
determines. Until then, **no chart-backdrop code is written** — the umbrella's build order
already keeps S4c behind S4a/S4b, and this sub-leaf's own build starts with the drawings.

| | |
|---|---|
| **Does what** | Closes the oldest open question in the tier with three real drawings and a recommendation, rather than a default that would have been equirectangular by inertia |
| **Player does what** | Looks at three atlases of their own sky and says which one is theirs |
| **Player sees what** | The same five objects and two claims on three different maps |
| **Learns it how** | Not applicable — this is a design decision, not a player system |
| **Fails how** | A projection chosen by default, discovered in play to distort or to pan badly, is a fourth rejection — which is exactly what staging the decision prevents |
| **Proven how** | The drawings exist and the user chose one; the chosen projection's math is pure and unit-tested (§5) |

## 3. S4c-2 — the real backdrop

Baked at the size the chosen projection needs, from the same sources §6.1 names — one bake at
atlas open (or on roster/theme change), never per frame. The band's noise is sampled into the
projection exactly as §6.1 designed; the stars are the renderer's own six buckets; the named
objects are **drawn by the same baked sheets S1b bakes** — placed at their projected positions,
which is demand #1 satisfied a second way: the chart's objects are not just the right *kind* of
blob, they are the object's own depiction at its own real place.

Node markers and strokes are *not* baked — they are the live field layer (S4b's boxes, S5b's
furniture, S1b's `AnimationTexture`) drawn over the baked sky. The bake is the ground; the
research is the thing happening on it.

| | |
|---|---|
| **Does what** | Gives the chart a real sky for ground: the same band, stars and objects the world draws, projected |
| **Player does what** | Finds a constellation shape they have seen over their base and orients themselves by it — a map that matches the territory |
| **Player sees what** | The Milky Way as a diagonal sweep across their own sky's actual arrangement, with their objects in it |
| **Learns it how** | Recognition: *that sweep, those five things — this is my sky seen whole* |
| **Fails how** | A bake that drifts from what the sky draws (a star bucket added to the renderer, a band tuning changed) — §5's freshness mutation; rule 46's shape, same as S1a's guard |
| **Proven how** | The bake is generated from constants read out of the sky's own code (`_glsl_constants`, S1a's mechanism, aimed at the band/starfield constants this time) — so tuning the sky re-bakes the chart, and `GuiArtFreshnessTest` holds the committed bake to the generator |

## 4. S4c-3 — what moves, and what it tells the player

Motion on the chart must earn itself under §S5's law — *every motion names what it tells the
player* — and three motions do:

- **The sky's own rotation, as a control.** `SkyRotation.currentDirection` is real and already
  drives the telescope's targeting; the chart carries a time dial that moves the sky the same
  rotation the telescope will see. This is the chart's killer feature and it is derived from
  code that exists: *what is up right now, and what will be up in two hours* — the difference
  between a picture and a planning instrument, and the first thing that makes the four scheduled
  event kinds (six `*Schedule` classes exist — `SupernovaSchedule`, `CometSchedule`,
  `PassingBodySchedule`, `OccultationSchedule`, `FlareSchedule`, `ImpactSchedule`; the count
  S2c uses is corrected here) matter to a player: **a supernova scheduled for next cycle is a
  calendar entry once the chart can show next cycle.**
- **S1b's animated node sheets at their real positions** — identified objects animate as
  themselves, where they really are.
- **The observation window of the currently-selected object** — while a claim row is selected,
  its evidence objects' current-and-upcoming visibility reads on the dial. Nothing else moves;
  a starfield that twinkles behind a reading player is noise (S1b already made the same refusal
  for the unresolved state, and this is the same law).

| | |
|---|---|
| **Does what** | Makes the chart an instrument: the sky's real rotation, scrubable, with objects at real positions |
| **Player does what** | Scrubs time; finds when their target rises; plans the expedition |
| **Player sees what** | The field turning under the dial, exactly as it will turn over their head |
| **Learns it how** | The dial: same sky, later time — the telescope confirms it by matching |
| **Fails how** | The dial's sky disagreeing with the telescope's sky at the same game time is rule 19's broken promise (an answer the player acts on, derived from something that moved) — both read `SkyRotation.currentDirection`, or the dial is wrong |
| **Proven how** | The dial→projection math is pure: `currentDirection(t)` → `(u, v)` round-trip at t=0, quarter-rotation, wrap; the six-schedule correction is asserted in the roster test; the parity check against the telescope is a shared-constant assertion in the established source-scan pattern |

## 5. Test plan (rule 12), written before any test

**Variants.** Each projection's `(u, v)` → pixel mapping at: zenith, nadir, the four cardinals,
each of the five real placements, and a point on the projection's seam/edge (every real
projection has a place where its math is special — the test must name *this* projection's).
`currentDirection` at t=0, t=quarter, t=wrap. A claim stroke between two objects that are on
opposite sides of the seam (the segmentation must not draw through the wrong way). Zero stars;
full starfield. A placement whose direction sits exactly at a pole (equirectangular's failure
case, whichever projection is chosen must define its own behaviour there rather than divide by
zero).

**Player behaviours.** Scrubs the dial forward past a scheduled event's window and finds the
event's marker arrive and leave. Selects a claim row and finds both evidence objects highlighted
simultaneously. Orients themselves: faces the real sky, opens the chart, finds the same band
orientation. Zooms into a chart region until nodes reach the projection's edge.

**World events.** Game time advancing while the dial is untouched (the "now" marker moves or
does not — whichever is chosen, it is asserted rather than discovered). Dimension change while
open. A reload (F3+T) with the dial at a scrubbed offset (the scrub must reset or persist —
named, not silent).

**Mutations that must be seen to fail:**

- Project with a stale/retyped band constant instead of `_glsl_constants`' read: the freshness
  guard must go red when the shader's constant is tuned (the S1a mutation, aimed here).
- Make the dial's time read `level.getDayTime()` where the telescope reads `gameTime` (the real
  divergence available in this codebase): the parity test red — this is the concrete shape of
  rule 19 for the dial.
- Draw a claim stroke straight through a seam: the segmentation test red at the seam variant.
- Drop a schedule kind from the roster walk: the roster-count test red (six, named).

**Deliberately uncovered:** which projection *reads* as more beautiful — that is S4c-1's staged
decision, resolved by drawings and the user's eyes, not by this plan's prose (the parent's own
instruction).

## 6. Refused, and why

- **Rendering the real sky pipelines into the GUI for the backdrop.** Closed twice on the same
  grounds: umbrella §2.3 (`ShaderTexture` stub) and the parent §6.1's own argument — a chart is
  a projection, not a camera; even a working shader would be the wrong picture.
- **Per-frame backdrop rendering.** Rules 53/54/55; a screen left open while reading is the
  worst place for it, and nothing on the backdrop needs a frame rate.
- **Choosing a projection in this document.** §2 — the parent's instruction is explicit; this
  plan stages it instead of pretending a paragraph is a drawing.
- **Twinkling stars on the chart.** §4's law; the unresolved-state refusal restated for
  backdrops.
- **Baking node markers into the backdrop.** The bake is the ground, the research is live on it;
  baked markers would freeze state into art and re-bake every claim change — the exact cost rule
  53 exists for.

## 7. What no gate here can prove

Whether the chosen projection reads as *their sky* when the player opens it — the entire value of
the chart tab, and the reason S4c-1's decision is staged for drawings rather than closed in this
document. The math, the parity and the freshness are provable; the recognition is the user's.

Concretely: **no automated gate in this project draws a frame.** The projection arithmetic, the
node-position parity against `NamedSkyObjects`, and the backdrop's freshness all have real guards.
Whether a player opening the chart says "that is the sky I was just looking at" is a `runClient`
session and nothing else, and a green build must not be reported as an answer to it.
