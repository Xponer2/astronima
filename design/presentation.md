# System Design — Presentation: interfaces, particles, sound, animation

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Rules 4, 9, 15, 23, 25, 27, 31 and 34–38 are all about what
> the player sees and every one of them was written after something shipped broken. This document
> is the standard they add up to.

Status: **design, written before code.** Cross-cutting; the magic tier
([astra-incognita.md](astra-incognita.md)) is its showcase and its hardest case.

---

## 0. Where we actually are

Stated plainly, because the plan should not pretend otherwise:

| | Reality |
|---|---|
| Registered sound events | **zero.** `assets/astronima/sounds.json` holds six entries, all of them `magic.*`, all aliases to vanilla (`entity.blaze.shoot`, `block.beacon.ambient`, `ambient.cave`…), and **no `DeferredRegister` registers any of them** — so not one can be played by its `astronima:` id. The magic code plays vanilla sounds directly. The whole file is dead, and it is the mod's entire sound infrastructure |
| Custom particle types | **zero.** Seven files call `addParticle`/`sendParticles` with vanilla types |
| Sound assets (`.ogg`) | **zero** |
| Machine animation | none. GeckoLib `5.5.2` is available and unused |
| What *is* good | the instrument layer: `Layout`, `MachineFrame`, `MachinePanel`, `HudLayout`, `WrappedText`, `ReadableBlockEntity`, the codex, the generated diagrams. Nine rules' worth of hard-won discipline, all of it about *numbers being drawn honestly* |

So: the mod has an excellent instrument tradition and no sensory layer at all. This document is
about growing the second without betraying the first.

---

## 1. The governing rule

> **An effect that is not a reading is decoration, and decoration in this mod is a lie.**

Every particle, every sound, every animation frame either **carries a value from the simulation**
or it does not ship. Not "is themed after" — carries. The leak sprays fast because the model says
the jet is fast. The wire glows orange because it is at 1 300 K. The crusher's jaw swings at its
actual cycle rate. The fringe contrast *is* `exp(−t/τ)`.

Three reasons this is not merely a nice principle here:

1. **It is the mod's entire pitch.** A mod that models Hagen–Poiseuille flow and then draws a
   generic sparkle over the pipe has told the player that the sparkle means nothing, and by
   extension that the gauges might not either.
2. **It makes the effect testable.** A derived effect has a number behind it, and a number can be
   held against the model (rules 25, 46). An art-directed animation cannot.
3. **It is free content.** The simulation already computes flow rate, temperature, dose, dB,
   partial pressures and work rate. Every one of those is a visual or an audible for the cost of
   the mapping — and the mapping is what turns a wall of gauges into a room you can *feel*.

The corollary, which is the part that gets forgotten: **the mapping is a claim and gets a test.**
"Orange means about 1 300 K" is checkable arithmetic; if it is not checked, it drifts, and a player
who learned to read the colour is being lied to slowly.

---

## 2. Interfaces

The panel kit exists. What it lacks is a stated aesthetic, so each new screen invents one.

**Superseded, 2026 — the register is a monochrome CRT terminal, not brushed metal.** This
section originally called for analog field instrumentation (below, struck through rather than
deleted — the reasoning was real, just outvoted). The LDLib2 rework shipped that look on every
machine screen and the suit HUD alike, and it was reported back directly as reading like generic,
gradient-shaded "ии слоп" whatever the register — offered a choice between retro CRT terminal,
analog instruments, and a modern glass-cockpit MFD, the answer was the terminal: a green phosphor
tube on black glass, square plastic bezel, scanlines, one hue lit or dim rather than shaded. See
`Instruments`/`MachineFrame`/`HudPaint#scanlines`/`HudScale` (`client/hud`) for the actual palette
and drawing primitives. The behaviours in the table below (needle inertia, peak-hold, warning-lamp
warm-up, band colour, legends) are unchanged by this — they are about what an instrument *does*,
not what material its face is made of, and apply exactly the same to a CRT readout.

<s>**The register is field instrumentation, not sci-fi.** Brushed and painted metal, engraved
scales, screwed-down bezels, legends stencilled rather than typeset. Glass with a highlight on it.
Things look *used*: the mod's premise is a wreck and a fifty-year-old abandoned colony, and Apex's
panels should look a generation older than Helios-7's — a readable visual timeline the player can
date equipment by.</s>

