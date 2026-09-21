# Sub-leaf plan — S1c: an object looks like *itself*, not like its category

Status: **sub-leaf plan, written before code.** Two sub-leaves, S1c-1 and S1c-2, deliberately split
because one changes the sky's renderer and one does not.

Parent: [astra-atlas-s1-depiction.md](astra-atlas-s1-depiction.md) §4.3, which flagged this as too
big for one honest pass. Grandparent: [astra-atlas.md](astra-atlas.md) §S1.

---

## 1. The gap, checked directly

`AsteroidSkyRenderer.collectNebulaMarkers` builds one `RadialQuad` per placement:

```java
quads.add(new RadialQuad(pipeline, modelView, direction, NEBULA_MARKER_SIZE, 0xFFFFFF, time,
        new Matrix4f()));
```

The pipeline is chosen by `placement.kind()`. Everything else is the same for every object: the same
size, the colour uniform hard-coded to white, an identity texture matrix. **`ANDROMEDA_GALAXY` and
`M32` are the same pixels in the sky**, and so are any two future emission nebulae.

That is not merely a missed opportunity. It contradicts real content the mod already models:

| Object | What `ObservationTarget` actually says | What the sky shows |
|---|---|---|
| `ANDROMEDA_GALAXY` | carries `H_ALPHA` — the disc's real star-forming regions, visible in every deep photograph | red HII knots (correct, by luck of the shared shader) |
| `M32` | **deliberately no `H_ALPHA`** — a compact elliptical has no cold gas left to form stars from; this is the honest scientific contrast `Claims.METAL_ASSAY` rests on | the same red HII knots (wrong) |
| `ORION_NEBULA` | `H_ALPHA`, `HELIUM_I`, `FORBIDDEN_OIII` | H-α + [O III] regions (correct) |
| `HELIX_NEBULA` | the same three lines, from a wholly different source | its own pipeline (correct) |
| `PLEIADES` | `HELIUM_I` only — reflected B-star continuum, no emission lines | blue scattered dust (correct) |

So the sky is right about three objects and wrong about one, and the one it is wrong about is
**the one whose difference a claim asks the player to notice**. A player who learns from
`astra-research`'s own §2 promise — *"the map teaches the sky"* — is currently being taught that M32
and Andromeda are the same thing, immediately before being asked to resolve a claim about how they
differ.

There is a second gap, older and still open: round 1's complaint that the sky itself is
under-animated — *"сейчас кста-те на скайбоксе тоже маловато анимаций, буквально анимка есть только
у солнца и у одного небесного тела у остальных ничего нету"*. [sky.md](sky.md) §5.7 fixed the
"animating but imperceptibly" half by making silhouettes billow. What was never addressed is that
**every object of a kind still animates identically, in phase**, because nothing gives them
different phases.

## 2. The channel already exists — verified, not assumed

Read from the decompiled 1.26 sources this session (rule 2),
`assets/minecraft/shaders/include/dynamictransforms.glsl`:

```glsl
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
```

And `AsteroidSkyRenderer` already writes all four per quad, via
`RenderSystem.getDynamicUniforms().writeTransform(modelView, color, modelOffset, textureMatrix)`.

What is currently unused, per object, **at zero plumbing cost**:

- **`ColorModulator`** — hard-coded to opaque white today. Four floats.
- **`ModelOffset.y` and `.z`** — only `.x` carries time. Two floats.
- **`TextureMat`** — an identity `Matrix4f` for every sky quad. Sixteen floats.

That is twenty-two free per-object floats already reaching every one of these shaders, needing no
new pipeline, no new uniform block, and no change to `buildQuadBuffer` or `issueRadialQuads`. This
is the single fact that makes S1c cheap enough to be worth doing, and it is why this document exists
rather than "give each object its own shader".

**Named constraint (rule 2, and a real one):** `writeTransform` calls `CommandEncoder#mapBuffer`,
which is refused while a render pass is open — `AsteroidSkyRenderer` documents having crashed on
exactly this and now writes every slice up front. Any per-object value must therefore be computed
**before** the pass opens, alongside the existing writes. It cannot be derived inside the draw loop.

## 3. What a per-object parameter should actually be

