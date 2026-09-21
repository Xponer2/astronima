# System Design — The sky over the asteroid

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Companion to [presentation.md](presentation.md) (the law:
> an effect that is not a reading is decoration) and [vfx-craft.md](vfx-craft.md) (the visual
> grammar: additive light, scale contrast, coherent flow).

Status: **S0–S5 built and iterated through many rounds of `runClient` feedback. Six of §3's seven
events ship** (flare, occultation, impact flash, passing body, comet, supernova); **S6 (the Rift)
is blocked, not unstarted** — see §5's own S6 entry for why it cannot honestly be built until the
magic tier has a real phenomenon to attach it to. **S7 (the sky at rest) is built, not yet
`runClient`-verified** — §5.7, added after a play report that the sky looks static: this document
planned *what is in* the sky thoroughly and never planned what it does when nothing is happening,
and the galactic band — the largest thing on screen — took no time uniform at all until S7b gave
it one. Requested with ten reference images; §0 records
what those images actually asked for, because the brief matters more than my paraphrase of it.

**S0** confirmed the hook: `RenderLevelStageEvent.AfterSky` is real and documented (no mixin
needed, contrary to §5's own fallback plan), gated correctly to the asteroid dimension only.

**S1**: `sim/optics/StarField.java` (Minecraft-free, unit-tested, mutation-verified) gives every
star a real position on the sphere, a magnitude-skewed brightness and a genuine `BlackBody`
temperature. Rendered without a new shader: `RenderPipelines.STARS` is position-only, so stars
are bucketed by temperature into six colour groups, each its own buffer and draw call — a real,
physically varied sky built entirely from a pipeline already proven to work. Vanilla's own
default stars are switched off (`star_brightness: 0` in `dimension_type/asteroid.json`) rather
than left to draw alongside.

**S2**: the galactic band and its dust-lane nebulosity — the first genuinely new GLSL this mod
ships (`assets/astronima/shaders/core/astronima_galaxy.vsh`/`.fsh`, modelled directly on
vanilla's own twelve-line `core/sky` shader), registered as our own `RenderPipeline` via
`RegisterRenderPipelinesEvent`, drawn over a 384-quad dome. This is the one piece of the whole
sky effort with no automated check available at all — no GPU on the test classpath, confirmed
earlier this session — so it is the first thing to look at in `runClient`.

**S3 (rotation only; no custom sun yet)**: the whole assembly spins rigidly about a 35°-tilted
axis, one turn per 12000 ticks, so the sky reads as this body's own rotation rather than a static
backdrop. A replacement sun/corona was deliberately not attempted this pass — properly
suppressing vanilla's own textured sun needs a mixin, a separate, scoped piece of work, not
something to bolt on inside an already-large push.

**S4 (first cut): one named deep-sky object, real physics, honestly simplified rendering.**
`ObservationTarget.ORION_NEBULA` — M42, an HII region: the Trapezium's hottest member (θ¹ Orionis
C, ~39,000K O-type star) as the continuum source, real diagnostic lines (H-alpha, He I, and
[O III]) as the content. It is the first target whose own line set reaches
`Spectrum.FORBIDDEN_LINE_MAX_KPA`, a threshold the mod modelled long before anything existed to
show it (`SpectrographItem`'s own comment said so explicitly before this landed). Placement is a
fixed, *invented* direction (`sim/optics/NamedSkyObjects`) — real RA/Dec would be meaningless
against this dimension's own procedural, not-real band orientation (§0) — carried by the same
rotation as the stars and band, in two independent forms kept from silently disagreeing by a
cross-checked test: `AsteroidSkyRenderer` reuses the proven GPU/JOML rotation for the marker
(one bright pink quad, deliberately simplified — the real content is the spectrum, not the dot,
named rather than hidden per rule 8); `sim/optics/SkyRotation` is a from-scratch,
Minecraft/JOML-free Rodrigues-formula rotation the spectrograph's targeting calls, verified
against hand-worked textbook cases rather than against JOML (confirmed this session: `sim/`'s
test classpath carries no JOML or Minecraft dependency at all, by design). `SpectrographItem` now
checks "is the player aimed at a named object" *before* the daylight gate — a deep-sky target
needs no daylight on an airless body — falling back to the existing, unchanged Sun path
otherwise. Player-scenario gametest: aim computed the same way the item computes it internally,
one click, assert the captured target is the nebula and not the Sun.

**Fifth round: the nebula marker and the Moon both got the sun's own treatment.** The flat
single-colour nebula point was reported back as "very poorly made" — replaced with a real shader
(`astronima_nebula.fsh`): noise-shaped irregular density (no hard disc edge), the same real
H-alpha/[O III] colour pair the spectrograph itself reports on capture, a bright core knot for
the illuminating star, slow invented drift. The user also flagged the Moon was still untouched —
it now gets an opaque occluder exactly like the Sun (same verified `celestialDirection` formula,
now shared rather than sun-only, called with `EnvironmentAttributes.MOON_ANGLE`), but shaded by
**real geometry instead of vanilla's 8 baked phase sprites**: the Sun's own direction is projected
into the Moon quad's own local billboard basis (the identical rotation the quad is built with,
inverted) and passed to `astronima_moon.fsh` through `ModelOffset.xyz` as a genuine light
direction; the shader reconstructs a pseudo-sphere normal from the flat disc
(`x, y, sqrt(1-x²-y²)`, the standard billboard-sphere trick) and shades a real, continuously
correct Lambertian terminator — full moon, new moon and everything between fall out of the same
one formula rather than a phase lookup, and the animation the user asked for arrives for free as
`SUN_ANGLE`/`MOON_ANGLE` change, with no invented time hack needed. Regolith texture (two-octave
noise) and a restrained limb falloff add surface detail; a small, deliberately dim additive glow
(`astronima_moon_glow.fsh`) — explicitly *not* a corona, since an airless body has no atmosphere
to make one real — rounds it out. `AsteroidSkyRenderer#drawRadialQuad` was generalised from a
sun-only `float timeSeconds` parameter to a full `Vector3f modelOffset`, since the Moon needed to
smuggle a direction through the same otherwise-unused uniform slot the Sun already smuggles a
float through.

**Sixth round: found at last, then two more notes.** The nebula marker was reported "genuinely
cannot find it" — the actual cause was size, not the shader: `NEBULA_MARKER_SIZE` was 0.7 against
a `MOON_SIZE` of 22 and `SUN_CORE_SIZE` of 34, thirty-to-fifty times smaller, a couple of pixels
on screen regardless of how much internal detail the shader carried. Raised to 11. Once found,
the verdict was positive ("нашёл круто, красный с зелёным мне нравится") with two follow-ups: the
Sun's own vortex rotation read as too fast, and every body should have both its own animation
rate and its own distinct signature rather than sharing one look. The Sun's rotation and drift
rates were cut to roughly a third across both `astronima_sun_core.fsh` and
`astronima_sun_halo.fsh` (kept identical between the two, so the corona still turns with the
surface). Each body now carries one deliberately different animated quirk, named as real or
invented at its own site: the Sun gets a slow overall brightness "breathing"
(invented magnitude, real in kind — every star's output genuinely flickers, the Sun's own is
smaller than this); the nebula's exciting-star core pulses (invented rhythm, standing in for a
still-forming star's real variability); the Moon gets the **opposition surge** (Seeliger effect)
— a real photometric brightening right at full-opposition geometry, computed from the same
projected light direction already driving its phase shading, so it required no new data, only a
`smoothstep` on `lightDir.z`. The nebula's own drift rate was also raised (it was animating
already, just too slowly to notice within a normal look).

**Seventh round: the Moon was wrong, and there was no command to have caught it sooner.** Reported
back "тупо белая, неважно какое время суток" (just white, no matter the time of day) — a real
bug, not a shading-taste complaint, and the debug-command rule should have caught it before the
first `runClient` rather than after. Root cause, found by reading `asteroid_day.json` rather than
guessing: its own `minecraft:visual/moon_angle` track is the sun's `sun_angle` track with a
constant +180° added to both keyframes (540/180 mirroring 360/0) — meaning `MOON_ANGLE` sits in
exact opposition to `SUN_ANGLE` at every tick of every day. This engine has no independently-
orbiting moon at all; real lunar phases are faked entirely through the separate `MOON_PHASE`
attribute (the same one vanilla's own 8 baked sprites read), decoupled from the sun/moon angle
relationship. The first cut's "real geometry" terminator — projecting the Sun's own direction
into the Moon's local basis — was therefore mathematically guaranteed to always compute exact
full-moon geometry, regardless of anything. Fixed by synthesising the light direction from
`MOON_PHASE.index()` instead (0 = full through 4 = new, 45° apart around a full turn) — the
shader itself needed no change at all, only the source of the direction it was handed.

Added `/astronima sky` — prints `sun_angle`/`moon_angle`/`star_angle`/`moon_phase`/
`star_brightness` at the player's position, read straight from `Level#environmentAttributes()`
rather than through a client `Camera`, so it works as an ordinary server debug command. This is
the tool that would have shown the moon_angle/sun_angle lockstep directly rather than needing a
screenshot round-trip; the debug-command rule should have put this in from S3 (when the Sun's own
direction-reading code first landed), not added reactively after a real bug.

**Eighth round: two more L4 objects, each its own real kind, not a reskin.** The user's standing
request ("каждый косм обьект должен быть уникальным") ruled out simply reusing Orion's own shader
with a different colour for the next two objects — checked against the real astrophysics, and it
turned out reuse would have been dishonest anyway: `ObservationTarget.PLEIADES` (M45) is a
*reflection* nebula, not an emission one — no ionised gas, no forbidden line, blue/cyan from
scattered starlight rather than red/teal from recombination — so it draws through a new
`reflectionNebula()` pipeline (`astronima_reflection_nebula.fsh`): single-hue blue-white palette,
several independently-twinkling embedded stars (real: the Alcyone group) rather than one pulsing
core. `ObservationTarget.HELIX_NEBULA` (NGC 7293) is the *same* emission family as Orion
(recombination + [O III]) but from a dying star's exposed core rather than a young HII region —
real planetary nebulae are shell-shaped, "the Eye of God," so `astronima_planetary_nebula.fsh`
draws a genuine annulus (density peaking in a ring, not at the centre), teal interior warming to
red at the rim (radius-driven, matching where H-alpha survives further out than [O III] does in
real Helix photographs), a pinpoint white dwarf visible through the ring's own hole, and the
shell itself slowly turning — its own signature, distinct from Orion's pulse and the Pleiades'
twinkle. `NamedSkyObjects.Placement` gained a `Kind` (`EMISSION`/`REFLECTION`/`PLANETARY`) so the
renderer picks the right pipeline per object; `SpectrographItem`'s targeting code needed no
change at all, since it already iterated `NamedSkyObjects.ALL` generically. New tests hold each
target's real line content against `Spectrum.capture` (including that the Pleiades carries no
forbidden line at all, unlike the two emission nebulae) and confirm every placement is
independently findable and none sit closer together than their combined aim tolerance.

