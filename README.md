<p align="center">
  <img src="src/main/resources/assets/astronima/textures/gui/title/logo.png" alt="Astronima" width="640">
</p>

## About

Astronima drops you in the wreck of a crashed crew module on a hollow, tunnel-riddled asteroid —
no wood, no zombies, no vanilla farming, no shortcuts. Every hazard in this mod, and every fix
for it, is built the same way: on a real physics, chemistry, or physiology model, not an invented
game number. Room pressure is tracked as real gas partial pressures. A radiation dosimeter reads
real inverse-square/shielding physics. A solar flare's schedule is deterministic and forecastable,
the same way real space-weather forecasting works. Reduced gravity has a real, slow physiological
cost — and real, partial countermeasures. The processing chains run on real stoichiometry (a real
Sabatier/Bosch loop closing an actual ISS-style life-support cycle; real electrolysis; real
fluxing and slagging for iron). It isn't a "sciencey-flavored" tech mod — it's an attempt to make
the actual constraints of living somewhere hostile the whole game.

The project has been built almost entirely with heavy AI coding assistance rather than by an
experienced Minecraft modder — see [HANDOFF.md](HANDOFF.md) for the honest state that's left it
in, and why it's now looking for someone to take it further.

## What's in it

Broad strokes below — every system has its own design document under [design/](design/)
explaining the real science and the reasoning behind it, and its own tracked build status in
[design/README.md](design/README.md).

**Staying alive**
- Real room-pressure atmosphere simulation — gas partial pressures, leaks, scrubbing, real toxic
  and asphyxiant gases
- Oxygen economy: tanks, regulators, CO2 scrubbing, real consciousness and barotrauma modeling
- Radiation: real gamma dose-rate/inverse-square physics, line-of-sight shielding, real ARS
  severity thresholds, a held dosimeter with a live HUD
- Reduced gravity has a real cost — cumulative bone loss (osteopenia) with two real, partial
  countermeasures (exercise equipment, an LBNP sleeping bag)
- Real macronutrients (protein/carb/fat) instead of a hunger bar, pathogens and infections,
  lasting chronic conditions, real thermal comfort
- A full EVA suit as real equipment — per-subsystem damage and repair, true 6DOF orientation,
  push-off, and a tether

**Turning rock into a base**
- Three tiers of ore processing and extractive metallurgy — crushing, magnetic separation,
  fluxing/slagging, induction melting, electrolysis of molten regolith, titanium and
  platinum-group extraction
- A real ISS-style closed-loop chemistry chain (Sabatier/Bosch reactors, water electrolysis) plus
  a full sulfur/halogen chain, petrochemicals and polymers, cryogenics, phase-change thermal mass
- Bioregeneration: hydroponics and algae, a gene sequencer for radiation-hardened crops, and
  anaerobic digestion turning waste into methane and fertilizer

**Power, wire, and a real computer**
- A power and heat generation system players actually route themselves
- Logic gates that live in the wire layer itself, not as separate blocks
- A real, programmable computer — its own instruction set, RAM/ROM, a framebuffer display, and a
  circuit editor to build it on

**A living sky and a magic layer**
- Solar flares, occultations, impact flashes, passing bodies, comets and supernovae — all real,
  deterministic, forecastable schedules, not random VFX
- "Astra" — an in-fiction research layer: a field you can measure, deplete and extract, explored
  through a real telescope and an in-game research atlas

**Everything is instrumented**
- Every hazard ships with a way to see it coming — a HUD, a held instrument, or a machine's own
  visible state — before it can hurt you, not after
- An in-game Medical Laboratory and Biomonitor track what's actually wrong with you and why

See [PLAN.md](PLAN.md) for the full roadmap.

> **Looking for maintainers.** This repository holds the full project — source, design
> documents, tests, and tooling — because the original author is stepping back and hoping
> someone else wants to take it further. See [HANDOFF.md](HANDOFF.md) for the honest story of
> where it stands and what it needs.

## Requirements

- Minecraft `1.26.1.2`
- NeoForge `26.1.2.82` or newer (`[26,)`)
- [Curios](https://www.curseforge.com/minecraft/mc-mods/curios) `15.0.0+26.1.2` or newer
- Java 25 to build from source

## Installing

Grab the jar from the [Releases](../../releases) page and drop it in your `mods`
folder alongside a matching Curios build.

## Building from source

```bash
./gradlew build
```

The mod jar is written to `build/libs/`.

## Where to start reading

- [HANDOFF.md](HANDOFF.md) — project status, known problems, what's needed.
- [PLAN.md](PLAN.md) — the full roadmap and the architecture rules every system follows.
- [design/README.md](design/README.md) — an index of every design document.
- [LICENSE](LICENSE) / [AUDIO_LICENSE.md](AUDIO_LICENSE.md) — terms for the code and the music.