The refusal first: **per-object variation must not be a random seed.** "Give each object a different
hash offset so they look different" is the lazy version — it makes objects differ without making
them *mean* anything, and it is precisely the "purple because somebody liked purple" failure
[astra-research.md](astra-research.md) §2 already refuses.

Every per-object parameter below is derived from a real fact the model already holds.

| Parameter | Derived from | What it changes | Why it is real |
|---|---|---|---|
| **Line palette weights** | `ObservationTarget.lines()` through `WavelengthColor` | how much H-α vs [O III] vs continuum a nebula's own noise mix is allowed to reach — M32 with no `H_ALPHA` gets **zero** pink | the colour of a real object is the colour of the lines it emits; this is the same derivation `_wavelength_rgb`/`CodexPortTest` already hold |
| **Angular size** | `Placement.angularToleranceDegrees` (already per-object, already 4.0 for all five — so this needs a real value per object before it means anything) | `NEBULA_MARKER_SIZE`, currently one constant for everything | a real nebula's apparent size is a fact, and the telescope already uses tolerance as a targeting radius; making the two agree is rule 46's shape |
| **Phase offset** | a stable hash of the object's own id | when in its cycle each object's pulse/twinkle/rotation sits | two objects of one kind pulsing in lockstep reads as a UI effect; **this is the one parameter that is arbitrary, and it is arbitrary about *timing*, never about appearance** — which is exactly the [astra-atlas-redesign.md](astra-atlas-redesign.md) §7 licence: real science governs the sim, the VFX layer may invent |
| **Inclination** | the galaxy's own stretch factor, per object | M31 steeply inclined; M32 a compact near-round elliptical, which is what it actually is | a compact elliptical is *not* a stretched disc, and drawing it as one is the specific error §1 catches |

**`M32` is the acceptance case for this whole sub-leaf.** If, at the end of it, M32 still looks like
a small Andromeda, nothing here worked.

## 4. S1c-1 — the parameterisation

Changes the model and the atlas. Does **not** change what the sky draws yet, beyond passing values
the shaders ignore until S1c-2 reads them.