**Ninth round: the "real MOON_PHASE" fix was also wrong, caught by the debug command it shipped
with.** The user re-ran `/astronima sky` of their own accord, across several `/time set` jumps
spanning far more than one 8-phase cycle, and pasted the raw log: `moon_phase` never once left
`full_moon (index 0 of 8)`, no matter how far time was pushed. Reading
`net.minecraft.world.timeline.Timeline` (rule 2, one layer deeper than the previous round) showed
why: a `Timeline` only ever writes the attributes explicitly listed in its own `tracks` map, and
`asteroid_day.json` carries no `minecraft:visual/moon_phase` track at all — nothing anywhere ever
assigns the attribute a value for this custom dimension, so it sits at its registered default
(`MoonPhase.FULL_MOON`) forever. Round eight's fix was correct code applied to an attribute that
simply never varies here. `MoonPhaseLighting.currentPhaseIndex(gameTimeTicks)` replaces it:
computed directly from elapsed real ticks, paced against the same clock the asteroid's own axial
rotation already uses (`ROTATION_PERIOD_TICKS`), for the same reason — the Moon's own phase, like
the body's spin, is a physical process independent of `/time set`'s illumination-angle clock, not
something that should reset just because a tester fast-forwarded the day. `/astronima sky` now
prints the (still-unused, still-stuck) attribute value alongside the actual rendered phase index
side by side, so this stays visibly honest rather than quietly diverging again. The debug command
paid for itself twice in one session — first catching the moon_angle/sun_angle lockstep, then
catching that the "real" data it pointed to next was itself silently unwired — both from the
user reading its own printed log, neither from a screenshot.

**Tenth round: L4 complete.** `ObservationTarget.ANDROMEDA_GALAXY` — the fourth object, and the
furthest in kind from the other three: a whole galaxy, not a nebula. Real content: its integrated
light is dominated by an old bulge population of cool G-K giants, spectrally many Sun-like and
cooler stars superimposed, which is why it reuses the Sun's own real absorption lines (sodium,
calcium, iron) almost unchanged rather than inventing a new set — plus H-alpha, which the Sun does
not show, for the disc's own real star-forming regions. `astronima_galaxy_disk.fsh` draws the
real elongated shape every photograph of M31 shows (built directly into the distance check via a
stretched coordinate, not decoration), a warm bulge core fading through a dust lane into a cooler
disc, and sparse, faint knots for barely-resolved OB associations — with deliberately the
slowest, faintest drift of any object in this sky, since a real galaxy's own structure does not
visibly change on a human timescale, unlike a young star cluster's twinkle or a planetary
nebula's turning shell. `NamedSkyObjects.Kind` gained `GALAXY`; the spectrograph and every
generic test (findability, pairwise separation) needed no changes, since both already iterate
`NamedSkyObjects.ALL`.

**Eleventh round: the three newer L4 shaders were under-detailed compared to the Sun's, and it
showed.** Reported back plainly: "солнце выглядит нереально детализированым, а остальное мыльное
и слабо детализированое" — fair, and the reason is real: the Sun's shaders went through five
rounds of escalating detail demands this session, the three newer nebula shaders shipped on their
first pass with none of that iteration. Specific complaints, each with a specific cause:
- **Pleiades: "звёзд вообще не увидел"** — the embedded stars were a `smoothstep` threshold on
  smooth `fbm` noise, which produces a faint brighter smudge, not a point; `fbm` simply is not
  peaked enough to read as a star at any reasonable threshold. Replaced with a real jittered-point
  cellular star field (`starLayer`, three independent scales, each with its own twinkle phase and
  rate) — the same technique real starfields use, not noise dressed up as one.
- **Andromeda: "выглядит тупо как желтоватый туман"** — a single smooth radial falloff cannot read
  as "compact bright bulge inside a much larger faint disc" no matter how it's coloured; it was
  one gradient, not two structures. Rebuilt with a separate, sharp `bulgeCore` term, a third noise
  octave for disc grain, an asymmetric (not centred) dust lane matching real M31 photographs, and
  two knot-field scales for its own star-forming regions.
- **Helix: "внутри чёрное и белая точка"** — correct diagnosis: the ring's own density term went
  to zero inside its inner radius, so the "eye" really was flat black except the pinpoint. Added a
  third ring-texture octave, real radial "cometary knot" filaments streaking in from the shell
  (a genuine, photographed Helix feature), and a faint inner glow — the cavity now has content,
  not emptiness.

All three shaders now carry the same five-octave `fbm` and multi-layer-blend structure the Sun's
own shaders converged on, rather than the leaner two-octave first draft every one of them shipped
with.

**Twelfth round: an actual bug in the Pleiades' star placement, plus Andromeda still not
contrasty enough.** Two screenshots came back: the Pleiades marker showing scattered flat grey
squares and triangular slivers ("клипаются" - they clip), and Andromeda still reading as
undifferentiated yellow haze. The Pleiades bug was real and specific: `starLayer`'s first version
only ever searched the single grid cell a fragment's own scaled position fell into for its
nearest star — the classic single-cell Worley-noise mistake. A star sitting near its own cell's
edge has a glow radius that extends past that edge; with no neighbouring cell considered, the
glow was hard-cut exactly at the cell boundary instead of fading naturally, which is precisely
what a hard cut along a grid line looks like on screen. Fixed by searching the full 3×3
neighbourhood and keeping the closest real star found anywhere in it — the standard, correct
technique, with no cell boundary left for anything to clip against. Andromeda's bulge core and
dust lane were both pushed much harder: the bulge from a cubed, 0.6-capped blend (barely brighter
than its surroundings) to a genuinely small, genuinely saturating hot point (0.95 blend, no cube);
the dust lane's own cut from 0.18 (a mild dimming) to 0.04 (near-silhouette, matching how the
galaxy band's own dust lanes had to be tuned) — a real dust lane has to read as *absence*, not a
slightly darker patch of the same glow.

**Thirteenth round: the Moon's third fix was also wrong, for a usability reason rather than a
data one.** Reported back a second time as "тупо белая... даже когда время проматываю" (just
white, even scrubbing time) — from the tester's chair, indistinguishable from the first two
rounds' bugs, but the cause this time was a design choice rather than a data-source mistake:
round eight paced the phase against `Level#getGameTime()`, deliberately chosen because that clock
does *not* move with `/time set` (verified against `TimeCommand` — it only mutates a separate
`ServerClockManager`), reusing the same reasoning already applied to the asteroid's own axial
rotation. That reasoning is defensible in the abstract (a body's phase, like its spin, arguably
should not jump because a tester fast-forwards the day) but it directly broke the only testing
method actually being used: scrubbing time with `/time set` never touches `gameTime` at all, so
every test looked identical to the first two real bugs. Fixed by pacing against `SUN_ANGLE`
instead (`MoonPhaseLighting.phaseIndexForSunAngle`) — the one value every round of this saga has
already shown responds correctly and immediately to `/time set`. Traded deliberately: the Moon
now completes a full 8-phase cycle once per day rather than over several, less astronomically
proportionate than the previous approach, in exchange for actually being verifiable the way the
tester verifies things — a mechanic that cannot be tested the way it is actually tested is worse
than one paced unrealistically but confirmable. `astronima_moon.fsh` itself has needed no change
across any of the four rounds this bug took to actually land.

Compiles, full test suite green, gametest boot clean (135/135). L4 (Orion Nebula, the Pleiades,
the Helix Nebula, Andromeda — one emission nebula, one reflection nebula, one planetary nebula,
one galaxy, each its own real kind and its own shader) is now built.

---

## S5.1 — The flare, first cut: a real scheduler and a real visual, an honestly deferred hazard

§3's flare row asks for two things bolted together: a visible warning (the sun brightens, throws
an arc) and a mechanical consequence (radiation, minutes later). Investigated before writing any
code (rule 10): **no radiation/dose mechanic exists anywhere in this codebase.**
`sim/magic/Coherence.java`'s own `radiationSeconds` term already says so in its own comment —
*"No dose, no correlated errors — true today because nothing in the game emits one yet"* — and
names its real home, `astra-incognita.md`'s own **v0.79 radiation** tier, not yet built. Wiring a
flare to a hazard that does not exist would mean inventing a whole new damage/shielding tier as a
side effect of a sky feature, exactly the kind of undesigned mechanic rule 10 exists to prevent.

**So this first cut ships only what the sky can honestly deliver on its own: the instrument, not
the hazard it is meant to warn about.** Named plainly, not hidden (rule 8) — the radiation half of
this row stays a documented gap until v0.79 exists to receive it, the same shape as
`SpectrographItem`'s own `RTG_GLOW`/`ICE_LENS` staying debug-command-only until their blocks do.

**The scheduler** (`sim/sky/FlareSchedule`, Minecraft-free, seeded, deterministic):
- `PERIOD_TICKS = 30000`, `JITTER_TICKS = 9000` — a flare's start time in cycle *n* is
  `n * PERIOD_TICKS + jitter(n, seed)`, where `jitter` is a deterministic per-cycle pseudo-random
  offset in `[-JITTER_TICKS, JITTER_TICKS]`. This is what "periodic and learnable" actually means
  numerically: roughly every 30000 ticks, never exactly, same for every player and session given
  the same seed.
