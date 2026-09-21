# Design — VFX craft: making an honest reading also worth looking at

Companion to [presentation.md](presentation.md), which owns the infrastructure (`ModParticles`,
the published set, the §7 guards) and the law (§1: an effect that is not a reading is decoration).
This document owns the thing presentation.md never specifies: **the visual grammar** — blend mode,
composition, scale, shape, flow — that decides whether an honest number looks like something or
looks like vanilla.

Status: **v1, v2, and S1's first build all rejected by the user; v3 planned here; S1 and S2 now
built on Photon.** S1's original billboard-mesh build shipped and was rejected too (see §3, S1) —
rebuilt as a genuine 3D sphere once S2's Photon work made that recipe available. Both stages are
built on the **Photon library**, not the vanilla `RenderPipeline` route §1 originally sketched —
see §1.1. §0 is the post-mortem, §1 the verified technique inventory, §2 the composition, §3 the
staged build. §8 records mutations.

---

## 0. Post-mortem: two honest effects that both read as vanilla

**v1** was a soft alpha-blended billboard drifting up with jitter. **v2** added a BER mesh (two
counter-rotating crossed-quad rings), a breathing pulse, spiral ember motion, an event-tied flare,
and longer lifetimes. Every number in both is real. The user's verdict on v2 was the same as on
v1: *"still the same particles, still looks like plain Minecraft."*

That verdict is correct, and v2's failure is more instructive than v1's, because v2 did all the
things the first draft of this document said to do — layering, shaped motion, event accents — and
**still landed in the same place**. So the missing ingredient was never composition. It was this:

> **Everything drawn so far was alpha-blended. Alpha blending cannot depict light.**

`ONE_MINUS_SRC_ALPHA` *replaces* what is behind it. Two overlapping soft orange sprites make a
slightly-more-orange region — they average toward a flat wash. That is a decal, and the eye reads
decals as "a texture in the world," which is exactly the vanilla-particle read. **Light does not
average, it accumulates**: overlapping light gets brighter, and where enough of it piles up the
channel saturates and goes white. Every convincing energy effect in every engine is built on that
one property, and no amount of better motion or better composition substitutes for it.

Four more specifics, all of which follow from the same failure to think in light rather than in
sprites:

1. **No scale contrast.** Every element sat within ~2× of every other. Real light effects run
   10:1 or worse — a tiny searing core inside a large diffuse halo. Uniform scale reads as
   "a bunch of the same asset," which is precisely what it was.
2. **No overdraw.** One quad per thing. Additive effects get their depth from *many* cheap
   overlapping layers, not from one carefully-shaded one.
3. **Incoherent motion.** `EmberDrift` gave each mote an independent random phase, so forty embers
   read as forty independent random walks — i.e. as noise. A *shared* flow field (phase from
   position, not from `random`) reads as one system doing one thing.
4. **Isotropic shapes.** Round dots. Real sparks are stretched along their velocity; round is the
   single most generic silhouette available.

None of this is an argument for decoration. The composition ideas in v2 were right and are kept.
They were applied to the wrong *medium*.

---

## 1. Technique inventory — verified against decompiled 1.26 sources (rule 2)

Checked in the NeoForm sources this session, not recalled:

| Capability | Where it lives | Why it matters here |
|---|---|---|
| **`BlendFunction.ADDITIVE`** (`ONE, ONE`) | `com.mojang.blaze3d.pipeline.BlendFunction` | The whole post-mortem above. Exists in vanilla, already used. |
| **`RenderPipelines.ENERGY_SWIRL`** | `RenderPipelines` | `BlendFunction.ADDITIVE` + `EMISSIVE` + `NO_CARDINAL_LIGHTING` + `APPLY_TEXTURE_MATRIX` + `withCull(false)`, vertex format `ENTITY`/QUADS. **Additive, self-lit, UV-animatable, double-sided — and `ENTITY`/QUADS means `submitModelPart` drives it directly**, so our existing mesh code works unchanged. |
| **`RenderTypes.energySwirl(tex, uOffset, vOffset)`** | `RenderTypes:531` | Builds that pipeline with an `OffsetTextureTransform`. **The UV offset is a per-call parameter**, so passing a function of game time scrolls the texture — flowing energy, zero GLSL. Vanilla itself calls this per frame (charged-creeper swirl), so per-frame construction is precedented. |
| **`RegisterRenderPipelinesEvent`** | NeoForge client event | We can register our **own** `RenderPipeline` — any `BlendFunction`, any shader defines, reusing vanilla's built-in `core/entity` programs. Custom blend/depth behaviour without writing or shipping a shader. |
| **`SubmitNodeCollector.CustomGeometryRenderer`** | `SubmitNodeCollector:18` — `render(PoseStack.Pose, VertexConsumer)` | Arbitrary vertex geometry from a BER. Needed for the cone in §2, which is not a box and so not a `ModelPart`. |
| **`RenderTypes.dragonRays()`** | `RenderTypes:612` | Untextured additive triangles (`BlendFunction.LIGHTNING`, `POSITION_COLOR`). Vanilla's own god-ray look, if we want rays with no texture at all. |
| **Beacon beam recipe** | `BeaconRenderer.renderPart/renderQuad` | The proven vanilla light-column construction: four quads with explicit UVs, scrolled by game time. Reference geometry for the cone. |
| **`LightCoordsUtil.addSmoothBlockEmission`** | already used in v2 | Keeps emitted light coupled to `intensity01`. |

**Deliberately not used: hand-written GLSL.** Still true after §1.1 below — Photon's particle
materials draw with *its* shipped shaders (`core/hdr_particle` and friends), not a shader this mod
authors and must itself verify. The reason stands on its own: a shader is the one artefact in this
project with no automated verification available — no GPU on the test classpath, confirmed by
searching for headless-GLSL options (SwiftShader/piglit/GLSLUnit all need a real GL context this
test sourceset does not have). What §1.1 changes is not "we now write shaders" — it is that S2's
*particle system* (emission, shape, physics, blending) is now authored against Photon's engine
instead of hand-rolled against vanilla's bare `Particle`/`SingleQuadParticle` API, per the user's
explicit direction ("используй фотон библиотеку") overriding this document's earlier plan to
register a custom vanilla `RenderPipeline` for S2.

### 1.1 The Photon library (S2 onward)

`com.lowdragmc.photon` is a full particle/VFX authoring library (jarJar dependency since before
this session; genuinely unused in this mod's code until S2). Its normal workflow is a GUI editor
that exports an authored effect to `assets/<ns>/fx/<name>.fx` (NBT), loaded at runtime by
`FXHelper`. **S2 does not use that workflow.** The object graph it authors —
`FX` → `FXData` → a list of `IFXObject`s, here one `ParticleEmitter` — is plain, publicly
constructible Java (`FXData(List<IFXObject>)`, `ParticleEmitter.config` is a public field of plain
mutable settings objects), so the effect is built and tuned as ordinary code, the same way every
other reading in this mod is: no `.fx` asset, no in-game editor, no NBT round-trip.

Verified from Photon's decompiled sources (no working example shipped with the library to check
against, so read directly rather than assumed):

- `FX fx = new FX(); fx.getFxData().objects().add(emitter);` builds a definition with zero file I/O.
- `ParticleEmitter.config` (`ParticleConfig`) exposes `shape`, `emission`, `physics`, `startColor`,
  `startLifetime`, `startSize`, `renderer` as plain fields/setters — no reflection, no registry
  lookup needed for a Java-authored effect.
- `BlockEffectExecutor(fx, level, pos)` + `.start()` positions the whole tree at a block (centred,
  plus offset) and self-retires when the chunk unloads or the block changes
  (`updateFXObjectTick`) — the lifecycle primitive S2 relies on.