| | |
|---|---|
| **Does what** | Gives each placement a real, derived appearance parameter set — line-palette weights from its own spectrum, an angular size, an inclination where the kind has one, and a stable timing phase — computed in an MC-free class so it is testable |
| **Player does what** | Nothing yet; this is the model half |
| **Player sees what** | In the atlas only (S1b's sheets gain a per-object variant path): M32 without pink, Andromeda with it |
| **Learns it how** | The contrast `METAL_ASSAY` asks about becomes visible before it is asked about |
| **Fails how** | An object whose spectrum has no lines at all (`RTG_GLOW`, `ICE_LENS` — real entries in `ObservationTarget`) must produce a defined, non-crashing palette. These have no `Placement` today, so they cannot reach the sky — but a future one could, and the derivation must not divide by an empty set |
| **Proven how** | The derivation is a pure function of `(ObservationTarget, Kind)` → parameters, unit-tested per object with the M32-has-no-H-α case named explicitly. **Mutation: give M32 `H_ALPHA` in `ObservationTarget` and confirm the palette test goes red** — if it stays green the palette is not actually reading the line set |

**Cost note carried from the parent:** if the atlas bakes a sheet per *object* rather than per kind,
S1b's measured 8–15 s generation budget multiplies by the roster. It must not. The parameterisation
lands in the atlas as **a runtime tint/weight applied to a per-kind sheet**, not as more baked art —
which is a real limit on how much per-object difference the icon can show, and the leaf must say so
rather than quietly baking more.

## 5. S1c-2 — the sky reads it

| | |
|---|---|
| **Does what** | Each sky shader takes its per-object parameters from `ColorModulator` / `ModelOffset.yz` / `TextureMat` instead of hard-coded constants, so the sky finally distinguishes objects the model already distinguishes |
| **Player does what** | Looks up. Points a telescope at M31, then at M32 |
| **Player sees what** | Two genuinely different galaxies where there was one drawn twice; four objects whose animations are out of phase with each other instead of synchronised |
| **Learns it how** | Directly, by looking — and then the atlas agrees with it, because S1a made them one formula |
| **Fails how** | A shader reading a channel the renderer never writes gets zeros. **This is the dangerous failure**: zero weights means an invisible or black object, and it would look like a rendering bug rather than a missing value. The shaders must be written so that the identity/zero case degrades to *today's* appearance, not to nothing — and that is an explicit requirement of this sub-leaf, not an afterthought |
| **Proven how** | The packing and unpacking are arithmetic: a pure `SkyObjectParams` → `(Vector4f colour, Vector3f offset, Matrix4f texMat)` encoder, unit-tested round-trip against a decoder written from the shader's own reads. **The GPU side is `runClient` only** |

**Order matters and is not negotiable.** S1c-2 touches `AsteroidSkyRenderer`, which is the one file
in this area with a documented history of crashing only on the real GPU path
(`mapBuffer` inside an open pass, invisible to every headless gate). It lands **after** S1c-1 is
green and **after** a `runClient` session confirms the atlas half looks right — so that if the sky
breaks, exactly one change is in flight.

## 6. Test plan (rule 12)

**Variants.** Each of the five placements. An object with lines but no `H_ALPHA` (M32 — the
acceptance case). An object with `H_ALPHA` and no forbidden line (Andromeda). An object with all
three families (Orion). An object with one line only (Pleiades). An object with **no** lines
(`RTG_GLOW` — has no placement today; the derivation must still be defined). Identity/zero
parameters (the S1c-2 degradation case). Two objects of the same kind (Andromeda + M32 — the
lockstep case). Phase at t=0, mid-cycle, and across a wrap.

**Player behaviours.** Looks at M31 and M32 in the same telescope field — they sit close on purpose
(`NamedSkyObjects.M32`'s own comment says real M32 is right beside M31, "close enough that both fit
the same telescope field"), so this is the exact side-by-side a player will do without being asked.
Opens the atlas immediately after and compares. Plays for several minutes watching one object (phase
wrap). Uses `/astronima research identify m32` and re-looks.

**World events.** Resource reload with the sky rendering. Dimension change. Two clients on one
server — the phase derivation must be a function of the object id, **not** of client-local state, or
two players see different skies and one of them is wrong. Sky rotation carrying the objects across
the horizon while the parameters stay attached to the right object.

**Expected outcome per row.** Model rows are asserted directly. GPU rows are `runClient`.

**Mutations that must be seen to fail:**

- Give M32 `H_ALPHA`: the palette test must go red. (If it does not, the palette is not reading the
  line set — the whole sub-leaf is decorative.)
- Make the phase derivation depend on `System.nanoTime()` instead of the object id: the
  determinism test must go red.
- Write the encoder's colour into `ModelOffset` and the offset into `ColorModulator`: the round-trip
  test must go red. **If it stays green, the round-trip is testing that a record survives a copy,
  not that the packing is correct** — rule 11's exact trap.
- Zero every parameter and confirm the shaders still draw today's appearance rather than nothing
  (S1c-2's degradation requirement). This one is `runClient` and must be done deliberately, not
  assumed.

**Deliberately uncovered.** Whether the two galaxies actually read as different objects to a player,
and whether de-phasing makes the sky feel alive or merely busy. `runClient`, both.

## 7. Refused

- **A random seed per object.** §3. Variation without meaning.
- **A fifth shader per object.** The channel in §2 exists precisely so this is unnecessary; five
  pipelines for five objects does not scale to a roster and duplicates four bodies of maths.
- **Baking a sheet per object.** §4's cost note.
- **Doing S1c-2 first, or together with S1c-1.** §5.
- **Making `angularToleranceDegrees` do double duty without checking.** It is currently 4.0 for all
  five placements, i.e. it carries no per-object information yet. Reusing it as apparent size means
  first giving it real per-object values, which changes *telescope targeting* — a gameplay change
  hiding inside a rendering change. **If that is not wanted, apparent size gets its own field
  instead**, and the leaf says which it chose and why.

## 8. What no gate here can prove

Whether M32 and M31 look like two different galaxies. Whether de-phased animation reads as a living
sky. Whether the shaders still draw correctly on a real GPU at all — `runGameTestServer` has no GPU
on its classpath, which is exactly how `AsteroidSkyRenderer`'s `mapBuffer` crash reached a player
instead of a test.

`runClient`, and eyes.