- `RAMP_TICKS = 200`, `HOLD_TICKS = 400`, `DECAY_TICKS = 600` — a flare's own visible shape: ramps
  to full intensity over 10 seconds, holds 20, decays over 30. Total duration 1200 ticks.
- **Never two flares back to back, by construction, not by luck:** the minimum possible gap
  between two consecutive flares' start times is `PERIOD_TICKS - 2*JITTER_TICKS = 12000` ticks —
  ten times the flare's own 1200-tick duration, so two flare windows can never overlap or run
  close enough to read as one continuous event.

**The visual, this pass:** the Sun's own colour mixes toward white by the current flare intensity
(`AsteroidSkyRenderer#drawSunOccluder`, Java-side colour blend, no new shader), and its halo grows
up to 40% larger at peak — a real, visible brightening and a real, visible corona growth, using
only plumbing that already exists. **Deferred, named plainly:** the asymmetric CME arc itself
(needs new shader geometry, not just a colour and size change) and the mechanical radiation
payoff (needs v0.79). Both are real gaps in the design, not silent omissions.

**Test plan (rule 12), implemented as `FlareScheduleTest`, thirteen tests:** determinism (same
time+seed → same intensity); different seeds actually produce different schedules; zero outside
any flare window; the ramp/hold/decay shape lands where the formula says it should (0 at the exact
start, ~0.5 mid-ramp, exactly 1.0 through the hold, back near 0 by the end); intensity always in
`[0,1]` scanned across ten full periods; the back-to-back property held directly against 500 real
cycles' worth of start times, not inferred from the jitter bound by inspection; a 200-period
simulated span produces a flare count within 20% of `span / PERIOD_TICKS` (periodic, not a
degenerate absence or over-firing); `nextFlareStart` is always strictly after the tick it is asked
about, and correctly finds a real flare one tick before that flare's own start.

`/astronima sky` now also prints live flare intensity and ticks until the next one — deliberately
un-synced with `/time set` (a flare is a real-time hazard warning the player has to react to
within actual elapsed ticks, not a day-cycle cosmetic like the Moon's phase turned out to want),
labelled as such in the printed line itself so that independence reads as intentional rather than
as the same "stuck" bug the Moon went through three rounds to actually fix.

**S5.1 immediately followed by S5.2 — the occultation, real end to end, plus the debug-command
rule's other half.** Reminded mid-build: reading a schedule's state is only half the rule: *"а
команды вызова и не просто чтения?"* (commands to trigger, not just read?). `SkyEventOverride`
(`sim/sky`) is the fix — a small, explicitly non-persisted, same-process static that both the
flare and the occultation now resolve through instead of calling their own schedule directly, so
`/astronima sky flare <0-1>` / `/astronima sky occultation <0-MAX_DEPTH>` (and their own `clear`
subcommands) force a test value that is visible to *everything* that reads it, not just the
picture — the exact two-copies-that-can-disagree risk rule 46 already names.

`OccultationSchedule` mirrors `FlareSchedule`'s own shape (`PERIOD_TICKS = 18000`,
`JITTER_TICKS = 5000`, the same never-back-to-back guarantee by construction) but shorter and
shallower, matching the design's own "brief, sharp *partial* darkness": `DURATION_TICKS = 400`
(a fifth of a flare's own length) and a hard `MAX_DEPTH = 0.75` ceiling — this event is never
allowed to read as a total blackout. Twelve tests hold the same properties `FlareScheduleTest`
does, plus the depth-never-reaches-1.0 guarantee specifically.

**This is the one event in §3 marked "mechanical," and it is now real end to end, not just
visual:** `SkyExposure.sunlightAt` — the single authority both `SolarRetortBlockEntity` and
`SolarArrayBlockEntity` already read — now multiplies its own result by `1 - depth` whenever an
occultation is active, gated strictly to the asteroid dimension (a vanilla overworld the retort
is somehow placed in must read exactly as it did before this event existed). The visual reuses
the Moon's own shader and pipeline rather than a new one: a small dark body, sized well under the
Sun's own disc, swept across it over the transit's real duration using a perpendicular "right"
vector computed from the Sun's own direction, shaded with `MoonPhaseLighting`'s own new-moon
light direction so it reads as a flat, uniformly dark silhouette with no terminator to explain —
the honest look for an unlit body crossing a bright one, built entirely from pipelines and
lighting math this file had already proven.

**Two follow-ups, both from real feedback.** First: forcing an occultation with any depth except
`clear` drew the exact same static black disc dead centre of the Sun, because the transiting
body's own size never referenced the depth value at all, and a debug override with no real
elapsed time was frozen in place rather than swept. Fixed by sizing the body between a real
minimum and a depth-scaled maximum, and by looping a slow preview sweep during an override
instead of freezing it — a real scheduled transit already used elapsed time correctly, this only
fixed the debug-only preview path. Second, offered with real cited solar physics rather than
asked for blind: coronal loops — magnetic flux tubes anchored where the field breaks through the
photosphere, textbook-real, the same magnetic activity that produces the sunspots already in
`astronima_sun_core.fsh`. Added to the halo shader as four explicit parametric arcs (`hash`-seeded
anchor angle, angular width, and height per loop — not decorative noise, an actual family of
circles whose footpoints sit flush against the photosphere and whose apex bulges into the
corona), anchored at a fixed `PHOTOSPHERE_EDGE` in the halo's own local coordinates (~0.4, not
d=1 — the halo quad is roughly twice the disc's own physical size, so d=1 there is the halo's own
far edge, not the surface), each with its own slow travelling-brightness ripple standing in for
real plasma flow along the field line. Rotates in the same time-rotated angular frame as the
granulation and streamers, so the whole system turns together rather than as an independent
overlay.

**Two more real fixes.** First: "видно чёрный круг который движется" (a black circle just
floating and moving) — correct, the transiting body drew its own full disc unconditionally,
visible even sitting in empty space or over the corona rather than only when actually
silhouetted against the Sun. Fixed with a dedicated `astronima_transit_body.fsh`, no longer a
reuse of the Moon's own shader: the sweep offset and body size are converted to the Sun's own
radius units and passed through `ModelOffset.xy`, so a fragment survives only if it falls inside
*both* the body's own circle and the Sun's — invisible everywhere the two discs do not actually
overlap, exactly the masking behaviour asked for. `TRANSIT_SWEEP_AMPLITUDE` trimmed from 60 to 45
to match (most of the old sweep range was now honestly-invisible dead time before the body ever
reached the disc).

Second: "выглядят глупо ещё и крутятся не как в реальной жизни" (the coronal loops look stupid,
and rotate nothing like real life) — both halves were real mistakes, not taste. Four independent
loops scattered evenly around the whole rim is not how real active regions look (loops cluster
together over one small patch, not spread across the entire disc), and spinning the whole bundle
at the granulation's own fast rate is not how real solar rotation works (dramatically slower — a
region a player can visibly watch orbit the rim reads as a toy). Rebuilt as one active region
(not four independent points) whose own drift rate is under a ninth of the granulation's, with
four loops of varying size clustered close together inside it, each line thickened with a soft
glow shoulder so it reads as a genuine filament rather than a hairline lost in the streamer noise.

**S5.3 — impact flashes, the third and last of the simple events.** Genuinely different in kind
from the flare and the occultation: it happens on the ground, near the player, not on the
celestial dome, so it lives in a new `sky` package (not `client.sky`) and fires server-side off
`LevelTickEvent.Post` rather than the client sky renderer. `ImpactSchedule` (`sim/sky`) is a
one-tick pulse, not a held value like its two siblings — a real impact is instantaneous, so
`firesAt(gameTimeTicks, seed)` is a boolean, not an intensity curve, and nine tests hold exactly
that (never fires two ticks running, still periodic-and-learnable over a long span, the same
never-collide guarantee by construction).

**The design's own point, load-bearing, not decoration:** *no meteor streak.* There is no air
here to burn an incoming body, so nothing crosses the sky first — `ImpactFlashEvents` spawns
nothing until the moment of impact itself: a real `ColorParticleOption`-carrying `FLASH` particle
(silent, momentary) at a real terrain position found via `Level#getHeight(MOTION_BLOCKING, x, z)`
40-90 blocks from each player ("at the horizon," not underfoot), plus a `CLOUD`-particle regolith
plume — vanilla's own particle physics used as-is for the plume rather than a new particle class
tuned to `Microgravity.GRAVITY_MULTIPLIER` (the mod's own established low-gravity constant,
already real and tested for player movement), an honest first-cut simplification named as such
rather than a claim about this body's real gravity. `/astronima sky impact now` triggers one
immediately near the caller — an instantaneous event has no continuous state to override the way
the flare/occultation do, so "force it" is simply "call the same code path now," and `reportSky`
prints ticks until the next real one alongside it.

Compiles, full test suite green, gametest boot clean (135/135). All three of §3's "simple" events
(flare, occultation, impact flash) are now built. Remaining and explicitly deferred: comet,
supernova, passing body, the Rift (S6) — all named in §3, none staged for this pass.

**Occultation rebuilt a second time: shading and blur in the Sun's own shader, not a separate
masked quad.** Reported back precisely: "иногда черный круг появляется вообще не там где нужно и
вылазит не по размерам солнца... появляется прям из середины солнца слева, и движется очень
быстро а когда доходит до конца опять появляется слева" — sometimes in the wrong place, wrong
size, appearing out of the Sun's own middle, snapping back to the left at the end of its sweep.
Both were real, findable causes, not vague dissatisfaction: the transiting body's mask depended on
its own circle lining up pixel-for-pixel with the Sun's own bulging, prominence-irregular edge —
two independently-built boundaries that were never going to agree — and the debug preview's own
modulo-based loop wrapped hard from its end back to its start every cycle, which is exactly what
"appears out of the middle, snaps back left" describes. The user's own suggested fix was the right
one: move the darkening *into* `astronima_sun_core.fsh` itself, as a soft `smoothstep`-blurred
dimming of the disc's own existing colour, rather than a second object that has to be kept in
registration with the first. `AsteroidSkyRenderer` now smuggles the shadow's centre and radius
(both in units of the Sun's own true radius) through the core's own `ModelOffset.yz` — free
capacity, `ModelOffset.x` already carrying time — and the debug preview sweeps back and forth
smoothly instead of wrapping. `astronima_transit_body.fsh` and its pipeline are deleted outright;
`SkyExposure`'s own mechanical dimming was never part of the visual and needed no change.

**S5.4 — the passing body, §3's last "simple" event.** "давай короче дальше по плану" (continue
per the plan) — the next unbuilt row in §3's own table: *"a companion asteroid drifts across,
visibly tumbling"*, real content because a belt genuinely has more than one body in it and one
occasionally passing close enough to see is exactly what belt density looks like from the ground.

