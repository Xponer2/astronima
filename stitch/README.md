# stitch/ — prototype input, not design

Status: **reference material. Nothing here is a design document and nothing should be built from
it.**

These are Google Stitch outputs, generated to point at a direction for the codex and the magic
screens. They were useful for exactly one thing — **structure** — and they were read for that and
then set aside. See [design/codex-rework.md](../design/codex-rework.md) §1 for what was taken from
them and what was rejected.

## Why they are not design

- **They are web pages.** Three font families, 40 px headings, negative letter-spacing, backdrop
  blur, gradients, rounded corners. None of it survives contact with an 8-pixel bitmap font and a
  GUI-scaled coordinate space.
- **The two `DESIGN.md` files contradict each other.** `astroblock_engineering_codex/DESIGN.md`
  enforces "Radius Zero" and *"avoid all soft blurs, gradients, and transparency"*;
  `arcane_tech_singularity/DESIGN.md` specifies backdrop blur and tinted outer glows. Two design
  systems that disagree, neither of which is this mod's actual kit
  (`client/hud/MachineFrame`, `Instruments`, `HudPaint`, `HudScale`).
- **The arcane one styles the wrong fiction.** Parchment, wood frames, runes and arcane purple, for
  a tier whose entire claim is that its "magic" is observational physics done properly. See
  [design/astra-research.md](../design/astra-research.md) §2.

## What was taken

| From | Taken |
|---|---|
| `codex_home`, `astroblock_engineering_codex` | full-window layout with a persistent left rail; a card grid as a section's front door |
| `codex_fission_reactor` | the detail page as labelled panels — specs, recipe, overview — rather than one prose column |
| `arcane_research_hub` | the three-pane research layout: branches / map / node detail, with requirements as a checklist |
| all four screenshots | the live status strip reading real world state |

## Note

This directory is **not tracked by git**. Nothing in it is deleted by the consolidation pass for
that reason; it is marked instead.