- Crucially, `FX.createRuntime()` **shallow-copies** the object tree by default
  (`ParticleEmitter.shallowCopy()` returns `new ParticleEmitter(config)` — a new wrapper, the
  *same* `config` reference). Every `RuntimeValue` in Photon's runtime layer reads its backing
  config field live (`() -> config.xxx`), not a frozen snapshot at emit time. So mutating
  `originalEmitter.config.startColor` **after** `.start()` has already run changes what the live,
  already-emitting particle system does on its very next read — no timeline, no re-trigger, no
  second `FX` needed. This is the mechanism `RetortPhotonSparks` (§3, S2) uses to drive the
  emitter continuously from the retort's real temperature.
- `IFXObject.isAlive()` for an `Emitter` (`Emitter.isEmitting()`: `isActive() && (!removed ||
  particleAmount != 0)`) stays true from `.start()` until something actually calls `remove()` on
  it (chunk unload, block change) — so "is my cached emitter for this block position still the one
  actually running" is a real, cheap liveness check, not a guess.
- Photon ships its own shaders for its materials (`TextureMaterial` → `core/hdr_particle` /
  `core/pixel_hdr_particle`); nothing here authors GLSL, matching the §1 constraint.

**Resolved simplification (was: no fade).** `colorOverLifetime`'s real point format was unknown
until a real exported `.fxproj` was decoded (next bullet) and showed it plainly:
`GradientColor.aP`/`rgbP` are lists of `(t, value)` points with **0..1 floats**, not the 0-255
range `Gradient.loadConfig`'s own `ColorUtils.alpha(...)` calls suggested by themselves. Sparks
now fade 1→0 alpha over their life via a two-point `GradientColor` built directly
(`new GradientColor(); getAP().add(new Vector2f(0F,1F)); .add(new Vector2f(1F,0F))`), left at its
default white `rgbP` so it only fades the live, per-frame `startColor` rather than re-deriving one.

**Real examples, not blind API reading.** The user built a test effect in `/photon_editor`,
exported it, and separately found real community `.fxpack`s online
(`blackhole.fxpack`, `SidzPhotonFxStarterKit.fxpack`, an `ldlib2.zip` of dozens of `.fxproj`s, a
working custom `nebula.fsh`/`.vsh` shader pair) — all decoded (`.fx`/`.fxproj`/`.material.nbt` are
NBT; a small Python reader handles gzip-or-raw + all tag types) rather than left as screenshots.
Two things this actually changed here:
- **The `.fxproj` project format**, confirmed by decoding one: `{data: {fx: <FX.serializeNBT>},
  meta: {name, suffix, version, version_num}}` — exactly what `FXProject`'s own
  `serializeMetadata`/`serializeProject` produce, so `RetortPhotonSparks.exportProject` builds a
  real `FXProject`, adds the code-built emitter to its `fx`, and calls the same `IProject.serialize`
  the editor's own Save does — nothing hand-reconstructed. **Gotcha, since fixed**: `.fxproj` is
  *plain* NBT (`NbtIo.write`/`.read`); only the separate `.fx` *runtime* export is gzip
  (`NbtIo.writeCompressed`/`readCompressed`). Writing a `.fxproj` compressed produced a file whose
  gzip magic bytes (`0x1f 0x8b`) `DataInputStream.readUTF` misread as a huge string length, thrown
  as `EOFException` the moment the editor tried to open it — confirmed against the exact stack
  trace and against a real `new.fxproj`'s raw (uncompressed) first bytes.
- **The "single persistent mesh particle" recipe** `RetortPhotonGlow` (§3, S1) and any future mesh
  effect should reach for first: `blackhole.fxpack`'s glowing core is not particle motion at all —
  three `shape=dot` emitters, each one `count=1` burst relayed every `duration` ticks,
  `renderMode=Model` painting a mesh (built-in sphere / a custom `.obj`) instead of a billboard
  quad. The swirl the screenshots show is the *material* animating (procedural shader / scrolled
  UV), not the particle system — a materially different technique from S2's actual moving sparks.