`PassingBodySchedule` (`sim/sky`) mirrors `FlareSchedule`/`OccultationSchedule`/`ImpactSchedule`'s
own shape — `PERIOD_TICKS = 50000`, `JITTER_TICKS = 15000` (the rarest of the four events, matching
a real close encounter being the least common thing a belt offers), `DURATION_TICKS = 600`, the
same never-collide-by-construction guarantee — plus two things its siblings don't need: a real
`startDirection`/`endDirection` per cycle, each an unbiased point on the unit sphere via Marsaglia's
method (`StarField`'s own established technique, rule 46: one law, not reinvented), so a pass
crosses a genuinely different arc of sky each time rather than always retracing the same line. A
`cycleForEventStart` inverse lookup lets the renderer recover which cycle's own path a given active
start tick belongs to — and, for a debug-forced pass with no real cycle behind it at all, falls back
to a synthetic-but-still-deterministic cycle number rather than needing a second code path.

The shader (`astronima_passing_body.fsh`, sharing `astronima_sun.vsh` like every other billboard
here) gives the body its own independent tumble — real in kind (small irregular bodies are not
spherical and do not present the same face as they turn), invented in its exact rate — over two
octaves of crater/regolith noise, and a single fixed lit/shadowed side rather than the Moon's own
full sun-relative phase geometry: a body on screen for a few dozen seconds does not reward that
precision, named plainly in the shader's own comment rather than silently skipped. Drawn through a
new `AstronimaSkyPipelines.passingBody()` pipeline (same builder shape as every other sky disc,
translucent, no new plumbing beyond the fragment shader) via `AsteroidSkyRenderer#drawPassingBody`,
which lerps between the active cycle's own start and end directions by elapsed-fraction-of-600-ticks
and renormalises to the unit sphere — a straight per-frame lerp, not an orbit integration, because
the difference is invisible across a pass this short.

**The debug-command rule's own distinction, made explicit again:** a passing body is a held,
multi-second event like the occultation, not a one-tick pulse like the impact flash — so "force it"
(`/astronima sky passing now`) can't just replay a single code path the way `impact now` does. It
needed `SkyEventOverride` extended with its own shape: `triggerPassingBodyNow` records only the
tick the command ran, and `resolvePassingBodyActiveStart` runs that forced pass out over its own
real `DURATION_TICKS` window exactly like a natural one, then falls back to the real schedule on its
own once that window elapses — no explicit clear needed, unlike the flare/occultation's held-value
overrides. `reportSky` prints whichever is true right now: `ACTIVE now (n/DURATION_TICKS ticks in)`
mid-pass (a live tick count against whatever the constant currently is, not a fixed number quoted
here — it has already changed twice since this line was first written), or `next in n ticks` when
none is running.

`PassingBodyScheduleTest`, eleven tests (one later strengthened — see the follow-up below): the
same determinism/seed-variance/non-overlap/roughly-expected-count/next-lookup shape every schedule
here gets, plus three new to this event — `startDirection`/`endDirection` are always genuine unit
vectors, a pass's own start and end are never the same point (a real path, not a flicker), and
consecutive cycles never retrace each other. Compiles clean, gametest boot clean (135/135 —
unchanged, this event has no block state of its own to gate). §3's passing-body row is now built;
comet, supernova, and the Rift (S6) remain named and deferred.

**Follow-up, from real `runClient` testing: "тупо крутящийся шарик который стоит на одном месте...
он даже не двигается"** (just a spinning ball standing in one place, it doesn't even move) —
"выглядят глупо ещё и крутятся" (looks stupid, and rotates) all over again, this time for the
passing body rather than the coronal loops, and for a genuinely different pair of real causes.
First: `DURATION_TICKS = 600` (thirty real seconds) meant even the widest possible sweep moved the
body only a couple of degrees per second — motion too slow to register frame to frame, so the only
thing a player's eye could actually catch was the shader's own surface tumble, which reads exactly
like "spinning in place" when nothing else is visibly changing. Second, the real bug underneath the
slowness: `startDirection` and `endDirection` were two *independent* Marsaglia draws, each an
unbiased point on the sphere — unbiased individually, but nothing about drawing two of them
separately guarantees they land far apart. On an unlucky cycle the "path" could be a few degrees
long regardless of how the duration was tuned. Fixed by rebuilding `endDirection` as
`startDirection` rotated by a **guaranteed** 70-140° sweep about a real perpendicular axis
(`SkyRotation.rotate`, the exact same Rodrigues'-formula function the asteroid's own axial spin
already uses — rule 46 again: one law, not a second one invented for this) rather than a second
independent point, combined with cutting `DURATION_TICKS` to 100 (five seconds) so the now-real
sweep actually reads as fast, dramatic motion — a close flyby, not a drift. `PASSING_BODY_SIZE`
bumped from 8 to 10 alongside it, since five seconds gives a player far less time to spot it than
the original thirty did. The weak "not literally the same point" test was replaced with
`startAndEndDirectionsAreNeverCloserThanTheGuaranteedMinimumSweep`, which holds the 70-140°
guarantee directly across 200 cycles — a single-cycle check would not have caught the original bug
either, since most cycles' random pairs were never actually the problem, only the unlucky ones.

**Second follow-up, two more real reports at once: "слишком больше и некрасивое, нужно уменьшить
размер раза в 5, и сделать ещё быстреё"** (too big and ugly, about five times smaller, even faster)
**— and, from testing the debug trigger repeatedly, "несколько раз ввёл команду... спавнился всегда
на одном и том-же месте, и лучше сделать что-бы спавнился за горизонтом либо за пределами вижна
игрока и влетал в вижн игрока"** (entered the command several times, it always spawned in the same
place; better to spawn beyond the horizon or outside the player's view and fly in). Three separate,
real fixes:

- `PASSING_BODY_SIZE` cut from 10 to 2 and `DURATION_TICKS` from 100 to 40 (two real seconds) — a
  close flyby is a small, fast point of light, not a disc anyone gets a long calm look at.
- **A genuine bug, not a tuning knob:** `cycleForEventStart`'s own fallback computed
  `floorDiv(eventStart, PERIOD_TICKS)` for a start tick that matched no real scheduled cycle —
  exactly the debug trigger's own case, since `/astronima sky passing now` records the raw tick it
  ran on. Every trigger fired within the same ~50000-tick window (an entire ordinary test session,
  easily) floored to the identical cycle number and therefore the identical path — precisely
  "always spawned in the same place." Fixed by falling back to the raw `eventStart` tick itself as
  the hash input instead of a coarse bucket, so every distinct trigger gets its own distinct path. A
  regression test, `cycleForEventStartGivesEveryForcedTriggerItsOwnDistinctPath`, holds three
  triggers fired close together to three different results directly.
- **The horizon request, honoured honestly rather than half-built:** `startDirection`/
  `endDirection` no longer sample the full sphere (which could place a pass directly overhead or
  even below the ground) — both now draw from a low band within `MAX_ELEVATION_DEGREES = 25°` of
  the horizon, with `endDirection` a guaranteed `[70°, 140°]` *azimuth* step from `startDirection`
  at the same elevation, rather than a great-circle rotation about an arbitrary axis. A real close
  flyby is seen rising and setting near the horizon, not popping into existence at the zenith, and
  staying in that band makes a pass far more likely to cross an ordinary player's own eye-line. What
  this deliberately does **not** do is spawn relative to the player's own live camera direction —
  doing that would make the passing body the one event in this entire file whose real, in-world
  occurrence depends on which way one specific player happens to be looking at the moment it fires,
  breaking design/sky.md §7's own "two players, same sky, same world time" test-plan requirement
  for every other player in the world. The horizon band is the honest middle ground: statistically
  much more likely to be near where a player is already looking, without being coupled to any one
  player's camera. `startAndEndDirectionsAreNeverCloserThanTheGuaranteedMinimumSweep` was updated to
  compute its own bound analytically from `MAX_ELEVATION_DEGREES` and `MIN_SWEEP_DEGREES` (the true
  great-circle angle between two same-elevation points a fixed azimuth apart reads slightly below
  the raw azimuth step once elevation is nonzero), rather than quietly going stale against the new
  geometry. Twelve tests total, all passing; gametest boot clean (135/135, unchanged).

**S5.5 — the comet, §3's "Calendar" row.** "продолжай" — the last of §3's four remaining rows built
this pass, and a genuinely different scale from the other five sky events: real content because
this row's own point is the days-to-weeks arc itself ("a slow event that makes the sky feel like a
place with time," the design's own words), not a quick spectacle. `CometSchedule` (`sim/sky`)
mirrors `FlareSchedule`'s own ramp/hold/decay shape exactly, just at real-calendar scale —
`RAMP_TICKS = 48000` (two real days growing toward peak as it nears the Sun), `HOLD_TICKS = 96000`
(four days near peak), `DECAY_TICKS = 192000` (eight days fading, slower than it brightened, since
real comets' outgassing tails off more gradually than it ramps up), `PERIOD_TICKS = 1500000`
(roughly every 62 real days) — rarer than any of the four faster events, matching how a naked-eye
comet is itself a comparatively rare treat. The marker's own sky position uses full-sphere Marsaglia
placement rather than `PassingBodySchedule`'s horizon band: unlike a two-second pass, a multi-day
apparition wheels past every player's own view repeatedly as the asteroid's own spin turns (many
dozens of times over one apparition), so there is no risk of an unlucky placement staying hidden.

**The one detail the design calls out by name: "the tail... pointing away from the sun (not
trailing behind it — the detail almost everyone gets wrong)."** Built exactly that way here, and
verified — **but note before reading on that the fourth round below deliberately reverses it, on the
owner's explicit call after seeing it in play; that round records the trade in full.** This comet
also does not move across the sky at all in this first cut, a named simplification the third round
below removes as the wrong call. Either way the tail's own orientation is computed every frame from
the Sun's real current position rather than baked in as a fixed prop. `AsteroidSkyRenderer#
drawComet` converts the comet's own fixed sky-space direction into the Sun's own "current" reference
frame via `SkyRotation#currentDirection` (the identical maths the renderer's GPU-side skyRotation
already performs, proven equivalent by `SkyRotationTest`, reused here on the CPU so both directions
share one consistent frame), projects the Sun's direction into the comet's own local billboard
plane, and negates it — the real away-from-Sun direction — then converts that into the exact local
axes `astronima_comet.fsh`'s own `localPos` uses (worked out by hand against `addFacingTexQuad`'s
own vertex/UV table, not guessed: `localPos.x` is the quad's own "up," `localPos.y` is its own
"right" negated). The shader itself draws a coma (a soft glow near the centre) plus a tail masked
strictly to the anti-sunward half-space via that angle, lengthening with the schedule's own growth
value the way a real tail lengthens approaching perihelion and shrinks receding from it. Colour is
real content too: a Swan-band (C2) blue-green coma shifting toward the bluer CO+ ion colour out
along the tail, the same fluorescence that gives real comets their characteristic colour.

