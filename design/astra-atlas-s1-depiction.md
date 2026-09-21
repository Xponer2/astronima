# Leaf plan — S1: object depiction, one look everywhere

Status: **built (S1a + S1b), one revision recorded.** All four object shaders carry named
`const` declarations (52 total, mechanical behaviour-preserving lift); the atlas sheets are
computed from those constants by a shape-only port in `tools/textures.py` (`_glsl_constants`
reads them by name, fatal on a missing one; the port carries no appearance numbers of its
own). Four 4x4x64px sheets bake in ~8.5s and pass `GuiArtFreshnessTest`. The identified state
plays the sheet per object (`SpriteTexture.setSprite`, per-object phase from the object id,
never a rebuild); the unresolved state keeps the existing outline, per this leaf's own
refusal of a churning silhouette. `ShaderPortStructureTest` holds the geometry (grid, frame
size, playback rate) across generator and screen, and the identified/unresolved split; its
three mutations (grid mismatch, port branch removed, sheet dropped from the identified state)
were each planted and watched going red. Two port bugs found and fixed on first run: the
vec-literal parser ate the dimension digit as a colour channel, and the additive knots
exceeded 1.0 where GLSL's RGBA8 framebuffer clamps. **The S1a section-3.5 spike (a live sky
pipeline in the GUI) was NOT run** - it needs a `runClient` session this build could not
perform - so the port is the fallback that spike exists to potentially replace, exactly as
this document already specified.