| Element | Behaviour, and the reading behind it |
|---|---|
| **Needle gauge** | The needle has inertia and overshoots. Not a flourish: the swing *is* a rate-of-change readout, and a needle that slams and quivers tells you the process is unstable before the number does. Damping constant is a declared, tested value, not an art choice |
| **Bar with peak-hold** | A thin marker left at the maximum since you last looked. Answers "did it spike while I was away", which is a real question in a mod where things fail while you are elsewhere |
| **Warning lamp** | Filament warm-up and decay, ~150 ms. An instantly-toggling lamp reads as a UI element; a lamp that *comes up* reads as a thing |
| **Band colour** | Carries the verdict; the number is secondary (§0.5.0). **Never colour alone** — every band also changes shape or adds a mark, so it survives colour blindness and a bad monitor |
| **Legends** | Every scale is labelled with its unit. A bare number on an instrument is how the carbonyl refiner drew 0 K and looked merely cold (rule 28) |

**The three existing hard rules stay and are not negotiable:** every drawn string goes through a
width-taking helper (rule 31), every rectangle is reserved and checked for overlap (rule 27), and
anything clickable is drawn as clickable with one shared region for draw/hover/tooltip/hit
(rules 20, 23).

**And a fourth, from `design/indicators.md`'s own lesson:** the in-world field indicator is the
default readout, the menu is for *setting*, and Jade is the fallback for detail. Prettier screens
must not become a reason to move a reading off the block.

---

## 3. Particles