**The debug-command rule, at a scale the other four events didn't need to think about:** nobody
tests a mechanic by watching it for a real fortnight. `/astronima sky comet now`
(`SkyEventOverride#triggerCometNow`) does not run out the real 336000-tick schedule at all — it
plays back the identical ramp/hold/decay *shape* compressed into a fixed
`PREVIEW_DURATION_TICKS = 400` (twenty real seconds), the same reasoning the occultation's own debug
preview sweep already established for a different event, and `... comet clear` cancels it early.
`reportSky` prints whichever is true: `PREVIEW growth 0.34 (136/400 ticks in)` mid-preview, `ACTIVE
growth ...` for a genuine in-progress apparition, or `next in n ticks`.

`CometScheduleTest`, sixteen tests at this point (nineteen after the third round below adds its own
motion guards): the same determinism/zero-outside-window/ramp-hold-decay-shape/never-overlap/
roughly-expected-count/next-lookup/cycle-round-trip shape `FlareScheduleTest` and the other
schedules already established, plus the same `cycleForEventStart`-forced-trigger regression test
`PassingBodyScheduleTest` gained this session, plus direction unit-length/variance checks, plus
a dedicated shape check for `previewGrowthForElapsed`'s own compressed curve. Compiles clean,
gametest boot clean (135/135, unchanged — this event, like the passing body, has no block state of
its own to gate). Five of §3's seven rows are now built (flare, occultation, impact flash, passing
body, comet); supernova (needs `ObservationTarget`/spectrograph integration, a spectrum that changes
over time) and the Rift (S6, gated behind the magic tier's own design) remain named and deferred.

**Follow-up, from real `runClient` testing: "хвост отрезается маской"** (the tail gets cut off by a
mask) — correct, and a real numeric mistake rather than a taste question. `localPos` only ever
reaches `astronima_comet.fsh`'s own `discard` boundary at `d = 1.0`, but `tailLength` ranged up to
`6.0` in those same local units — `exp(-along/tailLength)` at the very edge of the visible disc was
still 51-85% of full brightness depending on growth, so the hard discard cut a still-bright tail off
in a visible circular arc rather than fading it to nothing first. Fixed by shrinking `tailLength` to
`mix(0.05, 0.24, growth)`, tuned so the exponential has decayed to a fraction of a percent well
before `along` can reach `1.0`, plus an independent `smoothstep(1.0, 0.85, d)` edge fade multiplied
into the whole glow as a second, cheap safety margin against the identical failure mode recurring
from some future tuning change. `CometScheduleTest` needed no change — this was purely a GLSL
numeric-range mistake, invisible to any test this mod can currently write (design/sky.md §6's own
named gap: no automated check can see a shader's own rendered output).

**Third round, and the "named simplification" above turned out to be the wrong call:** "комета
постоянно на месте стоит не двигается... хочу что-бы комета летела с крутым трейлом" (the comet
just stands there and doesn't move; I want it to fly, with a cool trail). The stationary comet was
deliberate and documented — and still wrong, for a reason worth writing down: **a comet's proper
motion is real content, not decoration.** Comets genuinely travel against the background stars over
an apparition; that motion is how they were discovered and tracked for centuries. Worse, leaving it
out quietly hid this row's own headline detail. With nothing moving on screen there is no visible
"direction of travel" at all, so a viewer had no way to *see* that the tail is anti-sunward rather
than trailing — the very thing §3 calls "the detail almost everyone gets wrong." The simplification
was removed rather than defended.

- **Real travel:** `startDirection`/`endDirection`/`directionAtProgress` give every apparition a
  guaranteed 40-90° arc across the sky (Rodrigues' formula about a real perpendicular axis, the
  same `SkyRotation.rotate` construction `PassingBodySchedule` already uses — rule 46). The
  renderer walks it by fraction-of-its-own-apparition, so the *same* path plays at two speeds: a
  real apparition drifts across it over its real two weeks, and the debug preview flies the whole
  arc in twenty seconds. One path, two playback rates, not two behaviours.
- **Two real tails, which is what the motion buys.** Real comets have two, pointing in genuinely
  different directions, and now that the comet moves both are legible: the **ion tail** (narrow,
  straight, CO+ blue) stays locked *exactly* anti-sunward because the solar wind sweeps ionised gas
  radially outward regardless of the comet's own travel; the **dust tail** (broader, warmer —
  sunlight scattered off grains — and visibly curved) lags toward the trailing side, because dust
  grains have real inertia and keep their own orbital motion after release. The renderer computes
  both angles from the Sun's real position and the comet's own real velocity along its arc, so
  their separation is a genuine geometric consequence rather than an artistic offset. The dust
  tail's lag fraction is the one invented number, chosen for readable separation.
- **The fourth uniform channel, verified not guessed.** Three floats of `ModelOffset` were already
  spoken for (time, ion angle, growth) and the dust tail needed a fourth. Reading the real
  `dynamictransforms.glsl` (rule 2) shows `mat4 TextureMat` sits in the *same* uniform block every
  sky shader already imports, and every sky draw call writes it as an identity matrix that nothing
  reads — free capacity of exactly the kind `ModelOffset` itself already is. `drawRadialQuad` gained
  an overload that passes one; every existing caller keeps the old signature untouched.
- **Guarded, and mutation-verified.** `CometScheduleTest` grew to nineteen tests, three of them
  about motion specifically: every apparition travels its guaranteed 40-90° (checked across 200
  cycles), the path's endpoints match `startDirection`/`endDirection`, and — the one that actually
  encodes the bug — `theCometIsActuallyMovingAtEveryPointOfItsApparition` walks the whole path in
  steps and fails if *any* stretch is stationary, not merely if the endpoints differ. Pinning
  `directionAtProgress` back to a constant (the exact shape of the shipped bug) turns two of them
  red; restored, all nineteen pass, gametest 135/135.

**Fourth round — and this one is a deliberate, recorded departure from real physics, not a fix.**
With the comet finally moving, the anti-sunward tail was reported as reading wrong: "кажется буд-то
комета летит задом наперёд" (it looks like the comet is flying backwards), and, in a second
example, that with the Sun below and the tail therefore pointing up, the picture implied downward
travel while the comet actually moved left.

**Both observations describe correct behaviour, and it was checked rather than assumed before
answering.** A standalone probe replicated `addFacingTexQuad`'s real vertex/UV table and mapped a
tail fragment back to world space by plain bilinear interpolation — deliberately *not* reusing the
renderer's own "localPos.x is up, localPos.y is -right" derivation, since that derivation was the
thing under test and a probe reusing it would cancel its own error out. Across seven sun/comet
geometries the drawn tail fragment landed farther from the Sun than the head every time: the
anti-sunward geometry was genuinely right. The eye simply reads any trail as a wake, and a comet's
tail is not one — the solar wind blows it radially away from the Sun regardless of travel, so a real
comet's tail genuinely runs *ahead* of the nucleus on the outbound leg of its orbit.

Told that plainly, the call was made anyway: *"нужно что-бы трейл смотрел от стороны движения а не
солнца."* That is the owner's call on a VFX-tier object and it stands — but per this mod's own
standard (`feedback-magic-can-invent-physics`: real-science rigour governs the core sim, invented
physics in the VFX tier is permitted **and labelled**), it is recorded rather than buried:

- `AsteroidSkyRenderer.TAIL_ANCHOR_MOTION` is a single named constant — `0.0` is the real
  anti-sunward sweep, `1.0` trails the tail behind the direction of motion. It ships at `1.0`.
  Dropping it to `0.0` restores the real geometry with no other change anywhere in the codebase.
- The constant's own comment, and the shader's header, both state which parts are real (the two-tail
  structure, the CO+ blue / C2 Swan-band green / reflected-sunlight-off-dust colours, the tails
  growing toward peak) and which is invented (where they point), so no future reader mistakes this
  for physics.
- **The Sun is not discarded from the picture:** it still sets the dust tail's own fan — which side
  it leans off the main tail and how far — smoothly through zero as the Sun crosses the tail axis,
  so it never snaps. Where the Sun is stays legible even though the main tail no longer follows it.
- Re-probed after the change: across the same seven geometries the drawn tail fragment now sits
  behind the direction of travel every time. Tests unchanged (this is a renderer-side aiming
  decision, not schedule behaviour); gametest 135/135.

**§3's own "the detail almost everyone gets wrong" line is therefore now a documented exception in
this mod rather than a claim it fulfils** — worth stating outright, because leaving that row reading
as satisfied would make this document lie about its own build.

**S5.6 — the supernova, §3's "Spectroscopy content" row, and the first sky event that actually
touches the spectrograph.** "продолжай" — the second-to-last row, and the design's own reason it
exists is explicit: "its spectrum changes over time, so the instrument has something to say that a
static target never could." Every other named target (`ObservationTarget`) is a fixed enum entry —
the Sun, Orion Nebula, Pleiades — because every one of them really is fixed and permanent. A
supernova cannot honestly get one of those without lying about what it is, so this event splits
across the two packages that already own each half of the question: `sim/sky/SupernovaSchedule`
(new, mirrors `CometSchedule`'s own ramp/hold/decay-for-brightness shape) owns *when* one is
visible and *how bright*; `sim/magic/SupernovaSpectrum` (new) owns *what the instrument reads*
while it is, keyed directly to `SupernovaSchedule`'s own `RAMP_TICKS`/`HOLD_TICKS`/`DECAY_TICKS` so
the two curves can never drift out of step with each other.

**Real content, all three phases of a Type II-P core-collapse supernova, reusing this mod's own
existing `SpectralLine` catalogue rather than inventing new lines for the occasion:** a five-day
rise to an extremely hot (50000 K), nearly featureless shock-breakout continuum with no lines at
all; a sixty-day plateau where the photosphere has cooled to a real recombination temperature
(6000 K) and the real diagnostic lines of this phase emerge (`H_ALPHA`, `HELIUM_I`, the calcium
H&K doublet); then a hundred-and-twenty-day nebular decline (cooling further, to 4500 K) where the
ejecta has thinned enough for the exact same forbidden `FORBIDDEN_OIII` line this mod's planetary
and emission nebulae already model to appear — a real nebular-phase signature, and a genuinely
pleasing reuse rather than a coincidence: this mod already had the one line real supernova remnants
actually show at this stage, built for an unrelated reason. Scaled to real day counts throughout
(`PERIOD_TICKS = 12000000`, roughly every 500 real days — the rarest event in this entire file by a
wide margin, matching how rare a naked-eye supernova genuinely is in reality).

**Colour is not chosen anywhere — it is read.** `AsteroidSkyRenderer#drawSupernova` computes
`BlackBody.rgb(SupernovaSpectrum.temperatureKAt(elapsed))` on the CPU and hands it straight to the
draw call as the quad's own tint; the fragment shader (`astronima_supernova.fsh`, deliberately
simple — a twinkling point, additive like the Sun's own halo, no directional geometry and therefore
none of the comet's own clipping risk) does no colour math of its own at all. `/astronima magic
spectrum supernova` reads the identical `temperatureKAt`/`linesAt` curve through `Spectrum.capture`
exactly as every fixed `ObservationTarget` already is — meaning the colour on screen and the colour
the instrument reports are one real number computed once, not two independently tuned ones that
could quietly disagree. `targetArgument`'s own suggestion list now includes `supernova` alongside
the real enum entries, and `reportSpectrum` intercepts that one string before `parseTarget` would
otherwise reject it as unknown.

**The debug-command rule, at the largest scale this mod has needed yet:** the real schedule runs
over six real months — further from realistic to sit and watch than even the comet's own real
fortnight. `/astronima sky supernova now` (`SkyEventOverride#triggerSupernovaNow`) does not run the
real schedule at all; it plays back the identical rise/plateau/decline shape compressed into
`PREVIEW_DURATION_TICKS = 400` (twenty real seconds), the exact mechanism `CometSchedule`'s own
preview already established for the same reason, extended here rather than reinvented.
`... supernova clear` cancels it early; `reportSky` prints `PREVIEW`/`ACTIVE growth ...` or `next in
n ticks` exactly like the comet's own line does.

`SupernovaScheduleTest` (sixteen tests, the same shape every schedule in this file now shares) and
`SupernovaSpectrumTest` (nine tests: the temperature starts at the real breakout value, reaches the
plateau value by the end of the ramp and the nebular value by the end of the hold, never rises
across the whole event; no lines during the hot breakout; the plateau lines appear the instant the
ramp ends and not before; the forbidden line appears the instant the nebular phase begins and not
before; the nebular phase keeps the plateau lines too, not replaces them). Compiles clean, gametest
boot clean (135/135, unchanged). Six of §3's seven rows are now built; only the Rift (S6, gated
behind the magic tier's own design) remains.

---

**Several rounds of `runClient` feedback already folded in.** First: stars read as literal
squares (shrunk from a first draft's over-large flat quads, matching vanilla's own — also flat,
unsoftened — size instead), and a star could paint directly over the sun, because neither
`RenderPipelines.STARS` nor `CELESTIAL` declares a `DepthStencilState` — nothing in the sky pass
depth-tests against anything else in it, only draw order decides. Fixed by computing the sun's
own real direction (`RotY(-90°)` then `RotX(sunAngle)`, replicated from `SkyRenderer.renderSun`
line for line, not approximated) and redrawing an opaque disc there, last. Second: that disc
itself was reported back as "a white square" — a flat `ColorModulator`-tinted quad has no reason
to read as round once its screen-space foreshortening is anything but face-on. Replaced with a
second custom shader pair (`astronima_sun_core`/`astronima_sun_halo`, sharing one `.vsh`): an
opaque core with a true per-fragment radial gradient (round by construction, in local UV space,
regardless of projection) plus an additive halo outside it — the same corona+core, opaque core
guarantees occlusion / additive halo is genuine bloom pattern `vfx-craft.md` already proved out
on the retort, reapplied here.

Third round, after the user's explicit permission to prioritise dramatic detail over strict
accuracy for VFX-tier content (`feedback-magic-can-invent-physics`): sunspots, a second
granulation octave, and a noise-modulated jagged disc edge (prominence-like bulges) added to the
core; two-scale corona streamers added to the halo; the galaxy band rewritten with a proper
multi-octave `fbm` (was two flat samples), a second dust-lane field, a teal accent colour
alongside magenta, and two sparkle layers. **The edge-bulge geometry shipped broken on the first
pass of this round**: the fragment shader divided `localPos` by the margin constant when it
needed to multiply — dividing shrank the reachable coordinate range until the discard test almost
never fired, painting nearly the entire (deliberately oversized) quad solid, screenshotted back
as a plain square filling most of the screen. Fixed by multiplying instead (pushing the true
disc's own radius inward, away from the quad's flat edge, which is what actually gives the bulge
noise room). A `SkyRotation`-free bug, caught only by the user's screenshot — this file's `runGameTestServer`
gate cannot see a GLSL geometry mistake at all, which is exactly §6's known gap.

Fourth round: the vortex looked "frozen and just spinning" — correct diagnosis; a pure angular
rotation resamples the same static noise field from a turning viewpoint, so nothing about the
pattern's own shape ever changes. Fixed by adding a `drift` term (a straight translation through
the noise field over time, independent of the rotation) to the core's granulation and rays and
the halo's streamers, smuggled in via the otherwise-unused `ModelOffset.x` uniform slot (verified
against the real `dynamictransforms.glsl`, not guessed) rather than a new uniform block. The
galaxy band also gained a per-azimuth width-modulation term (the user's own "hose being pinched
and bulging" image) on top of a fatter overall baseline.

---

## 0. Reading the references

Ten images: a face-on spiral galaxy; a purple/blue nebula field with a dense starfield; circular
star trails; the Milky Way band over mountains; the Pleiades with blue reflection nebulosity; a
purple energy vortex over a landscape; two black holes with lensed accretion disks; the Helix
Nebula; a saturated multi-planet scene.

Four properties recur, and they are the actual brief:

1. **Colour.** Deep purple, magenta, indigo, with warm accents. Vanilla's night sky is grey dots
   on near-black. Every reference is *saturated*.
2. **Structure, not noise.** Bands, spirals, rings, dust lanes. Nothing in the references is a
   uniform scatter — which is exactly what vanilla's starfield is.
3. **Scale contrast.** A handful of brilliant stars among thousands of faint ones; one dominant
   object among many small. The same failure mode `vfx-craft.md` §0 diagnosed, at sky scale.
4. **Motion.** The star-trail image is the odd one out and the most informative: it says the sky
   should visibly **turn**.

**And the unlock: eight of the ten are real astronomy.** Galaxies, nebulae, the Milky Way band,
the Pleiades, the Helix Nebula, black holes with lensed disks — all real, all photographed. Only
the purple vortex and the multi-planet collage are invented. So the spectacular version and the
honest version are very nearly the same picture, and this document can chase the references
without spending a single point of the mod's credibility.

---

## 1. The governing idea

> **The sky is the largest instrument in the mod.**

Half the screen, all the time, and on an airless body it is *unobstructed*. Three consequences
that make it more than wallpaper:

- **The physics of no atmosphere is already dramatic.** Stars at noon. A sky that is black at
  midday. No sunrise gradient — the terminator is a hard line, day cuts to night. None of that is
  stylisation; all of it is what an airless body looks like, and none of it looks like Minecraft.
- **The mod already has a spectrograph and an `ObservationTarget` enum starving for targets.**
  `astra-incognita.md` §8 admits only the Sun is currently reachable. A sky full of *real,
  named, correctly-placed* objects feeds that system directly: the sky stops being a backdrop and
  becomes content you point an instrument at.
- **The existing dimension JSON is already half-configured for this.**
  `dimension_type/asteroid.json` already sets `sky_color` `#000000`, `fog_color` `#000000`,
  `sunrise_sunset_color` fully transparent, `star_brightness: 1.0`, `ambient_light: 0.0`. Somebody
  already made the correct calls. This document builds the picture those settings are asking for.

**Star colour comes from `BlackBody.rgb`** — the same class already colouring the solar retort.
A star is a black body; using one function for a glowing vessel and for a hundred thousand suns
is the mod's whole thesis in one line of reuse (rule 20, and rule 46's concern answered by
construction).