Not yet pulled in from these examples: node-based `ShaderGraphMaterial` authoring (would explain
the fancier community effects' shading) and adapting a real custom shader like `nebula.fsh` for a
non-billboard corona — both real, both viable (Photon ships its own compiled shaders either way,
so this still never means *this mod* hand-writes unverified GLSL from scratch), both larger asks
than this session reached.

`RetortPhotonSparks`/`RetortPhotonGlow` key their live emitter maps by `BlockPos` and never
proactively evict a dead entry (each rebuilds lazily, on next `update()`, once `isAlive()` says the
old one died) — a retort broken and never revisited leaks one small POJO per lifetime position,
bounded by "how many retorts a client has ever rendered this session," not by particle count.

---

## 2. The composition: what a working solar retort should look like

Design the *scene* first, tech second — the inversion of that order is how v1 and v2 both went
wrong. What is physically happening: a parabolic mirror concentrating raw sunlight onto a vessel
that is set into the shell of a habitat, mirror in vacuum, mouth opening into a sealed room.

### 2.1 The strongest idea available: the machine looks different on its two sides

The retort straddles the pressure boundary. That is already its placement puzzle
(`SolarRetortBlockEntity.receivingRoom`). It is also a visual opportunity nothing in Minecraft
does, and presentation.md §3.2 already commits to the physics:

- **Vacuum side (mirror):** no air. A light beam is *invisible without particulates* — so the cone
  is visible exactly insofar as there is dust, which is a real reading, not an art choice. Sparks
  thrown off follow **ballistic arcs and do not drift or settle**; presentation.md calls this
  "the single most reliable visual cue that you are outside."
- **Pressurised side (mouth, indoors):** air. Released gas actually plumes and convects. What is
  released is `finishWater` → steam, or `finishChlorate` → oxygen *and, when the dial was left
  hot, chlorine*.

So: **the same block, two different visual languages, and the difference is the pressure boundary
the whole machine exists to sit on.** Ballistic-vs-convective is a physics readout a player can
learn to read at a glance. That is what "beyond Minecraft" should mean here — not merely prettier,
but carrying something Minecraft never had to say.

### 2.2 The layers

Each is a reading. Nothing below is decoration.

| # | Layer | What it draws | What it reads |
|---|---|---|---|
| **A** | **Concentrator cone** | a tapering column of light from sky to vessel, wide at the top, converging to a point at the mouth | **tightness = `focus`** (the dial the player actually turns — a slack focus is a fat lazy cone, a tight one is a needle); **brightness = `sunlight()`**; **visibility = local dust/pressure** (invisible in perfectly clean vacuum, per §2.1) |
| **B** | **Focal core** | a very small, searing point at the convergence, additively overdrawn until the centre saturates to white with the black-body colour surviving only at the rim | `BlackBody.rgb` + `intensity01`. **The white centre is not a cheat** — an incandescent surface really does blow out to white to any eye or camera, and only additive accumulation reproduces that |
| **C** | **Vessel shell** | the block's own body glowing from within, breathing | `GlowPulse` × `intensity01` (both already built and tested) |
| **D** | **Release plume** *(indoor side)* | gas actually leaving the mouth into the room, **coloured by species** — steam white, oxygen faint, **chlorine sickly yellow-green** | `finishWater`/`finishChlorate` output. A visible chlorine release is a rule-7 instrument made of light: the hazard announces itself without a gauge |
| **E** | **Sparks** *(vacuum side)* | stretched, velocity-aligned streaks on ballistic arcs — never round, never drifting | `RetortGlow.particlesPerTick`, colour from `BlackBody` |
| **F** | **Ground spill** | a soft additive pool of the vessel's own colour on the surface beneath | `intensity01` with distance falloff |

Scale ratios are part of the spec, not left to taste: **B : C : A ≈ 1 : 6 : 40**. The searing point
must be genuinely tiny next to the cone, or the whole thing flattens back into "a bunch of sprites
the same size" — failure 1 in §0.

### 2.3 Motion rules

- **Shared flow, not independent noise.** A spark's spiral phase comes from its *spawn position
  around the mouth*, not from `random`. Adjacent sparks then move as neighbours in one plume
  instead of as unrelated random walks (§0 failure 3). Keep `EmberDrift`'s closed-form shape; feed
  it a positional phase.
- **Anisotropy.** Sparks stretch along velocity. Stretch factor rises with speed.
- **The cone does not move; its *texture* does.** Scroll the UV downward along the beam so light
  appears to pour into the focus. This is the `energySwirl` offset parameter and is where most of
  the "alive" read comes from — far more than per-particle animation.

---

## 3. Staged build

Ordered by information-per-hour, not by layer number. **Stop and look after each stage** — that is
rule 4 and it is also how we avoid a third rewrite.

### S1 — Additive light, alone — **built and rejected, then rebuilt on Photon**

Original plan (steps 1-3 below): change nothing but the medium — swap the vanilla billboard
mesh's blend mode to additive, overdraw it 3× at ascending scale, apply the scale ratio between
corona and core. **Built exactly as specified, and it still failed**: reported from play as
reading like "a flat square always turned to face the camera" — true of any billboard viewed off
its own plane, which additive blending and overdraw do nothing to fix, because the failure is
geometric (a flat quad), not photometric (how it blends). §0's own post-mortem said as much about
v1/v2 and this document still built another billboard for S1 anyway.

**Rebuilt as `RetortPhotonGlow`** (new, on Photon, same technique as S2): one persistent-looking
sphere per retort, using the exact "single burst, relayed every `duration` ticks" recipe a real,
professionally-built effect (`blackhole.fxpack`, decoded and studied — see §1.1) uses for its own
glowing core — `shape=dot`, one burst (`count=1, cycles=1`), `duration == startLifetime` so each
relayed particle's death lines up with the next one's birth, `renderMode=Model` with Photon's
built-in `sphere.obj` (verified against the asset actually in Photon's jar, and against
`MeshResource.buildBuiltin`'s own construction: `new MeshData(new ObjModelSource(Photon.id("models/sphere.obj")))`
— no resource-registry lookup needed at runtime). The same `GLOW_TEXTURE` paints it, additively,
exactly as before — only the geometry changed, not the light. `PlumbingModels.retortGlow()`/`quad()`
and the crossed-billboard `ModelPart`s are deleted, not kept alongside the new sphere.

A sphere has no wrong angle to be seen from and needs no billboard trick, camera-facing pose, or
roll animation at all — this is the actual fix for the reported complaint, not a better billboard.

Old steps 1-3, superseded: ~~swap `RenderTypes.entityTranslucent` for `energySwirl`; overdraw the
existing corona/core rings 3× at ascending scale; apply the §2.2 scale ratio~~.

### S2 — Spark shape and coherent flow — **built, on Photon (§1.1)**

Superseded plan: the paragraph below was S2's design *before* the user's Photon redirect, kept for
the record. It called for extending `IncandescenceParticle` (velocity-aligned stretched quad,
positional `EmberDrift` phase) and a hand-registered additive `RenderPipeline`. Built instead:

`RetortPhotonSparks` (new) holds one looping `ParticleEmitter` per retort `BlockPos`, shape `Cone`
(narrow angle, small radius — a believable "thrown off the hot mouth" spread; ballistic via
`physics.gravity`, no collision), material `TextureMaterial(GLOW_TEXTURE)` with `BlendMode` forced
to true additive (`ONE, ONE, ADD`) — the same texture the mesh glow already scrolls, not a new
asset. Started once per position via `BlockEffectExecutor`; every frame after that,
`config.emission.emissionRate` and `config.startColor` are overwritten straight from
`SolarRetortBlockEntity.glow()` — the exact `Glow(rgb, intensity01)` the BER's `drawGlow` already
reads, per rule 46. `SolarRetortBlockEntity.onServerTick()`'s old continuous
`serverLevel.sendParticles(IncandescenceOptions...)` stream is removed: the ambient spark read is
now entirely client-side (zero packets), driven by the block entity's already-synced glow instead
of a server-computed rate sent over the wire. `spawnCompletionFlare()`'s one-shot vanilla accent
burst on batch completion is untouched — a separate, event-tied beat, still real, not yet ported.

<details><summary>Original (pre-Photon) plan, superseded</summary>

`IncandescenceParticle`: velocity-aligned stretched quad (override the quad build rather than
using the single `quadSize` scalar), positional rather than random `EmberDrift` phase, additive
particle layer (`SingleQuadParticle.Layer` — check whether the translucent particle layer suffices
or whether a registered custom additive pipeline is needed; `RegisterRenderPipelinesEvent` is the
route if so).

</details>

### S3 — The concentrator cone (the money shot)

`CustomGeometryRenderer` from the retort BER, geometry after `BeaconRenderer.renderPart`'s recipe
but **tapered**: radius at the top from `focus`, converging at the mouth. Additive, scrolled UV,
no cull. Vertex format `ENTITY` needs position/colour/uv/overlay/light/normal per vertex.

Gate its visibility on sky access, `sunlight()`, and the dust/pressure term (§2.1). A retort with
no sky must draw no cone — that is the same honesty `workState()` already enforces.

### S4 — The pressure asymmetry

Split the emitter: ballistic non-drifting sparks on the mirror side, convective plume at the
mouth. Colour the release plume by the species actually released. New Minecraft-free helper for
ballistic vs convective displacement, unit-tested like `EmberDrift`.

### S5 — Ground spill

A single large additive quad on the surface below, alpha from `intensity01`, fading with distance.

---

## 4. What has to stay true (rules)

- **Every layer above is a reading** — presentation.md §1. The table in §2.2 is the audit.
- **Geometry and curves stay Minecraft-free and unit-tested** (rule 25): cone radius from focus,
  ballistic displacement, stretch factor, scroll rate — all `sim/optics`-style pure functions,
  none of them buried in render code.
- **One published set** (`Particles.java`) keeps a declared ceiling per role (rule: §7 guards).
  New roles are new entries, not new registrations.
- **No second copy of the physics** (rule 46): the client is *sent* `Glow(rgb, intensity01)`; it
  never re-derives colour or temperature. Extend that record if a layer needs another number —
  do not have the BER compute one.
- **Rule 4 is not optional**: every stage ends in `runClient` and the user's eyes. Nothing here is
  provable by a test, and pretending otherwise is what produced two rejected versions.

---

## 5. Which files this touches

`client/render/PlumbingIndicatorRenderers` (Retort — now just extracts render state for the two
classes below) · `client/render/RetortPhotonSparks` (S2, Photon `ParticleEmitter`, plus
`exportProject`/`defaultProjectFile` for the `.fxproj` round-trip) ·
`client/render/RetortPhotonGlow` (new, S1 rebuilt — the single persistent glowing sphere) ·
`client/render/RetortSparksCommand` (new — client-only `/astronima_fx export_retort_sparks`) ·
`client/model/PlumbingModels` (billboard mesh/`retortGlow()`/`quad()` deleted; `GLOW_TEXTURE` kept,
now painted onto the sphere) · `client/render/ModCurioRenderers` (the deleted layer's registration
removed) · `client/particle/IncandescenceParticle` (kept — still used by `spawnCompletionFlare`) ·
`registry/ModParticles` + `registry/Particles` · `block/entity/SolarRetortBlockEntity` (Glow
record, emitters; ambient stream removed from `onServerTick`) · `sim/optics/*` (new pure
functions, S3 onward) · `tools/textures.py` (additive-ready textures: bright cores, soft skirts, a
lengthwise-tiling beam texture).

**Texture note:** additive rendering wants *different* source art than alpha. Black is
transparent under `ONE, ONE`, so beam and glow textures should be near-black at the edges and hot
in the middle, with no alpha skirt doing the work. The existing `retort_glow.png` was authored for
alpha and will need regenerating.

---

## 6. Risks, and the fallback for each

| Risk | Fallback |
|---|---|
| `energySwirl` builds a `RenderType` per call; per-frame construction may churn | Vanilla does the same for charged creepers; if it costs, quantise the scroll offset to N steps and memoise |
| Additive on top of a bright sky washes out to nothing | Modulate alpha by `intensity01` and keep the core small; if still weak, register a custom pipeline with `LIGHTNING` blend (`SRC_ALPHA, ONE`) instead of pure `ONE, ONE` |
| `CustomGeometryRenderer` vertex format details wrong → nothing draws | This project has already shipped an indicator that drew on a render type nothing submitted; mitigate by building the cone at S3 only after S1 proves the pipeline works with the mesh we already have |
| The cone reads as a beacon beam knock-off | Taper is the differentiator, plus dust-gated visibility. If it still reads borrowed, drop to `dragonRays()`-style untextured rays |

---

## 7. Test plan (rule 12 — enumerated before any of §3 is coded)

**Variants** — cone radius at `focus` 0, 0.5, 1 (must narrow monotonically, must never invert or
exceed the block). Ballistic displacement at t=0, mid-flight, and past apex (must fall, must not
hover). Stretch factor at zero speed (must be 1, not degenerate) and at max. Scroll offset
wrapping across the 0→1 seam (must not jump). Every layer's alpha at `intensity01` 0 and 1.
Species colour for each `RetortProcess` output, including the chlorine case.

**Player behaviours** — walks around the retort and checks the cone reads from every angle, not
just the two the crossed quads favour. Stands outside and watches sparks arc rather than drift.
Stands inside and sees the plume convect. Loads chlorate with the dial hot and sees the release
go yellow-green *before* the analyzer says so. Watches the vessel cool through the Draper point
and confirms every layer stops together rather than one hanging behind.

**World events** — chunk unload/reload mid-glow. Roofing the retort over mid-charge (cone must
die). Night falling. Two retorts adjacent (additive layers must not sum into a white blob).

**Expected outcome** — every layer's driving number is arithmetic-identical to what the panel's
own gauge would show; no layer exceeds its declared ceiling in `Particles.ALL`.

**Deliberately uncovered** — whether it *looks* good. That is `runClient` and the user's eyes,
per rule 4 and presentation.md §7's last row. Two rejected versions is the evidence that no test
substitutes for looking.

---

## 8. Mutation record (rule 12's second half)

From the v2 build, retained because the guards are still live:

| Guard | Mutation | Result |
|---|---|---|
| `GlowPulseTest` (cold/scaling) | `amplitude = MAX_AMPLITUDE`, dropping the `intensity01` factor | red — 2 of 4 |
| `GlowPulseTest` (amplitude bound) | `MAX_AMPLITUDE` 0.18 → 0.5 | **stayed green** — the bound is checked against the class's own constant, so that assertion cannot catch a constant change by construction; the formula mutation above is what that class actually guards |
| `EmberDriftTest` (spawn point / widening) | `radiusAt()` returns max unconditionally | red — 2 of 5 |
| `ParticleCoverageTest` (type coverage) | accent emitter's `particleType` → unregistered id | red |
| `ParticleCoverageTest` (name uniqueness) | both emitters given the same `name` | red |

v3's new pure functions (cone radius, ballistic displacement, stretch, scroll wrap) each get the
same treatment as they land, recorded here.

---

## 9. Out of scope for v3, named rather than dropped

- **Custom GLSL / VBO plasma streams** and **screen-space heat shimmer** — the user's call, for
  the verification reason in §1. Revisit if §3 lands and still falls short.
- **True post-chain bloom** via a mod-registered post-effect and the outline target — real, but a
  separate render-pipeline investigation; §3's additive overdraw is the cheap 80 % of the look.
- **The rest of presentation.md §3.2's roster** (leak, frost, corona, combustion, regolith dust).
  The techniques proven here — additive, scale contrast, coherent flow, ballistic-vs-convective —
  are exactly what each of those will reuse. Prove them on one machine first.