**Retune, 2026-08-28 (still unverified by eye, per §6's own admission below):** round-4 feedback
("мало движения в целом... иконки объектов не живые") led to two changes. First,
`SHEET_SECONDS_PER_FRAME` widened from `1/12` to `0.3` in both files (`ShaderPortStructureTest`
holds them equal) - the 16 frames still cost the same ~8.5s to bake (frame count is unchanged,
only the per-frame time delta), but now span a 4.8s loop instead of 1.33s. That matters because
each shader's own drift/shear consts (e.g. `astronima_galaxy_disk.fsh`'s `SHEAR_RATE = 0.06`,
`astronima_nebula.fsh`'s `DRIFT_X = 0.14`) are real per-second rates tuned for motion visible
across many real seconds; the original 1.33s window sampled too short a slice of that motion to
show anything. Second, the galaxy icon (`build_atlas_icon_galaxy`) changed from a plain tilted
ellipse to a broader disc with a bright bar through its core. A two-arm spiral was tried first -
legible zoomed in, but rendered and compared against the ellipse at the game's actual 16px icon
size (the 32px bake downsamples 2x for display) the arms vanished into the same blob the ellipse
already was; the bar survives that downsample. Both changes are arithmetic/render checks done
outside `runClient` (icon rendered and visually compared at true pixel size, playback rate
computed from the shaders' own consts) - whether either one actually reads as "alive" in a real
game session is still the open question this document's own §6 says no gate can answer.

Parent: [astra-atlas.md](astra-atlas.md) §S1. Answers round 3's first demand — *"иконки изучений
вообще говнище полное если пытался сделать похожими на то что в небе вообще не похоже ниразу"*.

Depends on: [astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md) §S4a only for the sizes it
bakes at (§4.2). Nothing else in this plan waits on anything.

---

## 1. What the sky actually draws, read out of the four shaders

Not summarised — this is what `main()` computes, per pipeline. It is here because the whole plan is
that the icon must be *this*, and you cannot port what you have not read.

| | `astronima_nebula` (EMISSION) | `astronima_reflection_nebula` (REFLECTION) | `astronima_planetary_nebula` (PLANETARY) | `astronima_galaxy_disk` (GALAXY) |
|---|---|---|---|---|
| **Silhouette** | unit disc, radius perturbed by `fbm` of the polar angle × 1.3, amplitude 0.18 | same idea, angle × 1.1, amplitude 0.22 | an annulus: `smoothstep(0.22,0.52,d) · smoothstep(1.0,0.60,d)` | an ellipse — `localPos · vec2(1.0, 2.4)`, so 2.4× narrower vertically |
| **Interior** | `fbm` turbulence at ×3 + wisps at ×8 | three octaves: haze ×2.2, wisps ×6.5, fine ×16 | three noise scales across the band: ×4, ×11, ×23, all in *angular* space | coarse ×2.4, dust lane ×4, fine grain ×11 |
| **Colour** | H-α `(0.92,0.30,0.38)` ↔ [O III] `(0.26,0.78,0.72)`, mixed **per pixel** by an independent noise field — two visible regions, not a blend | one family: dust blue `(0.22,0.34,0.62)` → mid `(0.50,0.62,0.88)` → bright `(0.86,0.92,1.0)`, driven by density | [O III] `(0.16,0.88,0.80)` interior → H-α rim `(0.90,0.36,0.22)`, driven by **radius** (real radial ionisation structure) | outer `(0.26,0.24,0.30)` → mid `(0.58,0.48,0.46)` → warm core `(0.95,0.80,0.56)`, driven by falloff |
| **Its own signature** | the Trapezium's exciting star at the centre, pulsing `0.8 + 0.2·sin(0.4t+3)` | three independent Worley star layers (scales 3.0/4.6/6.5), each star with its **own** twinkle rate and phase, plus an additive blue halo | the ring **rotates** at 0.25 rad/s (~25 s/turn); cometary knot filaments streak inward; a white-dwarf pinpoint dead centre through the hole | **differential rotation** — `shearAngle = 0.06t / (0.3 + r)`, inner material turning faster than outer; one asymmetric hard-cut dust lane; red HII knots |
| **Drift** | `(0.14t, 0.09t)` | `(0.10t, 0.07t)` | `(0.03t)` in the noise, plus the ring rotation | `(0.05t, 0.035t)` on top of the shear |

Four genuinely different objects, each with a real reason for its own signature. **None of that is
in the atlas.**

## 2. What the atlas draws today

`tools/textures.py`:

- `build_atlas_icon_emission` — two nested `_radial_glow` calls. A perfect circle with a smooth
  falloff. No noise, no wobble, no two-colour split, no core star.
- `build_atlas_icon_reflection` — one `_radial_glow`, weaker. `AtlasUi` layers **two** procedural
  `SDFRectTexture` flecks on top. The sky has three Worley layers of independently-twinkling stars.
- `build_atlas_icon_planetary` — `_ring_glow` + a small centre glow. No knots, no filaments, no
  radial colour structure; the "rotation" is one white square orbiting the rim.
- `build_atlas_icon_galaxy` — `_ellipse_glow` + a core dot. No dust lane, no differential shear, no
  knots.

Every one is painted pure white and given **one flat runtime tint** by `SpriteTexture.setColor`.
The sky's per-pixel two-colour structure cannot survive a single-colour tint even in principle.

**This is the actual root cause, stated once:** the icons are not a worse drawing of the sky
objects. They are a *different set of objects* that happen to share a category name.

## 3. The mechanism — the shader is the source, the icon is generated from it

### 3.1 The refusal, first

The lazy version of this leaf is **"draw better icons"** — hand-author a third generation of art
that resembles the shaders more closely. That is exactly what round 2 did to round 1: it moved from
`SDFRectTexture` primitives to baked PNGs and stayed a separate depiction, free to drift the moment
either side is tuned. Rule 87 is the record of this project shipping the lazy version straight after
refusing it, and this leaf would be the third instance.

**This plan is not that.** No new art is authored. The icon is *computed from the shader*, and a
guard makes divergence a build failure.

### 3.2 Constants are read out of the shader, never retyped

`tools/textures.py` already has this exact mechanism for Java: `_java_constants(relative, names)`
greps `static final double NAME = …` out of a source file and **fails fatally on a missing name**
("Missing a constant is fatal on purpose"). The codex diagrams are drawn from constants read that
way, which is why a tuned threshold cannot leave a picture teaching the old number.

The GLSL analogue is `_glsl_constants(relative, names)`, same shape, reading:

- `const float NAME = <literal>;`
- `const vec3 NAME = vec3(a, b, c);`

For this to have anything to read, each shader gets a **mechanical, behaviour-preserving edit**:
every tunable currently written as an inline literal is lifted to a named `const` at the top of the
file. Some are already named (`hAlpha`, `oxygenIII`, `dustBlue`, `midBlue`, `brightBlue`,
`hAlphaRim`, `warmCore`, `midDisk`, `outerDisk`) — those only move. The rest get names for the first
time: the edge-wobble amplitude, each noise scale, each drift rate, the ring's rotation rate, the
galaxy's stretch and shear rate, each falloff threshold.

This edit is worth doing for its own sake — `astronima_planetary_nebula.fsh` currently carries
eleven bare float literals in one expression chain, and every one of them is a tuning knob nobody
can find.

### 3.3 Only the *shape* of the formula is ported

With constants read rather than copied, the Python port contains no numbers at all — only the
structure: which noise field multiplies which, in what order, mixed toward which named colour. That
is the one thing that still exists twice, and §6's structure scan is what holds it.

Port scope, per kind: the `main()` body, plus `fbm` (each shader's own octave count and lacunarity —
`noise.glsl`'s header is explicit that these are real per-shader tuning and deliberately *not*
shared), plus `noise`/`hash` from `noise.glsl`, plus `starLayer` for REFLECTION.

### 3.4 What cannot be identical, said plainly

The GPU evaluates `fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453)` in **float32**; Python
evaluates it in **float64**. This hash is famously precision-sensitive — the two will not produce
the same noise values, so the baked icon is **the same generative process, not the same frame**.

This is acceptable and worth stating rather than hiding: the family resemblance a player needs is
"that is an emission nebula, the same kind of thing I photographed" — same silhouette behaviour,
same octave structure, same two-colour regions, same core star, same drift. It is not "the identical
pixel arrangement", which no player could check and which the sky itself does not offer either (the
object is at a different apparent size and orientation in the eyepiece anyway).

**Forcing float32 emulation is refused**: it would make the port slower and more fragile in exchange
for a correspondence nobody can perceive.

### 3.5 The alternative that would be strictly better, and why it is not chosen yet

Drawing the atlas node with the **real sky pipeline** into the GUI would make the two identical by
construction and delete the port entirely. It is not chosen because:

- MC 1.26's GUI is a deferred render-state system; the sky pipelines each want their own
  `RenderPass`, and `AsteroidSkyRenderer` already documents a hard crash from calling
  `DynamicUniforms#writeTransform` while a pass is open — a constraint invisible to
  `runGameTestServer` and catchable only in `runClient`.
- Rule 50 exists because this project has already shipped a fragment shader drawing past the
  geometry carrying it.
- No gate could tell anyone whether it worked.

**It is worth one short `runClient` spike before S1a's port is written**, using
`GUIContext.postRendering` as the candidate hook. If it works, S1a shrinks to nothing. If it does
not, S1a is already the plan. Named as a decision so it is not scrambled toward later — and the
spike is timeboxed: one session, and the fallback is not negotiable.

## 4. The leaves

### 4.1 S1a — the model, the port, and the drift guard

| | |
|---|---|
| **Does what** | Makes one description of a celestial object's appearance serve both renderers: the shader's constants are read, not retyped, and only the formula's shape is ported — so tuning the sky changes the atlas, mechanically |
| **Player does what** | Nothing directly. This is the leaf that makes every later "does the icon look like the sky" answer be yes by construction rather than by hand |
| **Player sees what** | An atlas node that billows, is textured, shows H-α and [O III] as separate regions, and has the same core star — because it is the same formula |
| **Learns it how** | Recognition: the thing in the atlas is visibly the thing in the eyepiece. This is the whole point, and it needs no words |
| **Fails how** | A shader constant is renamed and the generator **fails fatally at generation time**, naming the missing constant — the same behaviour `_java_constants` already has, not a silently stale picture. A shader's *structure* changes without the port following: §6's structure scan goes red |
| **Proven how** | `ShaderPortStructureTest` (new, §6) and `GuiArtFreshnessTest` (exists). Neither can prove the picture is beautiful; §8 |

### 4.2 S1b — baked sheets, and the sizes they are drawn at

| | |
|---|---|
| **Does what** | Bakes each kind's animated appearance into a sprite sheet the GUI can play, at one resolution serving both the chart node and the entry header |
| **Player does what** | Opens the atlas and sees objects that move — each with its own signature motion, not one shared "breath" |
| **Player sees what** | On the chart, a 24–32 px node; in an entry header, the same object at ~96–128 px. A planetary nebula's ring turns; a reflection nebula's stars twinkle out of step with each other; a galaxy shears |
| **Learns it how** | Kind is legible from motion alone before any label is read — four objects that move differently are four kinds of thing |
| **Fails how** | A sheet whose frame count and `cellSize` disagree draws the wrong cell — visible instantly and caught by §6's manifest assertion, which holds the Java's frame count against the generator's |
| **Proven how** | The sheet geometry (cells, frame count, cell size) is arithmetic held between `tools/textures.py` and the Java constants that read it — rule 46's own shape, and rule 38's (a constant a test cannot reach is a constant nobody is testing). Whether 16 frames reads as smooth is `runClient` |

**The decisions this leaf makes, with reasons:**

- **64 px source art, one sheet per kind per state.** Drawn at 24–32 px on the chart and upscaled to
  ~96–128 px in the entry header. A nebula is exactly the kind of soft, edgeless image that survives
  2× upscaling; baking a second, larger sheet doubles the cost for something only a hard edge would
  need. **Named risk:** softness at 2× is a `runClient` judgement, and if it fails the fix is a
  second sheet, not a redesign.
- **Only the identified state animates.** The unresolved state is a faint silhouette; a
  barely-visible outline that also churns is noise, not information (§S5's rule: motion must tell the
  player something). One static frame.
- **16 frames.** Measured, not guessed: a 64 × 64 emission frame with this port's four `fbm` calls
  per pixel takes **58 ms** in stock CPython; 16 frames × 4 kinds ≈ **3.7 s**, and the heavier
  shaders (planetary and galaxy carry ~6 `fbm` calls per pixel) put a realistic whole-set budget
  around 8–15 s. That is added to every `--check-gui-art` run and therefore to every `test` run,
  where the current whole suite is ~14 s.
  **If the measured total exceeds ~20 s, cut frames, not resolution** — resolution is what makes the
  object recognisable, frame count is only smoothness. Do not add numpy: `tools/textures.py` is
  deliberately stdlib-only, and one animated icon is not the reason to change that.
- **Playback: an `AnimationTexture` per node, created once and kept.** Verified from the LDLib2
  sources this session: `setCellSize(n)` for an n × n grid, `setAnimation(from, to)`,
  `setAnimation(ticksPerFrame)`, `setColor`, and it is a `TransformTexture` so scale and rotation
  still work. **The instance carries its own `currentFrame`/`lastTick` state**, so it must be built
  once and reused — constructing one inside a `DynamicTexture` supplier would reset it every frame
  and freeze it on frame `from`. That is a real trap and it goes in the code comment as well as here.
- **Per-object phase.** Two objects of the same kind sharing one `AnimationTexture` would pulse in
  lockstep, which reads as a UI effect rather than as two objects. Either one instance per node, or
  a clock-driven `SpriteTexture` sub-rect (`spritePosition`/`spriteSize`, verified present) offset
  by a per-object phase. **Preference: the sub-rect**, because it also decouples playback from game
  ticks — but either is acceptable and the leaf should try `AnimationTexture` first since it is less
  code.

### 4.3 S1c — per-object honesty. Too big; its own document

The sky is currently per-`Kind` with no per-object parameter at all: `collectNebulaMarkers` passes
colour `0xFFFFFF` to every marker, so `ANDROMEDA_GALAXY` and `M32` are pixel-identical in the sky.
Making a depiction depend on the object's own real facts — M32 has no `H_ALPHA` and should therefore
show no pink at all, which is the exact contrast `Claims.METAL_ASSAY` rests on — means introducing a
per-object uniform, which changes the sky renderer as well as the icons.

That is two builds, not one, and it also closes round 1's still-open complaint that the skybox has
too little variety. See [astra-atlas-s1c-per-object.md](astra-atlas-s1c-per-object.md).

## 5. Test plan (rule 12), written before any test

**Variants.** Each of the four kinds. Each state (unresolved outline, identified animated). Frame 0,
a middle frame, the last frame, and the wrap from last back to first. A shader with a constant
renamed. A shader with a constant added and unused by the port. A shader with a constant removed. A
port whose structure diverges (an octave dropped, a noise scale swapped, a colour mix inverted). A
sheet whose declared `cellSize` does not match the baked grid. Zero objects on the chart; every
object on the chart. An object of a kind with no sheet at all.

**Player behaviours.** Opens the atlas and looks at one node for a full loop period. Opens two
objects of the same kind and looks at them side by side (the lockstep failure). Opens an entry and
looks at the same object at header size. Leaves the atlas open for several minutes (a leak or an
unbounded frame counter would show here, and `AnimationTexture` advances `currentFrame` on game
ticks, so a long open is the honest test of its wrap). Reloads resources with the atlas open.

**World events.** A resource reload (F3+T) while the screen is open — `SpriteTexture`/
`AnimationTexture` hold an `Identifier`, not a bound texture, so this should survive, and it is
listed because "should" is not "checked". The player's dimension changes. `Minecraft.level` is null
(`AnimationTexture.updateTick` returns early on it — so the frame simply does not advance rather
than crashing, which is the right behaviour and is worth asserting is what happens).

**Expected outcome per row.** The guards below cover the mechanical rows. The perceptual rows —
"does it read as an emission nebula", "do two same-kind objects look independent" — are `runClient`
and are listed here as **deliberately uncovered**, not quietly omitted.

**The guards, and the mutation each must be seen to fail:**

| Guard | Asserts | Mutation that must go red |
|---|---|---|
| `_glsl_constants` fatal-on-missing | the generator cannot run against a shader that no longer declares a constant it reads | rename `hAlpha` to `balmerAlpha` in `astronima_nebula.fsh` and run the generator — it must exit naming the constant, not draw something |
| `ShaderPortStructureTest` (new) | every `const` declared in each `.fsh` is read by that kind's port, **and every constant the port reads is declared** — both directions, per rule 29 | add an unused `const float testUnused = 0.5;` to a shader: the "shader declares something the port ignores" half must go red. Then delete a constant the port reads: the other half must go red. **If one mutation catches both, the test is checking one direction and pretending to check two** |
| `GuiArtFreshnessTest` (exists) | the committed sheets are what the generator draws today | change the edge-wobble amplitude constant in the shader **only**, and confirm the check fails — this is the whole point of §3.2, and if it stays green the constants are not actually being read |
| sheet-geometry assertion | the frame count and cell size the Java plays match the grid the generator baked | bake 16 frames and tell the Java 25 |

**Deliberately uncovered:** every perceptual question, and float-precision agreement between GPU and
CPU (§3.4 — deliberately not pursued, so not tested).

## 6. Refused, and why

- **Hand-authored icons, third generation.** §3.1.
- **Retyping shader constants into Python.** §3.2. It works exactly once.
- **A Java copy of the shader model as a third home.** Considered as a way to reuse the
  `--dump-curves`/`CodexPortTest` numeric-agreement pattern. Refused: three copies of one model is
  worse than two, and the numeric comparison it would enable is precisely the one §3.4 says is
  meaningless across float32 and float64.
- **Float32 emulation in Python.** §3.4.
- **numpy.** §4.2. `tools/textures.py` is stdlib-only on purpose.
- **A live sky pipeline in the GUI, silently.** Not refused outright — §3.5 makes it a named,
  timeboxed spike with a non-negotiable fallback.
- **Animating the unresolved state.** §4.2.

## 7. What no gate here can prove

**No automated gate in this project draws a frame.** Whether a 24 px node reads as an emission
nebula rather than a smudge, whether 16 frames reads as motion rather than a stutter, whether a
64 px sheet upscaled to 128 px in the entry header looks soft or fine, and whether the four kinds
are distinguishable from each other at chart size — all of it is a `runClient` session and the
user's eyes.

This leaf will not report "done" on a green build. Three previous builds passed every gate and were
rejected on sight, and the honest close for this one is a screenshot of four nodes beside a
screenshot of the same four objects in the sky.