**How to make one actually look good, not just read one honestly, is its own document:**
[vfx-craft.md](vfx-craft.md) — written after the first real emitter (the retort's incandescence)
shipped and turned out arithmetically honest but visually generic.

### 3.1 Infrastructure first

A `ModParticles` `DeferredRegister`, a published set (`Particles.all()`), and per-effect emitters
that live **outside** the block classes so their rate functions are unit-testable (rule 25). The
emitter declares what it reads; the guard in §7 checks the declaration is real.

Budget is part of the design, not a later optimisation: every emitter declares a **maximum
particles per second at distance zero** and a falloff, and the sum across every emitter in view is
bounded. A mod that models six gases must not spend its frame time on sprites.

### 3.2 The roster, and the value each one carries

| Effect | What it draws | What it reads |
|---|---|---|
| **Leak jet** | a directed spray from the breach | **velocity from the actual pressure ratio** (choked at ratio ≈ 0.53 — real), count from mass flow, direction from the flow vector. A big leak looks big because it is |
| **Frost** | deposition creeping over a cold surface | surface temperature versus the frost point the humidity sim already computes |
| **Sublimation** | ice quietly turning to vapour in vacuum | exposed ice + local pressure |
| **CO₂ settling** | a low haze that pools in the floor of a room | the actual concentration gradient; the heavier gas really does settle |
| **Beam in dust** | a light beam **invisible in clean air and visible in dirty** | suspended particulate. Diagnostic by accident: seeing your retort's beam means your air is filthy |
| **Wire glow** | a black-body ramp — dull red ~800 K, orange ~1 300 K, white ~1 800 K | `WireHeat`'s temperature. A player reads a conductor the way a smith reads steel |
| **Corona / arc** | a purple discharge crawling off a terminal | **Paschen's law** — breakdown voltage collapses at low pressure, so a voltage that is safe in the habitat arcs in a half-pumped airlock. A real hazard, a real law, and a gorgeous one |
| **Combustion** | flame colour and size by oxygen fraction | `sim/burn`. A fire in a thin atmosphere is a different-looking fire |
| **Thermal shimmer** | refraction over hot equipment | ΔT against ambient |
| **Regolith dust** | kicked up by movement, then **hanging** — no air to settle it | local pressure. In vacuum it follows a ballistic arc and does not drift, which is the single most reliable visual cue that you are outside |

Every one of these is a hazard the mod already simulates and currently communicates only through a
gauge. Rule 7 says a hazard ships with its instrument; this is the same hazards getting a *second*,
ambient instrument that needs no held tool — which is what makes a habitat feel like a place
instead of a set of readouts.

---

## 4. Sound

### 4.1 The signature mechanic: there is no air out there

**Sound level scales with the pressure of the medium.** This is the one audio idea the mod's
setting hands it for free, and nothing else does it properly:

- A global filter driven by **the pressure of the room the player's head is in**. At 101 kPa,
  normal. At 20 kPa, thin and distant. Below about 1 kPa, effectively silent.
- **Contact sound survives.** Structure conducts: with magnetic boots on a hull you hear your own
  footfalls, and the machine two blocks away through the same plate — but not the one across the
  vacuum gap. Real, and eerie in exactly the right way.
- **What is left is you.** Suit fan, regulator, your own breathing. In a breach the world goes
  quiet and your body gets loud, which is both a horror beat and *a warning the player cannot
  miss* — a rule-7 instrument made of silence.

This must be a single mechanism (rule 20): one attenuation model, Minecraft-free, that every sound
in the mod goes through, with the pressure and the contact path as its inputs. Not per-sound
handling, which is how half the mod ends up loud in vacuum.

### 4.2 Sound as readout

| Sound | What it carries |
|---|---|
| **Breathing** | rate from the actual metabolic rate; the exertion the sim already models becomes audible before the gauge moves. Hyperventilation on rising CO₂ — the real symptom, as the first sign |
| **Machine loops** | period locked to the machine's own work counter. A crusher at half throughput sounds half speed. A struggling machine labours |
| **Pump** | pitch tracks speed; the note falling as a chamber empties is an airlock cycle you can hear finish |
| **Room ambience** | its loudness *is* `sim/Acoustics`' dB — the same number that blocks rest above 60 dB. If the model says the compressor room is loud, the compressor room is loud |
| **Alarms** | already exist; get a proper hierarchy — advisory, caution, warning — distinguishable by rhythm and not only by pitch |
| **Detents and clicks** | tools and controls, so an action that took has an acknowledgement. A wrench that turns nothing should sound different from one that turned something |

### 4.3 Infrastructure

`ModSounds` with a published set; `sounds.json` regenerated by datagen from that set rather than
hand-written (rule 3 — datagen owns JSON — which the current hand-written file also violates);
subtitles for every entry, because a mod whose gameplay is audio cues must work for a player who
plays with subtitles on.

---

## 5. Animation

GeckoLib is available and this is what it is for.

**The rule: animation phase comes from the machine's own state, never from a timer.** The crusher's
jaw closes on its work cycle; the separator's drum spins at its set speed; the fluid bed's bed
height is the actual expansion the Ergun correlation gives. This makes throughput readable across a
room without a single number, which is the same argument as the field indicator and the same
payoff.

A machine that is stopped is *stopped*, mid-stroke. A machine that is jammed shudders. Neither is
an art decision; both are states the model already has.

---

## 6. Vision modes

v0.81's smart visor already plans thermal, Schlieren and gamma modes over data the mod simulates.
Two notes belong here:

1. **They share one framework** — a mode is a declared shader/tint pass plus the reading it draws,
   registered in one published set. The magic tier's τ mode (`astra-incognita.md` §9) is a fourth
   entry in that set, not a new system.
2. **A mode is a gauge with a wide field of view**, so it obeys rule 9: it may make state ambient,
   never be the only way to learn something.

---

## 7. Guards

The mod's history is unambiguous that "it looks fine" is not a gate — 432 half-pixel holes in one
model, indicators drawn on a render type vanilla submits nothing on, every gauge in the mod reading
an unsynced field. So:

| Guard | Refuses |
|---|---|
| `SoundCoverageTest` | a `sounds.json` entry that no `SoundEvent` registers; a registered event nothing plays; a played event with no subtitle. *(All six current entries fail all three.)* |
| `ParticleCoverageTest` | a registered particle type with no emitter; an emitter not in the published set |
| `EffectSourceTest` | an emitter whose declared reading names no real accessor — the §1 rule, mechanised. Scans code with comments and string literals stripped and whole identifiers matched (rule 33) |
| `EffectBudgetTest` | an emitter with no declared rate ceiling, and any ceiling above the per-frame budget |
| `AttenuationTest` | a sound path that does not go through the pressure model; and the model itself, against the dB the acoustics sim reports |
| `GuiLayoutTest` / `GuiTextTest` | *(exist)* overlapping boxes, unbounded strings — extended to every new panel |
| `BlockModelIntegrityTest` | *(exists)* open surfaces and dishonest occlusion — every new model |
| `runClient` + PLAYTEST.md | the look itself. Rule 4, honestly, with a written eyes-on list per phase |

**Prove each guard can fail (rule 12's second half), and the mutation is specific per guard:**
delete an emitter's declared reading and confirm `EffectSourceTest` goes red; register a sound
event and never play it, confirm `SoundCoverageTest` catches the orphan the same run it catches
the six current dead entries; route one sound path around the pressure model directly and confirm
`AttenuationTest` notices. A guard that stays green through its own planted fault is measuring
something else (rule 13's check, aimed at these guards rather than at gameplay).

---

## 8. Test plan

Per rule 12: enumerated before any guard or emitter is written, because "particles look cool in
the dev world" is exactly the untested path that shipped a `sounds.json` nobody could play a note
from.

**Variants** — an emitter at zero, one and the per-frame budget ceiling. A sound path at 101 kPa,
20 kPa, 1 kPa and vacuum. A player with and without magnetic boots, on and off a conductive
surface. A machine at its declared idle, working, and jammed animation state. Every declared band
threshold at its exact value, one unit below, and one unit above (rule 42 — a continuous value
crossing a threshold has to be banded wider than its own drift). A vision mode with zero, one and
many readable objects in view.

**Player behaviours** — stands in a breach and listens for the world to go quiet rather than
reading a gauge. Walks from a pressurised room into vacuum mid-sound. Puts on magnetic boots and
listens for footfalls to change character. Stares at a leak from outside its particle budget
radius, then walks into it. Opens the smart visor with no readable hazard in view. Ignores an
instrument that is lying (decoherence debt's whole premise, §9.2/9.3 of
[astra-incognita.md](astra-incognita.md)) and acts on it anyway.

**World events** — a chunk holding an active emitter unloads and reloads. Two emitters overlap
in the same few blocks (does the budget cap the sum, or does each emitter think it owns the whole
allowance). A resource pack reload mid-effect. A room's pressure changes while a looping machine
sound is already playing. Server restart with a burned-ground volume or a corroding-section flash
in progress.

**Expected outcome** — stated per effect at the row in §3.2/§4.2, and the headline claims: the
pressure attenuation model's output matches `sim/Acoustics`' own dB figure for the room the
player's head is in (not the room the sound source is in — the two can differ across a doorway);
an emitter never exceeds its declared per-frame ceiling under any variant above; and a hazard
particle's rate/velocity/colour is arithmetic-identical to the reading the block's own gauge would
show, so a player who trusts the pretty version and one who trusts the number never disagree.

**Deliberately uncovered** — every visual and audible judgement of "does this look and sound
right" is `runClient` (rule 4) and gets its own PLAYTEST.md section per phase (P0–P4). What is not
deliberately uncovered is the arithmetic behind it, which is exactly what §7's guards exist to
hold instead of a screenshot.

---

## 9. Phasing

Presentation is not one phase; it is a standard each phase pays into. But the **infrastructure**
has to land once, deliberately, before it accretes:

| Step | Contents | Why here |
|---|---|---|
| **P0 ✅** | `ModSounds` ✅ — 8 real music tracks, datagen'd `sounds.json`, subtitles in both languages. `ModParticles` ✅ — one registered type, a published set, two of the four §7 particle guards | Nothing can be built well on top of an infrastructure that does not exist. Landed with real content rather than empty scaffolding — see §9.1 and §9.2 |
| **P1 ◐** | The pressure attenuation model ✅ (`Acoustics.pressureVolumeFactor` + `PressureSoundAttenuation`). The suit/breathing layer's own sounds are still unbuilt | The signature mechanic, and it changes how the whole existing game feels for a day's work |
| **P2 ◐** | The retort's own black-body glow ✅ — see §9.2, not on the §3.2 roster. The named roster itself (leak, frost, dust, corona, wire glow) is still unbuilt | Each one is a hazard that currently has only a gauge |
| **P3** | Machine loops + GeckoLib animation, driven by work state | Makes the factory legible from across a room |
| **P4** | Instrument polish (§2): needle dynamics, peak-hold, lamp warm-up, the aesthetic pass | Best done once the kit has stopped changing shape |
| **A2+** | The magic tier's program — its own document, its own showcase | See [astra-incognita.md](astra-incognita.md) §9 |

**P0 and P1 are worth doing before the magic tier**, because the magic tier's best effects are
*subtractive* — silence, stillness, colour drained — and you cannot take away what was never there.

### 9.1 What actually shipped, and where it came from

Eight real ambient/music tracks, contributed as finished audio (not generated), each already
named for where it belongs — the names did the design work:

| Track | Situation (`client/MusicSelection.Bucket`) |
|---|---|
| Deep Space Drift, Quiet Space Void, Vast Silence | `MENU` — rotates so idling at the title screen for an hour does not loop one track |
| Cosmic Survival | `DAY` — open sky, daytime |
| Night Space Ambient | `NIGHT` — open sky, night |
| Quiet Cosmic Pads | shared between `DAY` and `NIGHT` — keeps day from being the only calm mood |
| Cosmic Void | `DANGEROUS_DEPTH` — no open sky, genuinely deep (`y < 32`) |
| Crystal Cave | `MAGIC_VEIN` — near a water-ice block, the site §7 and §8.8 of astra-incognita.md already name as this branch's real deep content |

Wired through `net.neoforged.neoforge.client.event.SelectMusicEvent` — one hook covers the main
menu and every in-world situation, so this is not a second mechanism next to vanilla's own music
system (rule 20). The situation → bucket decision (`MusicSelection.bucketFor`) is Minecraft-free
and mutation-verified; the real-game glue (`AstronimaMusicSelector`) is the thin, untested-by-JUnit
half, checked by `runClient` per rule 4.

**What shipping this actually found:** `SoundDefinitionsProvider.sound(String)` parses its
argument as an `Identifier`, and a path with no colon silently defaults to `minecraft:` — every
track failed to load on first boot with *"File minecraft:sounds/music/….ogg does not exist"*,
caught only because rule 4's client launch is mandatory rather than optional. Fixed by passing an
explicit `Identifier.fromNamespaceAndPath(Astronima.MODID, …)` instead of a bare string.

### 9.2 The first particle emitter, and why it is not on the §3.2 list

`ModParticles` (a `DeferredRegister<ParticleType<?>>`) registers one type so far,
`astronima:incandescence` — a data-carrying `IncandescenceOptions(color, intensity01)` with a
hand-written codec, because the colour is a real reading and asking the client to re-derive it
from a bare trigger would be a second copy of the same physics (rule 46, applied to a particle
instead of a formula). `Particles.java` is §3.1's "published set", deliberately Minecraft-free so
a JUnit test can read it directly rather than needing `SoundCoverageTest`'s text-scan trick;
`ParticleCoverageTest` and `EffectBudgetTest` are two of the four §7 guards, both mutation-verified.
`EffectSourceTest` (the guard that checks a declared reading names a real accessor) is still open —
`Particles.Emitter.reads()` already carries the string for it to check, but the scanner itself
is not written.

**§3.2's own headline entry, wire glow, turned out to be physically impossible before any code was
written for it:** `sim/circuit/Scorch.java`'s own javadoc already states `Ampacity.INSULATION_LIMIT_K`
(400 K, where insulation fails) sits below `BlackBody.DRAPER_POINT_K` (798 K, where a black body
starts to visibly glow) — a wire in this mod cannot reach a temperature at which it would honestly
be drawn glowing. Building it anyway would have been exactly what §1 forbids: a particle themed
after heat rather than carrying it. Caught by reading the existing sim class before writing an
emitter for it, not by a guard — nothing here would have stopped a wire-glow effect from shipping
did-not-look-wrong and lied forever.

The solar retort's vessel does cross the Draper point during real operation — `Dehydroxylation`'s
onset (673 K) and `ChlorateDecomposition`'s spoil point (873 K) both do — so it became the first
emitter instead. `sim/optics/BlackBody.java` ports Tanner Helland's polynomial fit to the Planckian
locus (tannerhelland.com, 2012) for the colour; `sim/ore/RetortGlow.java` declares the rate ceiling
and falloff against the same intensity curve. Both are Minecraft-free and unit-tested (rule 25).
`SolarRetortBlockEntity.onServerTick()` spawns from them every tick regardless of work state — a
vessel does not go cold the instant a batch finishes — and `/astronima particle incandescence
<kelvin>` previews the whole curve on demand, since the retort itself only ever reaches whatever
temperatures daylight and the focus dial happen to land on.

**Not yet built:** the §3.2 roster itself (leak, frost, dust, corona, wire glow — wire glow now
understood to need a different carrier, since heat cannot be the one), `EffectSourceTest`, and
`SoundCoverageTest`'s two remaining siblings (`AttenuationTest`, the suit/breathing sound layer)
remain open — P0 is real, P2 has its first real content, both still partial.