---

## 2. The fixed sky

Layers, far to near. Every one carries something.

| # | Layer | What it draws | What it reads / means |
|---|---|---|---|
| **L0** | **Void** | true black | no atmosphere. Already configured |
| **L1** | **Galactic band** | the Milky Way as a *structured band* across the sky — bright core region, dust lanes cutting it, falling off to the poles. Procedural GLSL noise, deep indigo→magenta→warm core | our position inside a galaxy. Fixed relative to the stars, so it wheels with them |
| **L2** | **Nebulosity** | broad, soft, coloured clouds concentrated along the band (references #2, #5) | interstellar medium. Density varies — structure, not a uniform wash (§0 property 2) |
| **L3** | **Starfield** | many thousands of stars, **magnitude-distributed** (a few brilliant, most faint) and **colour from `BlackBody.rgb` of each star's temperature** | real stellar physics. Scale contrast is the point: the brightest must be *much* brighter than the median (§0 property 3) |
| **L4** | **Named deep-sky objects** | a small set of real objects at real positions — Pleiades, Orion Nebula, Helix, Andromeda (references #1, #5, #9) | **spectroscopy targets.** Each one is an `ObservationTarget` with a real spectrum |
| **L5** | **The Sun** | a small, fierce disc with a corona — additive, blown out to white at the centre, colour surviving at the rim (`vfx-craft.md` §2.2's rule) | angular size from real distance; brightness drives the solar retort. **Small** — the belt is far out |
| **L6** | **Rotation** | the whole sky wheels about a tilted pole (reference #3) | the asteroid's own spin. `SkyRenderState.starAngle` already exists and is independent of `sunAngle` |

**Rotation deserves emphasis.** The asteroid's spin axis is not aligned to anything convenient —
asteroids tumble. A sky that wheels around a tilted pole, with the sun crossing on a different
axis, is instantly and permanently *not Minecraft*, and it costs one angle.

---

## 3. Events

The explicit ask. Each is listed with what it means, because "purely visual" still has to be
*informative* to survive presentation.md §1 — and predictable astronomy is information: it tells
the player this world has a real calendar, which is why the events must be **periodic and
learnable**, never random noise.

| Event | What is seen | Weight |
|---|---|---|
| **Solar flare / CME** | the sun brightens and throws a visible asymmetric arc; minutes later, radiation | **Gameplay-critical.** The sky becomes the warning instrument — see the flare, get inside. Rule 7 embodied: the hazard ships with its instrument, and here the instrument *is* the sky. The best idea in this document |
| **Occultation / transit** | another body crosses the sun; brief, sharp partial darkness | **Mechanical.** The solar retort's `sunlight()` genuinely drops. A sky event that changes a machine, predictable if you watch |
| **Impact flashes** | *no meteor streaks* — there is no air to burn them. Instead: pinpoint flashes on the surface and slow regolith plumes at the horizon | **The inversion that sells the setting.** Every player expects shooting stars; getting impact flashes instead teaches vacuum in one look |
| **Comet** | appears over days, grows a tail **pointing away from the sun** (not trailing behind it — the detail almost everyone gets wrong), fades over weeks | Calendar. A slow event that makes the sky feel like a place with time |
| **Supernova** | a new star appears where there was none, brightens over days, fades over weeks | **Spectroscopy content:** its spectrum *changes over time*, so the instrument has something to say that a static target never could |
| **Passing body** | a companion asteroid drifts across, visibly tumbling | Belt density; scale |
| **The Rift** | reference #6 — a structured tear in the sky | **Magic tier only** (`astra-incognita.md`). Gated, tied to that tier's own phenomenon, never free-floating. Must earn its place; if it cannot be attached to something real there, it does not ship |

**Black holes (references #7, #8)** are deliberately *not* in the fixed sky: a lensed accretion
disc visible from the belt would mean one is close, which the setting does not support. Two
honest homes for the image: a **distant, small, correctly-faint** compact object as a hard
spectroscopy target, or magic-tier content. Not a decorative backdrop.

---

## 4. Technique — verified against 1.26 sources (rule 2)

| Fact | Where | Consequence |
|---|---|---|
| `RenderPipeline` shader paths are `Identifier` (`withLocation(Identifier)`, `vertexShader`, `fragmentShader` all `Identifier`) | `com.mojang.blaze3d.pipeline.RenderPipeline` | **A mod can ship its own GLSL under its own namespace.** This is our own shader, in the jar, working for every player — not a shaderpack dependency |
| `RegisterRenderPipelinesEvent` | NeoForge client event | how we register it |
| Vanilla's sky shader is **12 lines**, with `#moj_import <minecraft:fog.glsl>` / `projection.glsl` helpers | `assets/minecraft/shaders/core/sky.{vsh,fsh}` | the bar for entry is far lower than "write a renderer". Nebula noise is a fragment shader over a dome |
| `SkyRenderState` exposes `starAngle` **separately** from `sunAngle`, plus `starBrightness`, `skyColor` | `client/renderer/state/level/SkyRenderState` | L6 rotation is already plumbed |
| `DimensionType.Skybox` is only `NONE` / `OVERWORLD` / `END` | `world/level/dimension/DimensionType` | **there is no data-driven custom skybox.** Custom sky needs code — see the S0 spike below |
| `RenderPipelines.STARS` (`core/stars`, `POSITION`, `OVERLAY` blend), `CELESTIAL` (`position_tex`, `OVERLAY`), `END_SKY` (`position_tex_color`, TRANSLUCENT) | `RenderPipelines` | working reference implementations for point stars, celestial quads, and a tiled sky |
| `BlendFunction.ADDITIVE`, `RenderTypes.energySwirl(tex, uOff, vOff)` (additive + emissive + scrolling UV) | see `vfx-craft.md` §1 | the sun's corona, flares, and the rift reuse the VFX plan's toolkit — one grammar across the mod, not two |

**Shaderpacks (Iris/OptiFine) are never a dependency.** They replace the render pipeline
wholesale, and mod-registered custom pipelines are exactly the category that breaks under them —
requiring one would make this *less* reliable, hand our verified `BlackBody` colours to someone
else's tonemapper, and gut the audience. Ship our own GLSL; be compatible where we can; require
nothing.

---

## 5. Staging

**S0 — Spike: how do we draw at all?** (must come first, everything depends on it)
Determine whether NeoForge 1.26 exposes a sky/level-render-stage event, or whether this needs a
mixin on `SkyRenderer`/`LevelRenderer`. The project already ships mixins (`astronima.mixins.json`)
so the mixin route is the proven fallback. Deliverable: a solid magenta dome drawn over the
asteroid dimension only. Ugly on purpose — it proves the hook, the dimension gating, and that we
have not broken vanilla worlds. **Nothing else starts until this is on screen.**

**S1 — Starfield with real physics.** L3. Procedural generation with a realistic magnitude
distribution, colour from `BlackBody.rgb` of each star's temperature. Minecraft-free generator,
unit-tested (distribution shape, colour range, determinism from seed). This alone, with the
existing black sky, will already look unlike Minecraft.

**S2 — Galactic band and nebulosity.** L1+L2, our first real GLSL: domain-warped noise over the
sky dome, band-concentrated, palette from the references. The largest single visual jump.

**S3 — Sun and rotation.** L5+L6. Small fierce disc, additive corona, tilted spin axis.

**S4 — Named objects.** L4, wired to `ObservationTarget` so the spectrograph can actually read
them. This is where the sky becomes content rather than scenery.

**S5 — Events.** Flare first (it carries the most), then occultation, then impact flashes.
A Minecraft-free scheduler decides *when* — periodic and learnable, seeded, not random.
✅ **Done: six of §3's seven rows built** (flare, occultation, impact flash, passing body, comet,
supernova) — see §S5.1–§S5.6's own build narrative above for each.

**S6 — The Rift.** Only if §3's gating question is answered — and, checked directly against
`astra-incognita.md` rather than assumed, **it is not, and cannot honestly be yet.** That document's
own §3's row for the Rift is explicit: *"Gated, tied to that tier's own phenomenon, never
free-floating. Must earn its place; if it cannot be attached to something real there, it does not
ship."* The magic tier's own real phenomena that a "structured tear in the sky" could honestly
attach to — the cavity/collapse (phase A4, unbuilt), burned ground at full scale (phase A7,
unbuilt) — do not exist yet; the tier itself is only at A1 (spectrograph, ◐ minimal) and A2
(coherence survey, ◐ started) per that document's own §11.1 progress record. Building a Rift now
would be exactly the mistake `astra-incognita.md`'s own §1 demolished the previous magic branch
for: world content invented because it looks good, with no real referent underneath it (that
demolition record's own item 7, the altar's "physics is arithmetic with no referent," is the same
failure shape). **This sky effort is therefore complete for everything currently buildable** — S6
stays blocked, not merely unstarted, until the magic tier itself reaches a phase with a real
phenomenon underneath it, which is a separate, multi-session effort of its own scope entirely.

**S7 — The sky at rest.** Everything above is about *what is in* the sky. S7 is about what the sky
does when nothing is happening — the layer this document never planned, reported in play as
*"на скайбоксе тоже маловато анимаций, буквально анимка есть только у солнца и у одного небесного
тела у остальных ничего нету"*. See §5.7 below for the diagnosis and the staged fix; it is
independent of every other S and can ship on its own.

---

## 5.7 — S7: the sky at rest, and why raising a drift rate already failed once

### 5.7.1 The measurement first, because the complaint is not literally true

Every named object already animates. Read directly out of the shaders rather than recalled:

| Layer / object | Motion it has today | Reads as alive? |
|---|---|---|
| **L1 galactic band** (`astronima_galaxy.fsh`) | **none — the shader takes no time uniform at all** | No. It is the largest thing on screen and it is a still image |
| **L2 nebulosity** (same shader) | **none**, same reason | No |
| **L3 starfield** | vanilla's own; `RenderPipelines.STARS` is position-only, so nothing per-star is ours to move | Barely — only vanilla's near-pole shimmer |
| **L4 emission nebula** | drift `(0.14, 0.09)`, core pulse `0.8 + 0.2·sin(t·0.4)` | No — see §5.7.2 |
| **L4 reflection nebula** | drift `(0.10, 0.07)` + per-fleck twinkle | Barely |
| **L4 planetary nebula** | ring `−t·0.05` → **125 s per revolution** | No |
| **L4 galaxy** | drift `(0.015, 0.01)` → **~7 min per cycle** | No |
| **L5 Sun** | drift `(0.11, 0.07)`, spiral `t·0.035`, brightness breathing | **Yes** — this is the "только у солнца" |
| Comet (event) | ion tail `sin(… − t·3.0)`, ±28% | **Yes** — this is the "одного небесного тела" |
| Supernova (event) | `0.9 + 0.1·sin(t·5.0 …)` | Rarely on screen, and only ±10% |

So the report is precisely accurate about *what lands*, and the two that land are exactly the two
named. The question is why the other six do not.

### 5.7.2 The structural finding: a moving texture under a fixed edge is a still image

**The sixth round already raised the nebula's drift rate for this exact complaint** (§ the build
narrative above: *"the nebula's own drift rate was also raised — it was animating already, just too
slowly to notice"*). It did not fix it, and doing the same thing again harder will not either.

The reason: a nebula's **silhouette never changes.** `radialFalloff` is
`smoothstep(1.0, 0.15, d)` — a function of distance from centre alone, with no time term. Noise
drifts *underneath* a perfectly fixed circular edge. The eye locks onto the outline, sees an
unmoving shape, and reports "static" no matter how fast the interior churns. This is a structural
property, not a tuning one, and it is why this is S7 rather than a constant edit.

**The fix that actually addresses it:** perturb the falloff itself with low-frequency noise in time,
so the cloud's *edge* billows. One extra `fbm` sample and one added term per nebula shader. That
single change does more than every rate increase available.

### 5.7.3 What must NOT be touched, and why

**The Sun.** Its rates were deliberately cut to roughly a third, in the sixth round, on a direct
report that its vortex read as too fast. Speeding the sky up globally would undo a fix the user
personally asked for. The Sun is already the reference for "correct" here — everything else is being
brought *up to* it, not past it.

**The per-body distinct-signature rule.** The same round established that *"every body should have
both its own animation rate and its own distinct signature rather than sharing one look."* S7 keeps
that: the list below gives each object a different *kind* of motion, not one shared speed multiplier.

### 5.7.4 The staged fix

| Stage | Change | Kind | Real or invented |
|---|---|---|---|
| **S7a** | **Nebula silhouettes billow** — time-varying `fbm` term on `radialFalloff` in `astronima_nebula.fsh` and `astronima_reflection_nebula.fsh` | structural | Invented magnitude; real in kind — nebulae genuinely have irregular, evolving edges, just not on this timescale |
| **S7b** | **The band gets a time uniform**: very slow domain-warp drift in `astronima_galaxy.fsh`, plus faint independent shimmer in the nebulosity layer. Slowest thing in the sky — it is the backdrop, and it must not compete | new capability (the shader has no time input today) | Invented; the band is the one layer where "not a static texture" is the whole goal |
| **S7c** | **Planetary ring** `0.05 → 0.25` (≈25 s/revolution) | tuning | Real in kind (an expanding shell does turn); invented rate |
| **S7d** | **Galaxy** `(0.015, 0.01) → (0.05, 0.035)` **plus a differential shear**, so the disc's *shape* moves and not only its noise | tuning + structural | **Real mechanism** — differential rotation is the one true motion a disc galaxy has. Magnitude invented |
| **S7e** | **Supernova** amplitude `±10% → ±25%` | tuning | Real — a star that just exploded genuinely flickers hard |

S7a and S7b carry almost all of the perceived improvement; S7c–S7e are cheap and should ride along.

### 5.7.5 The rule this settles, so the next round does not relitigate it

Four of the shaders defend their slowness in their own comments with real astronomy — *"real nebulae
do not visibly churn on human timescales"*, *"structure does not visibly change on any human
timescale"*. **Both statements are true and both are the wrong standard for this layer.** This
project already decided that question: real-science rigour governs the sim; the VFX layer may invent
consistent pseudo-physics where real physics under-delivers visually. The sky is VFX. `Spectrum`,
`ObservationTarget` and everything the spectrograph reads are sim, and none of them are touched by
anything in S7.

Each affected comment is rewritten as part of the change, so the next person reading it is not
re-convinced by the argument this section overrules.

### 5.7.6 Test plan (rule 12)

**Unit-testable, and therefore tested.** Nothing in S7 is — it is entirely GLSL, which §6's own risk
table already records as *"the one artefact with no automated verification (no GPU on the test
classpath)"*. Stating that plainly is the honest answer, not a gap to paper over.

**What can still be guarded.** The shader files must compile and must declare the uniforms the Java
side writes. `astronima_galaxy.fsh` gaining a time uniform (S7b) means its pipeline in
`AstronimaSkyPipelines` must be given the matching `ModelOffset` write at the call site, exactly as
every other animated body already does — a mismatch there is silent (the shader reads zero and
freezes) and is precisely the failure this project keeps catching. A test asserting *every sky
pipeline that declares a time uniform has a caller writing a non-constant value into it* is real,
cheap, and catches the whole class.

**Deliberately `runClient`, with a stated method.** Whether it reads as alive. The method that has
worked every previous round: look at each body for **ten unbroken seconds** without moving the
camera. Anything that has not visibly changed in ten seconds has failed, whatever its rate constant
says. That threshold is the actual specification — the numbers in §5.7.4 are only a first pass at
meeting it (rule 41).

### 5.7.7 Mutation record

**S7a–S7e built.** `SkyShaderTimeUniformTest` guards the one part of this that is mechanically
checkable — that the band's shader actually receives a real time value, not whether any of it
looks right.

| Guard | Mutation | Result |
|---|---|---|
| `SkyShaderTimeUniformTest.galaxyBandCallSiteFeedsARealTimeValueNotAConstantZero` | Reverted `bandTransform`'s write to the original `new Vector3f()` (constant zero) | **red** — caught exactly the regression it exists for |
| Silhouette billows (S7a) | Remove the time term from `radialFalloff`, keeping the interior drift | Cannot be caught automatically — it is the ten-second look. Recorded here so the limitation is explicit rather than assumed covered |

**Not yet proven the way §2.3's telescope camera work was** — no `runClient` session has actually
looked at the sky for ten unbroken seconds per §5.7.6's own stated method. A 90-second boot with no
crash and no shader-related log line confirms the game does not fall over; it does not confirm any
of the five stages read as intended, and general Minecraft startup never even reaches the point of
compiling these fragment shaders (they compile lazily, on first use in the asteroid dimension) —
this pass got no further than the title screen.

---

## 6. Risks and fallbacks

| Risk | Fallback |
|---|---|
| No clean hook; mixin fights another mod's sky | Confined to our own dimension, which is the whole point of S0 landing first |
| Custom GLSL fails to compile on some drivers → black or pink sky | GLSL is the one artefact with **no automated verification** (no GPU on the test classpath — confirmed by searching headless-GLSL options this session). Mitigation: keep shaders short, `#moj_import` vanilla helpers, and make S0/S2 explicit `runClient` gates with screenshots. A broken sky is at least *instantly* obvious, unlike a subtly wrong blend |
| Thousands of star quads cost frames | Build once into a `GpuBuffer` as vanilla's `SkyRenderer` already does for its own stars — not per-frame geometry |
| Saturated nebulae make the world unreadable at night | Nebula brightness is a config value with a sane default; the references are long-exposure photographs and the eye sees less. Tune against `runClient`, not against the reference images |
| Shaderpack users see it wrong | Documented as unsupported-but-not-blocked. We never require one (§4) |

---

## 7. Test plan (rule 12 — enumerated before any of §5 is coded)

**Variants** — star magnitude distribution at seed N: brightest star, median, count above naked-eye
limit (must be stable and realistic, not uniform). `BlackBody.rgb` across the stellar temperature
range (must span red→white→blue, no clamping artefacts at the ends). Band density at the galactic
equator vs the pole (must fall off, must not be uniform). Sun angular size at the belt's distance.
Rotation angle wrapping across the 0→2π seam. Event scheduler: interval distribution over a long
simulated span (periodic and learnable, never two flares back to back), and determinism from a
seed. Occultation depth against `SolarRetortBlockEntity.sunlight()` (the machine must actually
dim).

**Player behaviours** — stands at noon and sees stars (the single clearest "not Earth" moment).
Watches a full rotation and sees the sky wheel about a tilted pole. Points the spectrograph at a
named object and gets a real spectrum. Sees a flare and gets inside before the radiation
(and: fails to, and learns why). Waits out an occultation and watches the retort's own gauge dip.
Enters a *vanilla* world and confirms its sky is completely untouched.

**World events** — dimension change mid-event. Reload/resource-pack reload with a shader loaded.
Rejoining mid-comet (the event must survive, being a function of world time rather than session
state). Two players seeing the same sky at the same world time.

**Expected outcome** — every sky layer's driving number is a real reading; events are functions of
world time and a seed, so two players and two sessions agree; vanilla dimensions are byte-identical
to before.

**Deliberately uncovered** — whether it *looks* good, and whether the shader compiles on every
driver. Both are `runClient` and the user's eyes, per rule 4. This document does not pretend a
test can check beauty; it checks that the numbers behind it are real and that nothing else broke.

---

## 8. Mutation record (rule 12's second half)

To be filled as each guard lands. Planned mutations, one per new pure function:

- Break the magnitude distribution to uniform → the distribution test must go red.
- Remove the galactic-latitude falloff → the band-density test must go red.
- Make the event scheduler return a constant interval → the "learnable but not degenerate" test
  must go red.
- Detach occultation from `sunlight()` → the retort-dims test must go red.

---

## 9. Out of scope

- **Requiring a shaderpack** — refused, with reasons, in §4.
- **True post-chain bloom** — named in `vfx-craft.md` §9; additive overdraw carries the look first.
- **A real star catalogue** (Hipparcos/Yale) giving learnable constellations — genuinely better
  than procedural, and a licensing/data question worth its own decision. Procedural-with-`BlackBody`
  ships first; the catalogue is a drop-in replacement for L3's position source afterwards.
- **Planets as visitable bodies.** Reference #10's multi-planet sky is a different mod.
