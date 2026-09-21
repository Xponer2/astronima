<p align="center">
  <img src="src/main/resources/assets/astronima/textures/gui/title/logo.png" alt="Astronima" width="640">
</p>

A hardcore, real-science space survival mod for NeoForge. You wake up in the wreck of a
crashed crew module on a hollow asteroid — no wood, no vanilla farming, no shortcuts.
Every hazard runs on real physics and chemistry (gas partial pressures, real
stoichiometry, real decompression and radiation models), and every gate you have to
pass through a real machine to get past is a law of nature, not an arbitrary tier.

> **Looking for maintainers.** This repository now holds the full project — source, design
> documents, tests, and tooling — because the original author is stepping back and hoping
> someone else wants to take it further. See [HANDOFF.md](HANDOFF.md) for the honest story of
> where it stands and what it needs. (Previously this repo held buildable source only, kept
> spoiler-free of the design docs — that tradeoff is gone now in favor of the project actually
> being inheritable.)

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
