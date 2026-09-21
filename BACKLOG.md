# Backlog — features, parked

Systems work that is **not** content. Nothing here blocks a player from doing something new;
each item makes something already in the game more correct, deeper, or faster.

**Why this file exists.** Several slices in a row went into physics depth while the content
ladder stood still. Depth is worth having and this project is explicitly for players who want
real science — but it is not a substitute for things to build, find and fight. So features
queue here, and get pulled only when a content tier actually needs one, or when they are asked
for by name.

At the end of a working session, anything that turns out to be **needed** gets named in the
report rather than silently built.

---

## Electrical

| Item | Why it would matter | What it blocks today |
|---|---|---|
| **E9 — voltage tiers and DC-DC** | 12 / 48 / 160 / 600 V, each with a real justification: safe to touch, the 50 V safety ceiling, the ISS bus, smelting. | Nothing. Everything runs on one 48 V bus and it works. Needed the moment a machine wants a voltage the bus cannot give — smelting is the first. |
| **Per-node voltage sag inside a mesh** | Sag is solved between the two ends of a run. Inside a mesh with three or more terminals, each machine should see its own node's voltage. | Nothing. The single scalar is conservative, so nobody is under-charged for a bad run. |
| **Room heat placed per branch, with a scenario** | The weighting ships and is correct; it has no scenario of its own because observing it needs two sealed rooms with a run through each, which the wire layer cannot build. | Nothing. Named in `design/electrical.md`. |
| **Short circuit** | A source and a load joined with no load between them. | Needs polarity, which the mod deliberately does not have — a DC bus here is bidirectional. Decide polarity first. |
| **Resolve a run once per tick** | Every consumer re-walks its run every tick. Fine today; it is the first thing to measure if a big base drops frames. | Nothing measured yet. Do not optimise on a hunch. |

## Wire layer

