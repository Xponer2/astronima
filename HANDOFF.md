# Astronima — looking for maintainers

## What this is

A NeoForge (Minecraft 1.21.11) mod: you wake up on an asteroid after a wreck and have to
actually survive there — real atmosphere/room pressure simulation, real radiation (gamma dose,
shielding, ARS severity), real reduced gravity with its own long-term physiological cost
(osteopenia), real macronutrients instead of a hunger bar, a real ore-processing chain, a wire/
circuit layer, and so on. The hook is "real": most numbers in this mod are pulled from actual
physics/physiology/chemistry rather than invented game balance — see `design/*.md` for the
reasoning behind each system.

The full roadmap is [PLAN.md](PLAN.md). Each shipped system has a matching design document under
[design/](design/) explaining *why* it works the way it does, what was simplified and why, and
what its test plan was.

## Why I'm stepping back

I'm not a Minecraft modder by background. This project was built almost entirely with heavy AI
assistance (Claude Code) over a long stretch of sessions, and I've hit a wall I don't have the
skills to climb out of on my own:

- **The automated test suite (2100+ unit tests, 600+ in-game "gametest" scenarios) proves
  individual mechanics do what they claim, but it does not catch a normal playthrough's worth of
  bugs.** A recent, concrete example: a block shipped with a missing model file — every automated
  test passed, because nothing checked "does this model file actually exist." That's a whole
  *class* of bug (assets, cross-system interaction, UX) the test suite structurally can't see, and
  finding them means actually playing the mod for real, which is the one thing I can't scale as a
  non-programmer working through an AI assistant.
- **A lot of the code is repetitive.** Many machine blocks are near-identical hand-copied classes
  rather than one shared implementation. That means more code than the mod's actual content
  justifies, and more surface area for bugs per new feature.
- **The wire/circuit system in particular needs a real second look** — it works, but whether it's
  actually fun to use in practice is an open question nobody with real modding judgment has
  answered yet.

None of this means the project is unsalvageable — the simulation layer (`sim/` — no Minecraft
dependency, plain Java, thoroughly unit-tested) is in solid shape, and there's a real, coherent
design vision behind it in `design/`. It needs people who can actually *play* it, find what's
broken or boring, and have the real Java/NeoForge judgment to fix the architecture issues above.

## What I'm looking for

- One or more people (or a small team) willing to actually adopt and continue this — new features,
  bug fixes, refactors, whatever direction you want to take it.
- Ideally people who enjoy hardcore/realistic-survival-style mods and want the sim layer to be
  worth the investment already put into it.
- You do not need to keep following `PLAN.md` — treat it as a record of the original vision, not
  an obligation.

## What I'm asking for

- **Credit as the original creator of the concept**, wherever the project ends up being maintained
  (a line in the README/credits is enough — I'm not asking for ongoing involvement or veto power).
- **Please keep the project named Astronima.** This is a request, not a license restriction on the
  code itself (MIT doesn't grant or restrict naming rights either way) — but see below for the one
  place it *is* an actual condition.
- That's it for the code. See [LICENSE](LICENSE) (MIT) — fork, modify, and redistribute freely;
  the license text itself is what keeps the original attribution attached.
- **The music is licensed separately and is more restrictive** — see
  [AUDIO_LICENSE.md](AUDIO_LICENSE.md). Short version: it's original work, you can use and modify
  it as part of Astronima or a fork that keeps that name, credited to xponer, but it can't be
  pulled out and reused as a standalone soundtrack elsewhere, and it can't be carried into a fork
  that renames the project.

## Where to start

- [PLAN.md](PLAN.md) — the full roadmap and the numbered architecture rules every system follows.
- [design/README.md](design/README.md) — an index of every design document, generated from each
  document's own status line.
- `./gradlew test` — the unit test suite. `./gradlew runGameTestServer` — the in-game scenario
  suite. Both should be green (two failures from an unrelated third-party library's locale
  handling are pre-existing and not this mod's own bug).

If you're interested, open an issue on this repo or reach out however this was shared with you.
