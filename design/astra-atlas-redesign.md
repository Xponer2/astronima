# The atlas, alive — the research surface and the sky behind it

Status: **A1, A2, A3, A4 and A6 built and unit/mutation-tested; A5 (skybox tuning) already shipped
separately as [sky.md](sky.md) §5.7.** All five phases in this document's own scope (§11) are now
code. `AtlasGeometry`/`AtlasMotion` (new, `client/screen/`, deliberately MC/LDLib2-free so the
plain JUnit runner can load them) carry every pure projection/segmentation/time-to-phase function
§9 calls for, each with its own test file and all four of §10's named mutations proven red before
green. `AtlasUi` itself now draws kind-shaped icons (§3/§6a.2), a 3-layer halo/core/pulse claim
stroke segmented into 12 wandering pieces (§4), an assembling opening sequence and hover feedback
(§5.1/§5.3), and an identification payoff — bloom, ripple, claim charge, strip flash (§5.4). §7.1's
claim-visibility condition is changed from identified to captured — and, found while doing that,
the code before this change had **no gate at all** (worse than §7.1 believed), which this also
fixes.

**Not done, honestly:** the eight baked icon textures §6a.2 describes were not generated — this
leaf's scope is `AtlasUi.java` and its client/screen helpers, not the `tools/textures.py` pipeline,
so the four kinds are built as procedural LDLib2 `SDFRectTexture`/`GuiTextureGroup` shapes instead
of painted sprites (still four genuinely distinct shapes, just not baked art). §5.4 step 1 (the
strip's own flash) is a scoped-down version of the full spec. Above all: **`runClient` has not
happened.** Every claim in this Status line is "compiles, passes its tests, matches the source
structurally" — never "looks right." §0's own lesson is that the previous build passed every one of
those and was rejected on sight; treat this build exactly as unverified until a human has opened
the atlas and watched it.

Written per rule 8 after the M4b decode verb (
[astra-research-m4b.md](astra-research-m4b.md)) landed and the screen carrying it was rejected in
play. Supersedes nothing: [astra-research.md](astra-research.md) §6a designed the chart's *shapes*
and was never built; this document keeps every one of those decisions and adds the layer §6a never
had — **motion** — plus the two things the same report named that §6a does not cover at all (the
world skybox, and the research's own linearity).

Parent: [astra-research.md](astra-research.md) §6 ("The animated sky behind it") and §6a ("The
chart's visual identity, rewritten after rejection"). Written directly from a play report on the
built `AtlasUi`, quoted in §0.

---

## 0. The complaint, and why it is four problems and not one

Verbatim, from play:

> "интерфейс атласа говно полное типо мне нравится фон а вот сами типо изучения небесные тела это
> просто серые точки и линия какая-то короче прям говнище... я хочю нереально красивый атлас анимки
> открытия анимка айдла анимки нод анимки изучений всё в анимках вездё что-то происходит, реальное
> небо в атласе реалные небесные тела реальные анимации у них, сейчас кста-те на скайбоксе тоже
> маловато анимаций, буквально анимка есть только у солнца и у одного небесного тела у остальных
> ничего нету... слишком линейно всё как-то, в тауме то подумать надо, а тут очень линейно."

That is **four separate problems with four different causes**, and bundling them into "make the
atlas prettier" is exactly how a second pass gets rejected too:

| # | The complaint | The actual cause | Where it is fixed |
|---|---|---|---|
| 1 | Objects are grey dots, the claim is "какая-то линия" | §6a designed kind-shaped icons and anchored constellation strokes — **and was never built.** `AtlasUi` still draws `sdf(colour, radius)` and one rotated rectangle | §4, §5 — build §6a, unchanged |
| 2 | Nothing moves anywhere | **No document has ever designed the atlas's motion layer.** §6.2 lists four things that move on the *chart backdrop*; nothing covers nodes, claims, opening, or payoff | §6 — new |
| 3 | The skybox is static except the sun | Every sky shader **already animates.** They are tuned to real astronomical timescales and sit below the threshold of perception | §7 — a tuning fix, not new code |
| 4 | Research is too linear vs. Thaumcraft | Not a visual problem at all. One claim exists, it has no prerequisites, and one verb satisfies it | §8 — diagnosis; mostly already designed elsewhere |

The backdrop is explicitly **not** part of the complaint ("мне нравится фон"). It stays.

---

## 1. What LDLib2 can actually do (rule 2 — sources opened, not recalled)

Read directly from the `ldlib2-neoforge-26.1-26.1.2.36-sources.jar` this project builds against.
This section is load-bearing: **the obvious design for animated neon is a fragment shader, and that
path does not exist here.**

| Facility | Real? | What it actually is |
|---|---|---|
| `shader(<id>)` LSS keyword → `ShaderTexture` | **NO — a stub** | `TextureValue` parses it and constructs a `ShaderTexture` whose constructor body is `// todo` and whose `close()` is empty. It draws **nothing**. Designing neon around a GUI fragment shader would have shipped a blank screen |
| `DynamicTexture.of(Supplier<IGuiTexture>)` | yes | The renderer calls `texture.textureSupplier.get()` **inside `draw`** — so the supplier runs **once per frame**. This is the per-frame animation hook, and it needs no custom class |
| `AnimationTexture` | yes | Sprite-sheet cell animation: `setCellSize(int)`, `setAnimation(from, to)`, `setAnimation(speed)`, advanced by its own `updateTick` |
| `SDFRectTexture` (`sdf(...)`) | yes | Colour, **per-corner** radius (`Vector4f`), `stroke`, and a separate `borderColor` — a real outline-and-fill primitive, which is most of what an icon needs |
| `GuiTextureGroup` (`group(...)`) | yes | Layering — how a halo goes behind a core |
| `TransformTexture` | yes | Base of all the above: `scale`, `rotation`, `translate`, `color` |
| `StyleAnimation` | partly | `of(mui).select(el).style(prop, v).duration(f).delay(f).start()`. Its `Animation` record is `(duration, delay, ease)` — **there is no loop or repeat field.** One-shot only; continuous motion must come from elsewhere |
| `UIEvents.TICK` / `MOUSE_ENTER` / `MOUSE_LEAVE` / `CLICK` | yes | 20 Hz logic hook plus real hover events — `AtlasUi` already uses TICK, `CodexBlocks` already uses the hover pair |
| `UIElement.drawBackgroundAdditional(IGUIContext)` | yes | A `protected` per-frame draw seam for a subclass. But `IGUIContext` is narrow: `drawTexture`, transforms, scissor, element colour — **no `GuiGraphics`, no partial ticks, no vertex access** |
| Photon (already a dependency) | not here | World-space emitters, trails and beams. Its `IGuiTexture preview()` methods are editor thumbnails, not a route for FX into an arbitrary GUI |

### 1.1 The one architectural rule the whole document rests on

`AtlasUi` today rebuilds its `atlas_dynamic` layer only when `ResearchState` actually changes —
correct, and the reason it is cheap. Motion must never touch that path. Rules 53/54/55 all exist for
this class of mistake, and a screen a player leaves open while reading is the worst place to make
it.

> **Animate the texture a supplier returns. Never rebuild the element tree to animate.**

A `DynamicTexture` whose supplier computes a colour or a transform from the current time gives
smooth per-frame motion at the cost of one lambda and one texture draw — the element tree is
untouched, the layout solver never re-runs, and `ResearchState` is never consulted. Every animation
below is specified in those terms. Where a value must be *held* between frames (a hover fade, a
payoff bloom), it lives in a small mutable holder the supplier reads and `UIEvents.TICK` advances —
20 Hz for the state, per-frame for the drawing.

---

## 2. The backdrop — a real sky, baked, not a shader in a GUI

§6.1 already decided the shape: the atlas is an **equirectangular all-sky chart**, not a camera
view, and the Milky Way crosses it as a diagonal sweep. §6.3 then named the risk — projecting the
`galaxyBand` fragment shader outside the geometry it was written for (rule 50) — and named a
fallback: sample it on the CPU into a texture instead.

**§1's `ShaderTexture` finding settles it: the fallback is the only path, so it is the plan.** There
is no live-shader-in-a-GUI option to weigh, which removes the decision rather than losing it.

The distinction that makes this honest, and it is the same one §6a.2 already made for icons:

- **Positions are real data** — `NamedSkyObjects` placements, `SkyProjection`, the galactic band's
  real angle, `SkyRotation`'s window. These are read from the models, never drawn by hand.
- **Appearance is baked art** — generated once into `textures/gui/atlas/panel.png` by
  `tools/textures.py` (which already builds that file via `build_atlas_panel`, and already carries a
  `_wavelength_rgb` port of the real colour model). It reuses the sky's *palette and shapes* without
  paying a second shader risk.

So the chart does not have to be pixel-identical to the world sky. It has to be **the same sky** —
same objects in the same places, same band across the same diagonal. That is what a map owes its
territory.

---

## 3. Nodes — §6a's shapes, kept exactly, plus the motion it never gave them

§6a.2's table stands unchanged: four `NamedSkyObjects.Kind` values, each drawing as its own real
shape, outlined when unresolved and lit when identified — never a dot. Eight baked icons
(4 kinds × outlined/lit), reusing the sky's own visual identity at chart scale.

What §6a never specified is that **an outline of a nebula that never moves is still a static
sticker.** Each kind gets an idle motion derived from what that kind of object actually is — the
same reasoning the sky shaders already use, at GUI scale:

| Kind | Idle motion | Why this motion for this object |
|---|---|---|
| `EMISSION` | The core glow breathes, ~4 s period, ±15% brightness | Its exciting star is young and genuinely variable — the sky's own `astronima_nebula.fsh` already breathes at `sin(t*0.4)`, ±20%, for exactly this reason. Same fact, same rhythm, drawn in the GUI |
| `REFLECTION` | Star-flecks twinkle independently, ~1–2 s, offset per fleck | It is starlight scattered off dust; the light source is the stars. `astronima_reflection_nebula.fsh` already twinkles its flecks |
| `PLANETARY` | The ring rotates, one revolution ≈ 20 s | An expanding shell seen face-on. The sky's own ring turns at `t*0.05` (125 s) — legible at sky scale, invisible at 12 px, so the chart's runs faster on purpose (§7's argument, applied at icon scale) |
| `GALAXY` | A slow shear, one cycle ≈ 30 s, plus a steady bulge | Differential rotation is the one real motion a disc galaxy has. Deliberately the calmest thing on the chart, as in the sky |

**Unavailable objects are dimmed, not hidden, and they stop moving.** §6.2's drift gate (a target
below the horizon right now) reads as a node that is both dark *and still* — motion becomes the
signal for "this is live", which is a stronger and quieter cue than a label.

Built as: one `DynamicTexture` per node whose supplier returns a `GuiTextureGroup` of the baked icon
plus a `TransformTexture` whose rotation/colour is a function of `System.nanoTime()`. Four nodes on
screen. No element is ever rebuilt.

---

## 4. Claim figures — what "neon like Thaumcraft" is made of here

§6a.3 already fixed the geometry: a stroke anchored at each icon's own centre, with the three-way
colour split (held / refuted / outlined) that was validated in play and was never the complaint.
Kept. What follows is only *how the stroke is drawn*, which is the part that read as "какая-то
линия".

A neon line here is **three layers in a `GuiTextureGroup`**, not one rectangle:

1. **Halo** — a wide, very low-alpha `rect()` of the claim's colour, ~9 px, blurred by being large
   and faint rather than by any blur pass this GUI does not have.
2. **Core** — a bright 2 px `rect()`, near-white with the claim's hue mixed in at the ends.
3. **Travelling pulse** — a short, bright segment that runs the length of the stroke on a ~2.5 s
   cycle. Because the parent element already carries the line's `Transform2D` rotation, a child that
   translates along local X inherits the angle for free — no second angle to keep in sync.

**"Переливается" and "искажается", concretely.** A held claim's stroke is drawn as **12 short
segments** rather than one long one, each given a small perpendicular offset from
`sin(time * rate + index * phase)`. The stroke visibly breathes and wanders like a drawn line rather
than a UI divider. Cost: 12 elements per claim instead of 1. With §8's three claims that is 36
elements — against the ~78 the spectrum strip already builds today, this is affordable.

The three states differ in motion as well as colour, which is what makes them readable at a glance:

| State | Colour (unchanged from §6a.3) | Motion |
|---|---|---|
| Outlined (not yet held) | pale, dotted | Segments drift very slightly; **no** travelling pulse — nothing is flowing yet |
| Held | green, lit | Full pulse travelling end to end, segments breathing |
| Refuted | dim red | Frozen, with a single slow shudder every ~6 s — visibly *stopped*, not merely darker |

---

## 5. The motion roster — four categories, budgeted

The ask is "везде что-то происходит". The risk is a screen that never settles and becomes tiring to
read. The resolution: **idle motion is slow and low-amplitude; event motion is fast and loud.** The
eye should catch events precisely because the resting state is calm.

### 5.1 Opening

Today: `opacity 0 → 1` over 0.25 s. One tween, and the screen simply exists. It should instead
*assemble*, because that is the cheapest way to tell a player what the parts are:

| t (s) | What happens | Built with |
|---|---|---|
| 0.00 | Root dim fades in; card scales 0.94 → 1.0 with an ease-out | two `StyleAnimation`s |
| 0.15 | Chart backdrop fades in | `StyleAnimation`, delay |
| 0.30 | Nodes appear **staggered**, ~60 ms apart, each scaling 0.6 → 1.0 | one `StyleAnimation` per node, `delay` = index × 0.06 |
| 0.55 | Claim strokes **draw themselves** end to end, ~0.4 s | width tween on the stroke element |
| 0.95 | Settled; idle motion is all that remains | — |

Under a second, and by the end of it the player has been shown, in order: the sky, the things in it,
and the arguments joining them.

### 5.2 Idle

Everything in §3's per-kind table, plus: the chart's own star field twinkles (a handful of
`DynamicTexture` points, not a repaint), and a held claim's stroke keeps its travelling pulse. That
is the whole idle layer — perhaps a dozen animated textures on a 340×210 card.

### 5.3 Interaction

Hover on a node: the icon lifts ~1 px and its halo brightens over 120 ms, both on
`MOUSE_ENTER`/`MOUSE_LEAVE` (the pair `CodexBlocks` already uses). Hover on a claim stroke: the
travelling pulse speeds up. Selection: `NODE_FOCUS`, the `springStep` §5 of the parent document
already names.

### 5.4 Payoff — the one that matters most

Identifying an object is currently a chat line and a sound. It is the single most earned moment in
the tier and it should be the loudest thing that ever happens on this screen (rule 18):

1. The strip's matched line locks — its bar flares white, then settles to its own wavelength colour.
2. Control returns to the chart, and the node **blooms**: outline → lit over ~0.5 s, overshooting to
   1.25× scale before settling.
3. A ring ripples outward from the node and fades, ~0.6 s.
4. Every claim stroke touching that node **charges from that end toward the other**, so the player
   sees their new fact travel into the arguments that depend on it.
5. If a claim now holds, its stroke completes in green and its endpoints flare together.

Steps 2–5 are a one-shot sequence: a small holder set by the `ResearchState` diff that `UIEvents.TICK`
already computes, advanced per tick, read per frame by the suppliers. No new network traffic — the
sync packet that already arrives is the trigger.

---

## 6. The skybox — the animations exist; they are tuned below perception

> **Promoted to its own staged plan and built: [sky.md](sky.md) §5.7 (S7 — "the sky at rest").**
> The sky is that document's territory, and the diagnosis got sharper once measured there: the
> **galactic band took no time uniform at all** (the largest thing on screen was a genuinely still
> image, not a slow one — S7b gave it one), and the nebulae's real problem was **structural, not
> tuning** — their silhouette was a function of distance alone, so noise drifted under a perfectly
> fixed edge and read as static at any rate (S7a fixed the silhouette itself). That is why the
> sixth round's drift-rate increase, made for this same complaint, did not fix it. S7 also records
> what must *not* be touched: the Sun was deliberately slowed on an earlier report and is now the
> reference for "correct", not a candidate for speeding up — untouched here.
>
> What follows is the original measurement, kept because it is the evidence S7 rests on.

The report says only the sun and one other body animate. **Every sky shader already animates.**
Read directly:

| Shader | Motion it already has | Why it reads as static |
|---|---|---|
| `astronima_sun_core.fsh` | drift `(0.11, 0.07)`, spiral `t*0.035` | — it is one of the two that *do* read |
| `astronima_comet.fsh` | ion tail `sin(… − t*3.0)`, ±28% | — the other one |
| `astronima_supernova.fsh` | `0.9 + 0.1*sin(t*5.0 …)` | Fast, but only ±10% amplitude, and it is rarely on screen |
| `astronima_nebula.fsh` | drift `(0.14, 0.09)`, core pulse `0.8 + 0.2*sin(t*0.4)` | The **silhouette never changes** — internal noise drifts under a fixed edge, which reads as a still image |
| `astronima_reflection_nebula.fsh` | drift `(0.10, 0.07)` + fleck twinkle | Same fixed silhouette; the flecks are small |
| `astronima_planetary_nebula.fsh` | ring `− t*0.05` | **125 s per revolution** |
| `astronima_galaxy_disk.fsh` | drift `(0.015, 0.01)` | **~7 minutes per cycle**, and its own comment calls it "deliberately the slowest, faintest motion of any object in this sky" |

Each of those slow numbers is defended in its own comment by real astronomy — *"real nebulae do not
visibly churn on human timescales"*, *"structure does not visibly change on any human timescale"*.
Both statements are true, and **both are the wrong standard for this layer.** This project already
settled that question: real-science rigour governs the sim; the VFX layer may invent consistent
pseudo-physics when real physics under-delivers visually. The nebula shader's own comment even
records the same correction being made once before — sped up after "было-бы круто если бы у дымки
была анимация", i.e. *it already was animating, just imperceptibly.* That is precisely this bug,
already fixed once, and not carried across to the other three.

**The fix is tuning plus one structural change**, not new systems:

- Planetary ring: `0.05 → 0.25` (≈25 s per revolution).
- Galaxy: `(0.015, 0.01) → (0.05, 0.035)`, and add a slow differential shear so the *shape* moves,
  not only the noise inside it.
- Nebulae (emission and reflection): the structural one — **make the silhouette itself move.**
  Perturb the radial falloff by low-frequency noise in time, so the cloud's edge visibly billows.
  This is the difference between texture drifting under a stencil and a cloud that is alive, and it
  is why raising the drift rate alone would not have fixed it.
- Supernova: amplitude `±10% → ±25%`; a star that just exploded may flicker.

Every one of these is a constant in a `.fsh` file. Named as **playtest numbers** (rule 41): they are
a first pass to be looked at, not a balance claim.

---

## 7. Linearity — the honest diagnosis, which is not a visual one

> "слишком линейно всё как-то, в тауме то подумать надо, а тут очень линейно"

This is a research-structure complaint wearing the same sentence as a visual one, and no amount of
animation answers it. Three causes, in order of how much they actually contribute:

1. **There is exactly one claim.** `Claims.ALL` is `List.of(SAME_ELEMENTS)`. §3.3 designs three;
   §12's own table records M4 as *"partial — one of three."* A tree with one edge cannot feel
   branching, and nothing else on this list matters as much as this one. **Already planned, not a
   new design.**
2. **Claims have no prerequisites on each other.** §7 of the parent designs what a claim unlocks;
   until claims gate claims, three claims is a flat list rather than a tree. **Already designed,
   unbuilt.**
3. **One verb satisfies everything.** Every claim is reached by decode-a-spectrum. §4b (orbital
   resonance — timing and motion, for things that do not glow) is the designed answer and is
   tracked as M4d. **Already designed, unbuilt.**

So the honest answer is: **the non-linearity is already designed and simply is not built yet**, and
saying so is more useful than inventing a fourth system on top.

### 7.1 One real change worth making now, and it is small

Thaumcraft let you *see* research you could not yet do. Here, a claim's figure appears only once
both endpoints are identified — so until the very last step there is nothing on screen to wonder
about.

§6a.1 states the rule that constrains this: *"lines to other nodes exist only once both ends are
known — nothing is ever a link to a mystery."* Note what "known" can mean. Today the code requires
**identified**. Requiring only **captured** satisfies the rule exactly as written — you have seen
both ends with your own telescope; neither is a mystery — while putting a visible, unformed thread
on the chart the moment you have two relevant observations.

Concretely: once both endpoints are `captured`, the claim draws in the outlined state (pale, dotted,
drifting, no pulse) with its reading pane naming what it would mean. That is a question the chart
asks the player, which is the thing Thaumcraft had and this screen currently does not. One condition
changed, no new state, no new art beyond the outlined stroke §6a.3 already specifies.

---

## 8. Rule-10 table

| | |
|---|---|
| **Does what** | Replaces the atlas's flat dots and single rectangle with §6a's kind-shaped icons and anchored constellation strokes, gives every one of them motion, adds a real opening and a real identification payoff, and raises four sky shaders' motion above the threshold of perception |
| **Player does what** | Opens the atlas and watches it assemble; sees four objects that look like what they are and move like what they are; hovers and selects; identifies an object and watches the fact travel into the claims that depend on it |
| **Player sees what** | A chart that is calm but never dead at rest, and unmistakably loud at the moment something is earned — and, outside, a sky where nebulae billow and the planetary ring visibly turns |
| **Learns it how** | By shape and by motion, before any text: an outline is a thing not yet known, a lit icon is a thing known, a still icon is a thing not observable right now, a flowing stroke is an argument that holds |
| **Fails how** | Nothing here can fail a player — it is presentation. It can fail the *frame budget*, which §1.1's rule exists to prevent, and it can fail by being tiring, which §5's calm-idle/loud-event split exists to prevent |
| **Proven how** | Pure geometry (stroke segment offsets, stagger delays, projection→pixel mapping) is unit-testable and will be. Everything else is `runClient` with a human looking at it — named plainly, as every visual row in this project's design tradition is, and this document's whole existence is proof that is the gate that actually catches things |

## 9. Test plan (rule 12)

**Unit-testable, and therefore tested.** The projection→pixel mapping already used by
`pixelCenter`. Stroke segmentation: N segments spanning exactly the distance between two anchor
centres, with the first and last touching the icons (the §6a.3 complaint was a stroke *disconnected*
from its nodes — that is arithmetic, so it gets arithmetic). Stagger delay for index i. The
time→phase functions, which must be continuous and bounded — a supplier that can return an
out-of-range colour is a visual bug that only appears at one moment in a cycle.

**Deliberately `runClient`.** Whether it actually looks good. That is the entire lesson of this
document: `AtlasUi` passed every gate, shipped, and was rejected on sight.

**The specific regression to guard.** §1.1's rule — that no animation rebuilds the element tree.
A test asserting the dynamic layer is rebuilt only on a `ResearchState` change, not per tick, keeps
the cheap path cheap after someone later adds "just one more animated thing".

**Then prove the test can fail.** Feed the segmentation helper two identical anchor points (a claim
whose endpoints project to the same pixel) and confirm it does not divide by zero — the degenerate
case a real projection can produce at the chart's poles.

## 10. Mutation record

All four mutations below were actually run against the built code (not just planned) — each
confirmed red with the mutation in place, then confirmed green again after reverting it.

| Guard | Mutation run against it | Result |
|---|---|---|
| `AtlasGeometryTest.strokeSegmentsTouchBothIconRimsNotTheirBareCentres` | Dropped the half-icon-radius inset in `AtlasGeometry.strokeSegments` (`inset = 0.0`) | **red** — `strokeSegmentsTouchBothIconRimsNotTheirBareCentres`, `strokeSegmentsAreContiguousAndCoverTheFullInsetSpan` and `closeIconsClampTheInsetToTheMidpointRatherThanCrossing` all failed, confirmed, then reverted |
| `AtlasMotionTest.staggerDelayGrowsWithNodeIndexRatherThanBeingConstant` | `AtlasMotion.staggerDelaySeconds` returns `perNodeSeconds` for every index | **red** — confirmed, then reverted |
| `AtlasMotionTest.breathingBrightnessClampsAtThePeakOfEveryCycle` / `breathingBrightnessStaysLegalAcrossAFullCycle` | Removed the `Math.clamp` in `AtlasMotion.breathingBrightnessFraction` | **red** — brightness read `1.15` at the peak instead of clamping to `1.0`, confirmed, then reverted |
| `AtlasUiRebuildGuardTest.dynamicLayerRebuildsOnlyOnResearchStateChangeNotPerTick` | `AtlasUi`'s `UIEvents.TICK` listener rebuilds unconditionally instead of only inside the `!current.equals(state.research)` guard | **red**, confirmed, then reverted |

Two more guards were written beyond §10's original four, both source-scraping tests against real
bugs found while building this leaf rather than planned mutations:

| Guard | What it catches |
|---|---|
| `AtlasUiRebuildGuardTest.nodesAndClaimsAnimateThroughADynamicTextureSupplier` | Motion silently stops going through the §1.1 `DynamicTexture` mechanism |
| `AtlasUiRebuildGuardTest.claimFigureRequiresBothEvidenceObjectsCapturedNotIdentified` | The §7.1 gate regressing to `::identified`, or — the actual bug found here — regressing to no gate at all |

`AtlasGeometryTest.coincidentAnchorsCollapseToAPointInsteadOfDividingByZero` and
`segmentCountMustBeAtLeastOne` cover §9's named degenerate case directly (not a mutation of
existing behaviour, but the failure case the design itself calls out).

## 11. Phases

| Phase | Contents | Why this order |
|---|---|---|
| **A1** | §3 icons + §4 strokes, **static** — build §6a as written | The complaint's first half is answered without any motion risk at all, and it is the half with the most art in it |
| **A2** | §1.1's supplier mechanism + §5.2 idle + §3's per-kind motion | The mechanism lands once and everything later reuses it |
| **A3** | §5.1 opening + §5.3 interaction | Pure `StyleAnimation`; no new mechanism |
| **A4** | §5.4 payoff | Needs A2's holder pattern and the `ResearchState` diff that already exists |
| **A5** | §6 skybox tuning | Fully independent of A1–A4 — four `.fsh` constants and one silhouette change; could ship first if a quick win is wanted |
| **A6** | §7.1's captured-not-identified claim visibility | One condition. Deliberately last, because it is the one that wants playtesting rather than building |

## 12. Refused, and open questions

**Refused: a fragment shader for the GUI.** Not on taste — §1 found `ShaderTexture` is an
unimplemented stub in the version this project builds against. Writing one from scratch means a
custom render pipeline inside a GUI, which is §6.3's already-named risk plus rule 50's, for a
screen that does not need it once §2's baked-chart decision is made.

**Refused: Photon for the atlas.** It is a world-space FX system; its GUI-shaped methods are editor
thumbnails. Reaching for it here would be a second framework's worth of failure surface for effects
`DynamicTexture` already covers.

**Refused: force-directed / arranged node layout.** §2's thesis is that position is *given* by the
real sky. §6a.1 already refused this once when reading Outer Wilds' Ship Log, and it stays refused —
the atlas is a map, and a map that rearranges its territory for legibility is not one.

**Open — the exact motion numbers.** Every period and amplitude here (4 s breath, 20 s ring, 2.5 s
pulse, ±15%) is a first pass. Rule 41: these are playtest numbers.

**Open — how many claims before the tree feels like a tree.** §7 says three are designed. Whether
three is enough to answer "слишком линейно", or whether that number is really six, is a question
only play can answer, and it should be asked again *after* claims 2 and 3 exist rather than guessed
at now.

**Open — whether the reading pane (§6a.4) lands in this work or its own.** It is content and writing
more than motion, and it is the one part of §6a that is genuinely a separate skill from everything
above.