| Item | Why it would matter | What it blocks today |
|---|---|---|
| **A gauge per pixel rather than per trace** | A splice is currently a whole block of wall. Finer would let a player pinch one pixel. | Nothing, and it may be wrong: a metre is the honest granularity for a conductor. |
| ~~**Latches**~~ **Built.** `Circuit.evaluateStateful` gives a plate a real loop, and `CLOCK` (`signal_clock`) supplies the timing a loop needs to be a flip-flop rather than an unstable one. RS latches, a clock generator, RAM, a framebuffer and a full `PROCESSOR` chip all exist on top of this now — see `design/processor.md`. This row is kept, struck rather than deleted, because a stale "can't be done" note is worse than no note at all (`processor.md` §7). |
| **A general-purpose shift register as its own part** | The framebuffer's own serial-load logic is one, but it is not exposed as a reusable component a player can wire up for something else. | Nothing content-critical; the framebuffer and the RAM chip cover what a player needs today. |
| **A real two-operand adder** | `Adder4Bit` (the counter tutorial's own chip) is honestly a "+1" incrementer, not a sum of two arbitrary numbers — every `FullAdder`'s B input inside it is unused. | Nothing that has asked for it yet; the processor's own `ADD` opcode covers arithmetic for programs. |

## Instruments

| Item | Why it would matter | What it blocks today |
|---|---|---|
| **`runClient` in CI** | Nothing in this environment can render a frame, so every drawn thing is checked by eye against `PLAYTEST.md`. | Nothing that can be fixed here — no display. Permanent gap, stated. |
| ~~**A layout ledger for the machine screens**~~ **Done.** Seventeen-plus views declare a `Layout` now (every machine picture, the codex, JEI pages, biomonitor, dish, microscope, incubator, synthesiser), and `GuiLayoutTest` discovers every `plan()` method by walking the client package rather than by a maintained list, so a panel written next month is covered the day it is written. `everyMachineDrawsTheNumberOfRowsItDeclares` goes further and cross-checks the actual draw code's `layout.row()`/`layout.gaugeRow()` call counts against `PanelLayout.MACHINE_ROWS`' own declared table, catching a machine that draws more than it reserved room for. |

## Codex and interface

Parked by request: content first. Each of these is a real improvement to something that already
works.

| Item | What it would add |
|---|---|
| **More diagrams** | Six ship: the gauge ladder, the four-quadrant streak, the Gram sequence, a Kirby–Bauer plate, the fluidization window map and the Mond temperature ladder. Still wanted: airlock plumbing. The ore separations map, the crusher's return curve and the terminal strip are drawn, all from the enums and constants themselves; `CodexDiagramFreshnessTest` fails the build when a diagram is left behind by a tuning change and `CodexPortTest` fails it when a ported formula stops matching the model it draws. |
| **Pages for the rest of the machines** | Thirty guides exist. The suit, the Mond process, fluidization, decontamination, calibration and heat (radiative/conductive balance, insulation, what puts heat back) all have one now; tools and microgravity now each have one (Archard's equation with a forged-vs-pressed comparison; movement, the fall curve, boots and rails); the crusher's curve is now on the processing page as a return plot rather than prose. Petrochemicals (cracking tower, polymerizer, the four polymer products), the regenerative loop (electrolyzer, Sabatier, Bosch), the sulfur chain (troilite roaster, sulfuric acid plant) and molten-oxide electrolysis (iron/silicon/aluminium, electrode-tuned) each have one now too — seven machines that had shipped with no page at all until now. |
| **Translate the remaining pages** | Done — every guide ships with a `.ru.md` beside it; `everyTranslationBelongsToAPage` and the Russian dead-link check both hold. New pages still need one written at the same time, not parked after. |
| ~~**In-page recipe for shapeless crafts**~~ **Done.** `CodexScreen.shapelessRecipe` draws a row of ingredients (sorted by id, not left in `Map.of`'s own iteration order) rather than falling back to "no recipe" — the petrochemicals page above is the first live page to use it, for mylar and kapton tape. |
| ~~**Bookmark / history in the codex**~~ **Done.** A back box sits left of the search field — dim and inert with nothing to go back to, lit once a link or a sidebar click has actually left a page. Backspace does the same thing without the mouse, the same key the search field itself already used for a different purpose while typing. `CodexLayout.back()` is one more reserved box, covered by the same `GuiLayoutTest` overlap guard as everything else on the page. |
| **Open the codex from JEI** | A note says "press K"; clicking it should take you there. |

## Medical tier, after the content lands

| Item | Why later |
|---|---|
| **The chip ladder (v0.35)** | Tier-1/2/3 diagnosis needs semiconductors, which is several rungs up. The tier-0 readout — symptoms with no name — works today. |
| **A swab you can culture** | Surfaces now hold a load and the goggles show it. The laboratory should be able to *sample* one — swab a bench into a Petri dish, incubate it, and find out which organism your habitat has been growing. That is the step that makes the microscope answer a question about the world rather than about a plate you were handed. |
| **The laboratory (v0.38)** | Sampling, incubator, microscope, assay bench, synthesizer. The biggest single block of new machines in the mod. |
| **The medical bay** | Chronic conditions ship: scarred lungs move your personal ppO₂ floor, marrow damage multiplies the immune rate. Neither can be treated, deliberately — a bay that undid them would make them temporary. What is still wanted is convalescence: somewhere to recover properly rather than merely stop getting worse. |

---

## Pulled from here already

- **The GUI scanners** — done, in two halves. `GuiTextTest` refuses a raw text draw anywhere in
  `client/`; `GuiLayoutTest` loads every declared layout and checks it, counts the rows each
  machine actually draws against the table the inventory's position is derived from, and proves it
  found something. Nine hand-written overlap tests deleted. Still open: the codex's own body
  scrolling and the non-machine screens have no declared layout yet, so they are covered for text
  but not for geometry.

- **The organism roster** — six isolates instead of three, so the identification key is a
  dichotomous key rather than a lookup. Two pairs differ by exactly one trait, and one of those
  traits is the oxidase strip, which is the job that test does on a real bench.

- **The tier roster** — done. `crafting/Tiers.java` places every craftable thing on one of seven
  rungs; `TierTest` fails the build if anything is unplaced, if a rung is empty, or if every route
  to a thing needs an ingredient from later. `TIERS.md` is generated from it and the tier shows on
  every item tooltip.

- **The Russian translation** — done, and now guarded. It had drifted to 32 of 407 keys: the UI
  and the keybinds were translated and every single item name, block name, death message and JEI
  page was not. `LanguageTest` now fails the build on an untranslated string, an orphaned one, a
  format-argument count that does not match, or an item name copied across in English.

- **Pictures for every machine** — done. All seven now draw themselves; the fluidized bed was the
  last, and finishing it turned up two shipped bugs (the refiner wearing the separator's readout,
  then reading a temperature slot nobody filled) and became rules 28 and 29.


- **Fuse ratings per gauge** — pulled when signal wire became a real choice and had no
  protection. Shipped as "the rating comes from the run", which needed no new items.
- **The codex** — was never here; it was asked for directly and is content, not a feature.
- **Codex diagrams** — pulled once the medical tier had something worth drawing. Four shipped,
  generated from the same constants the code uses, with a guard that a page cannot name a texture
  that does not exist.
