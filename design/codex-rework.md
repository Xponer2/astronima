# System Design — The codex, reworked

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **C0/C1/C2/C6/C7 shipped, on a different stack than planned below — see the
implementation note. C5 still describes the pre-rewrite screen and needs re-planning before
it is picked up. C3 unstarted; C4a shipped (design/codex-calculator-c4a.md), C4b–C4f open.**

Companions: [codex-calculator.md](codex-calculator.md) is the interactive half of this rework and
is **not** restated here. [presentation.md](presentation.md) owns the mod-wide motion and sound
standard; this document borrows from it and adds the screen-side kit.
[astra-research.md](astra-research.md) is a consumer of everything below — its atlas is drawn with
this kit.

---

## Implementation note — REVISED 2026-08-21

Everything below was planned against a hand-rolled kit: `CodexLayout.plan()`, `Reveal` /
`HudPaint.approach` / `HudPaint.springStep`, `MachineFrame`/`Instruments`, and `CodexScreen`
(669 lines) drawing eight `CodexMarkup.Block` kinds by hand. **None of that shipped.** The user
instead authorized LDLib2 as a hard dependency mid-rework and ordered a full rebuild on it
(`CodexUi.java`, `client/screen`) — Taffy flex/grid layout instead of `CodexLayout`'s arithmetic,
LSS stylesheets instead of hand-tuned `int` palettes, `StyleAnimation` instead of `Reveal`/
`HudPaint`, and real `ScrollerView`/`TextField`/`ItemSlot` widgets instead of `MachineFrame`
click/hover bookkeeping. `CodexScreen`, `CodexLayout` and every file this document names as C7's
split target are deleted.

The **outcomes** C0/C1/C2/C6 asked for are real and shipped this way: the book fills the window
at any size (`DynamicSizeProvider`, not the breakpoint table in §3.2), pages animate on navigation
(`StyleAnimation` fades, not the named `Motion` registry in §4.2), pages read as panels/cards with
a live status strip (§5, §8; `CodexUi.recipe`/`statusHeader`/`statusFooter`). None of the specific
APIs, file names, or test classes named below (`CodexLayoutTest`, `MotionTest`, `Motion.java`,
`CodexPalette`) exist — treat every section from here down as **what was wanted, not how it was
built.** For how it was actually built, read `CodexUi.java` directly.

**§1's assumption is also overruled**, not by the mechanism §1 names (a palette-module swap) but
by a later, explicit instruction: engineering and magic get **two distinct visual languages**, not
one kit under different light. `CodexUi.java` (cool blue-on-slate) and `AtlasUi.java` (nebula/
starfield, warmer accent) are separately styled screens by design, not two coats of paint over one
`CodexPalette`. §5.4's "single file an overruled §1 would change" undersold the actual change: it
is two independent `STYLE` LSS blocks in two files, and that is fine — the shared discipline is
LDLib2/LSS as the one framework, not one literal colour table.

**Still true and still owed:** C3 (charts) and C4 (calculators) never started — the sparkline/
chart-is-a-calculator argument in §6 does not depend on the drawing stack and still holds. C5's
generator work (`tools/textures.py`, one style module, palette-matched, 2× resolution) is
independent of the screen rewrite too and is still undone. C7's *concern* — one file doing too
much — is if anything worse now: `CodexUi.java` is 1030 lines, versus the 669 `CodexScreen` was
flagged at. Its *plan* (split into `CodexNavView`/`CodexPageView`/`CodexBlocks`/`CodexPalette`)
is dead along with the files it names; a split, if wanted, needs a fresh plan against the LDLib2
file's actual shape, not this one.

---

## 0. The problem

Nine sections, twenty-two pages, twelve generated figures, a calculator system designed and
waiting, and a magic tier whose whole pedagogy is *"read the instrument"* — all of it rendered into
a fixed panel of **380 × 232 pixels**, in one column two hundred and fifty pixels wide, with no
motion of any kind and a contents list that is a flat column of text.

The book outgrew its own furniture. Three symptoms, all the same cause:

1. **Nothing has room.** A figure is 250 px wide whatever the player's monitor is. A two-column
   page is impossible. A chart cannot be read. The calculator system in
   [codex-calculator.md](codex-calculator.md) is designed for a panel that will not fit.
2. **Nothing moves.** `Reveal`, `HudPaint.approach` and `HudPaint.springStep` are written, tested,
   Minecraft-free and used by the HUD — and the codex calls **none of them**. Search appears,
   pages replace each other, the scrollbar is always there. `Reveal`'s own javadoc already carries
   the scar this causes: a panel that arrives instantly *"reads as a glitch"*.
3. **The contents is a list, not a way in.** Twenty-two titles in one scrolling column, no icons,
   no grouping visible at a glance, no sense of where a player is in the book.

None of that is a bug. Every part of it works, is guarded, and was right for four pages.

---

## 1. What the prototypes said

Five HTML mockups (`stitch/`) were made to point at a direction, explicitly *not* to be copied. The
useful part is not their styling — it is web styling and does not survive contact with an 8-pixel
bitmap font. The useful part is **structure**, and they agree on four things:

| Structure | What it fixes here |
|---|---|
| A full-window layout with a persistent left rail | §0's first symptom, entirely |
| A page built from labelled panels, not one prose column | specs, recipe and prose stop competing for the same 250 px |
| A grid of cards as a section's front door | the flat contents list |
| A live status strip reading real world state | the book becomes an instrument rather than a document |

**And they are rejected on three:** web typography (three families, 40 px headings, negative
letter-spacing), soft depth (blur, gradients, rounded corners, drop shadows), and — the important
one — **a second visual language for the magic screens**. The mod has one instrument kit,
`MachineFrame`/`Instruments`/`HudPaint`, and a book that switches to parchment-and-gold for one
tier reads as two mods stapled together. The magic screens are the same kit under different light;
[astra-research.md](astra-research.md) §2 argues that case from the fiction's side.

> **Assumption, stated rather than assumed (rule 8's honesty clause):** the reworked book keeps
> one visual language across engineering and magic. If that is overruled the change is contained
> to the palette module named in §5.4, not to this design.
>
> **Overruled — see the implementation note above.** Two visual languages, not one kit under
> different light: `CodexUi.java` and `AtlasUi.java` are separately styled on purpose.

---

## 2. The rules this rework is under

### 2.1 The layout is arithmetic, checked at every size a player can have

Rule 27 already governs the codex: `CodexLayout.plan()` reserves named boxes and a guard proves
they do not overlap. That guard checks **one** size, because there is one size. The moment the
layout becomes a function of the window, the guard has to become a function of the window too —
otherwise it certifies the only case that can no longer occur.

Rule 36's lesson applies inside a single screen: *a layout that can only see its own panels is
confidently wrong.* Here the unseen thing is the window itself.

### 2.2 Every transition is visible, or it is not a transition

`Reveal.RISE` was four pixels, shipped, and came back as *"the panel appears out of nowhere"* —
four pixels is below the threshold at which an eye reads movement, so all that was left was a fade,
and a fade alone is a thing blinking on. It is twelve now.

That scar becomes a rule for the whole kit: **an animation whose mid-point displacement is below
the visibility threshold is not an animation, it is a delay.** Guarded arithmetically (§4.3),
because the alternative is an eye and a stopwatch, which rule 15 already refuses.

### 2.3 A drawn number is a copy of a model, and copies drift

Rule 46 exists because the diagram generator was caught drawing a square root as a cube root while
every constant it read was perfectly fresh. `CodexPortTest` and `CodexDiagramFreshnessTest` close
that for the twelve committed PNGs. **Every new drawing surface in this rework inherits both
guards or it does not ship** — charts especially (§6), because a chart is the most
confident-looking wrong thing a guide can contain.

### 2.4 The book may draw. It must not decide.

Rule 25. The status strip (§8) reads published readings; it never queries a block entity, and rule
26 is why — the client holds a different object. And rule 19 bounds what the strip is allowed to
carry: nothing a player *acts on* may be derived from something that moves without saying so. The
strip carries position, time and section — orientation, not advice. Advice is the calculator's job,
and the calculator states its inputs.

---

## 3. C0 — The layout becomes a function of the window

> **Shipped, not as written.** `CodexUi.java`'s `DynamicSizeProvider` + Taffy flex fill the
> window; there are no named breakpoints or `CodexLayoutTest`. See the implementation note.

### 3.1 What actually varies

Minecraft's GUI coordinate space after scaling runs roughly **320 × 240** (the smallest supported
window at automatic scale) to **960 × 540** and beyond (a 4K window at scale 2). That is a factor
of three in width and it is not optional: both ends are things players really have.

So `CodexLayout`'s constants become derived:

```
outer   = 8
rail    = clamp(120, 0.20 * usableWidth, 176)
prose   = min(bodyWidth, PROSE_MAX)
aside   = bodyWidth - prose - gutter        // >= ASIDE_MIN, or there is no aside column
```

`PROSE_MAX` is the one number that needs an argument rather than a taste. A line longer than about
sixty characters is measurably harder to return from at the line break; at the mod's font that is
roughly **340 pixels**. So a wide window does not get wider paragraphs — **it gets a second
column**, which is where the panels, figures, charts and calculators go. This is the whole reason
the wide layout exists, and it is stated as a number a test can hold.

### 3.2 Three breakpoints, named

| Name | Width | Rail | Body |
|---|---|---|---|
| **Compact** | < 420 | icon strip, 22 px, expands over the body on click | one column; every aside flows inline |
| **Regular** | 420 – 699 | 120 – 150 px, titles | one column, `PROSE_MAX`-capped; figures full width |
| **Wide** | >= 700 | 150 – 176 px, titles + icons | prose column + aside column |

Compact is not a degraded mode with pieces missing — rule 34: *a readout that suppresses another
readout is not a layout.* Nothing is dropped at 320 px; the asides move inline and the rail becomes
a strip that opens. **What could not fit is moved, never hidden without saying so.**

### 3.3 Author-independent responsiveness

The page author does not know the player's window and must never have to. So the markup does not
say *"put this on the right"* — it says **what a block is**, and the layout decides:

- Prose, headings, bullets, callouts → prose column, always.
- Figures, stats, recipes, charts, calculators → **aside-eligible**. In Wide they go to the aside
  column in document order; in Regular and Compact they flow inline where they were written.

One consequence to design for rather than discover: a page that is *all* aside-eligible blocks has
an empty prose column in Wide. The layout collapses the prose column when it holds nothing, rather
than drawing a tall empty gutter.

### 3.4 Rule-10 plan — C0

| | |
|---|---|
| **Does what** | Divides the codex window into named boxes derived from the window's real size, at three named breakpoints, with the prose column capped at a readable measure |
| **Player does what** | Opens the codex on whatever monitor and GUI scale they have; resizes the window; changes GUI scale with the book open |
| **Player sees what** | A book that fills the window: a rail they can read, a page with room for its figures, and on a wide window a second column instead of longer lines |
| **Learns it how** | Nothing to learn — this is the layer everything else is taught through |
| **Fails how** | It must not be possible to fail silently. Every failure mode here is a box off-screen, overlapping, or a line running past its clip, and all three are geometry a guard reaches |
| **Proven how** | `CodexLayoutTest` — `plan()` over the cross product of {320×240, 427×240, 640×360, 854×480, 960×540} × GUI scales 1–4: no overlap (rule 27), no box outside the window, prose ≤ `PROSE_MAX`, breakpoint boundaries exact at ±1 px, and the Compact case asserts every aside-eligible block still has a place |

---

## 4. C1 — The motion kit

> **Shipped, not as written.** `StyleAnimation` fades on navigation, not `Reveal`/`HudPaint`/a
> named `Motion` registry. No `MotionTest`, no reduced-motion flag yet. See the implementation
> note.

### 4.1 What already exists, unused

| Piece | Where | What it gives |
|---|---|---|
| `Reveal` | `client/hud` | arrival/departure curve, `IN_SECONDS = 0.14`, `OUT_SECONDS = 0.09`, `RISE = 12`, and the rule that a showing panel does not restart |
| `HudPaint.approach` | `client/hud` | frame-rate-independent exponential approach |
| `HudPaint.springStep` | `client/hud` | damped spring, deliberately underdamped, already driving the coherence needle |

All three are Minecraft-free (rule 25) and already guarded. The codex needs no new maths — it needs
a **named registry of transitions** so that adding one means declaring it rather than writing a
lerp inline, which is rule 20 applied to motion.

### 4.2 The roster

`client/hud/Motion.java`, Minecraft-free, one entry per transition:

| Transition | Curve | Duration | Travel |
|---|---|---|---|
| `SEARCH_OPEN` | `Reveal` on width | 0.16 s | icon → full rail width |
| `SEARCH_CLOSE` | `Reveal` out | 0.10 s | — |
| `PAGE_TURN` | cross-fade + signed slide | 0.18 s | 10 px, **direction carries meaning**: forward through a link slides left, `back` slides right |
| `SECTION_EXPAND` | `approach` on height | 0.14 s | full section height |
| `CARD_HOVER` | `approach` | 0.10 s | 2 px lift + outline (rule 23's operable-control kit, `MachineFrame.outline`) |
| `SCROLL_GLIDE` | `approach`, τ 0.09 s | — | inertia after a wheel notch |
| `SCROLLBAR_FADE` | hold 0.6 s then `Reveal` out | 0.25 s | appears on movement, leaves when still |
| `RAIL_SLIDE` | `Reveal` | 0.16 s | Compact's rail opening over the body |
| `NODE_FOCUS` | `springStep` | — | the atlas's centring, [astra-research.md](astra-research.md) §5 |

`PAGE_TURN`'s signed direction is the one entry that is not decoration: a book where "back" and
"forward" look identical is a book a player gets lost in, and the direction is free information the
navigation already has.

### 4.3 The guards, and why motion needs two of them

**`MotionTest.everyTransitionMovesEnoughToBeSeen`** — for each entry, displacement at t = 0.5
exceeds `Motion.VISIBLE_PIXELS`, and duration lies in [0.08 s, 0.30 s]. Below the floor is a fade
pretending to be a movement (§2.2); above the ceiling is a cutscene in a reference book. The
registry is walked (rule 29: a scan that names its subjects is checked for what it did not name),
so a transition added without a duration fails the build rather than shipping unmeasured.

**`MotionTest.reducedMotionChangesTimingAndNothingElse`** — with the config flag on, every
transition is a step function **and every end state is identical to the animated one**. This is the
guard that matters more than the first: an accessibility switch that quietly changes a layout is
worse than no switch, and it is exactly the kind of second path nobody looks at.

### 4.4 What is deliberately not animated

The body text does not typewriter in. The figures do not sweep. Numbers in the status strip do not
count up. Every one of those is motion that delays reading, and this is a book people open to find
something. **Motion is for orientation — where did the page go, what did I just open, is this a
button.** Not for spectacle.

---

## 5. C2 — The page, as panels

> **Partially shipped, not as written.** Pages are panels/cards with a real palette (LSS
> `STYLE` in `CodexUi.java`, not a `CodexPalette` module) and recipes now draw as a real
> crafting grid + node card. `{stat}`/`{cards}`/`{calc}` markup spellings were never added —
> `CodexMarkup` still holds its original block kinds plus `Table`. See the implementation note.

### 5.1 New blocks

`CodexMarkup` has eight block kinds today. Four are added, in the existing brace spelling so there
is one syntax to learn (`{item:...}` set the convention):

| Spelling | Draws |
|---|---|
| `{stat: labelKey \| value \| unit}` | one specification row: label left, value right, a coloured tick on the left edge, optional band |
| `{cards}` | a grid of entry cards, **generated from this page's children** (`parent:`) — never a hand-kept list |
| `{chart: id}` | §6 |
| `{calc: id}` | [codex-calculator.md](codex-calculator.md) |

`{cards}` generating itself from `parent:` is rule 20 in its original form: a contents that has to
be edited separately is a contents that is wrong. The same argument that built `CodexBook`'s
section grouping.

Unknown spelling draws a **loud red bar naming the unknown id** (rule 18), never nothing. A
silently skipped block is a page that quietly lost a third of its content, and
[codex-calculator.md](codex-calculator.md) §3.1 already fixed this ruling for `{calc:}`.

### 5.2 The detail page shape

The prototype's engineering detail page is a good default and costs nothing to adopt: **title +
identity line**, then specs and recipe as panels, then prose. Applied here that is a page whose
front matter can carry `stat:` rows and whose body opens with a recipe, both of which already have
markup. No new concept — a convention, documented in the codex authoring page and used by the pages
that suit it.

### 5.3 Cards

A card is a child page's icon, title, and — where the page declares one — a two-or-three segment
state bar. Rule 23 applies: it must read as operable, so it gets `MachineFrame.outline` on hover
and `CARD_HOVER`'s lift, and **one declared box drives draw, hover, tooltip and hit-test** (rule
20; the clickable-panel-control recipe already established this shape elsewhere).

Icons are drawn as live `ItemStack`s where a page names one, not as baked PNGs. A baked icon is a
copy that goes stale the first time a model changes, and §2.3 is about exactly that.

### 5.4 The palette

One module, `CodexPalette`, holding what `CodexScreen` currently has as nine private `int`
constants. Two named schemes — the engineering book and the atlas — differing **only** in accent
and ground, with every structural colour shared. That is what makes §1's "one visual language"
enforceable rather than aspirational, and it is the single file an overruled §1 would change.

---

## 6. C3 — Charts, and the system they are not

The obvious move is a chart system: axes, a curve, bands. It is the wrong move, and the reason is
worth writing down because it saves an entire subsystem.

[codex-calculator.md](codex-calculator.md) §7 already specifies **a sparkline under each output
showing the curve across the input's range, with the current point marked.** A chart is that
sparkline at full size. Building a separate chart engine would be a second copy of the sweep, the
axes, the bands and the model call — and rule 46 says a second copy of a model is a copy that
drifts, which is the exact failure this whole layer exists to prevent.

So: **`{chart:id}` renders calculator `id`'s output swept over its dominant input, drawn large,
with no draggable handles.** A chart is a calculator with its controls removed.

Consequences, both deliberate:

- **C3 depends on C4.** Charts arrive with the calculator system, not before it. The visual
  improvement available *before* calculators exist is C0, C1 and C5, which is most of what the book
  looks like anyway.
- **Charts inherit the calculator's guards for free** — `CalculatorTruthTest`,
  `CalculatorSourceTest`, `CalculatorCoverageTest`. A chart cannot be wrong in a way a calculator
  would not also be wrong, and that is the strongest claim any figure in this book can make.

The only chart-specific plan is drawing: axes with real units and tick labels, a log axis where the
model is logarithmic (Bond's law is, and drawing it linear is a lie about its shape), band shading
behind the curve, and the world-prefill marker from [codex-calculator.md](codex-calculator.md) §4.

`ChartGeometryTest` holds tick positions and the marker's placement against the sweep arithmetic
(rule 15: check the geometry, not the screenshot; rule 38: constants a test cannot reach are
constants nobody is testing).

---

## 7. C5 — The figures

> **Still open.** Independent of the screen rewrite — `tools/textures.py` still generates the
> committed PNGs `CodexUi.image()` renders. Not touched by this session's work.

Twelve committed PNGs, generated by `tools/textures.py` (3390 lines), guarded fresh by
`CodexDiagramFreshnessTest` and guarded *correct* by `CodexPortTest`. Both guards stay exactly as
they are. What changes is the drawing:

1. **One style module.** The twelve were drawn at different times and look it. A shared `_frame()` /
   `_axes()` / `_palette` in the generator, and every figure redrawn through it.
2. **Twice the resolution.** They are drawn for a 250 px column and will be seen in a 340 px one at
   GUI scale 2 — which is a 680 px surface.
3. **The palette comes from `CodexPalette`,** ported and held by `CodexPortTest` the same way
   `_wavelength_rgb` is already held against `WavelengthColor`. A figure whose colours drifted from
   the book's is a small thing that makes the whole set look unmade.

**Not in scope:** hand-painted art. Every figure in this book is generated from the model it
describes, and that property is worth more than any illustration.

---

## 8. C6 — The status strip

> **Shipped 2026-08-21, not as written.** `CodexUi.statusHeader`/`statusFooter`: title +
> position/dimension, book version + in-world time, live on `UIEvents.TICK`. **No sector
> reading** — nothing in this mod publishes one, and constraint 3 below reads as "say so, not
> zero," not "invent the concept." Constraints 1–3 held as stated.

A header and footer reading real state: position, sector, world time, and the book's own version.
Cheap, and it changes what the object *is* — a terminal aboard the station rather than a document
about it.

Three constraints, each from an existing scar:

1. **Published readings only** (rules 25, 26). The strip never reaches into a block entity.
2. **Orientation, not advice** (rule 19). Nothing on the strip is a number a player sets a machine
   from. Those live in calculators, which state their inputs.
3. **No reading, no zero.** A value that is unavailable says so. A zero is a measurement and the
   absence of one is not — the `no sun` fault, arriving through yet another door.

---

## 9. C7 — Splitting the screen

> **Done 2026-08-21, not as written.** `CodexScreen` and `CodexNavView`/`CodexPageView`/
> `CodexPalette` never existed on the LDLib2 stack, so this table's own file names were never
> real; the actual split, against `CodexUi.java`'s real shape (1030 lines at the time), came
> out five files along a similar cut: `CodexUi` (251 lines — entry point, `Session`,
> `screen()`/`navigate()`), `CodexNav` (rail + status strip), `CodexBlocks` (605 lines — one
> method per `Block` kind, still the largest, still one clear job), `CodexLinkPreview` (one
> block kind's hover animation, big enough on its own), `CodexStyle` (the LSS, this table's
> own `CodexPalette` idea). Rule 29's exhaustive-switch guard held throughout — the compiler
> caught every block kind on the move.

`CodexScreen` is 669 lines before any of this. After C0–C6 it is a four-figure file holding layout,
navigation, six kinds of block drawing, search, history, hit-testing and animation state.

Split along the line the HUD already uses — ten `client/hud/*View.java` files exist and the pattern
is proven:

| File | Holds |
|---|---|
| `CodexScreen` | state, input, navigation, history, animation clocks |
| `CodexNavView` | rail, search, sections, cards |
| `CodexPageView` | header, prose column, aside column, block dispatch |
| `CodexBlocks` | one draw method per `Block` kind |
| `CodexPalette` | §5.4 |

Rule 29 applies to the block dispatch: the switch over `Block` is exhaustive over a sealed
interface, so a new block kind that nobody drew fails to compile rather than silently vanishing.

---

## 10. Test plan (rule 12)

**Variants.** Window sizes {320×240, 427×240, 640×360, 854×480, 960×540} × GUI scale {1,2,3,4}.
Breakpoint boundaries at exactly 419/420 and 699/700. Sections {0, 1, 9}. A page with no children
carrying `{cards}`. A page longer than the body and one shorter. A page whose every block is
aside-eligible. A page with zero, one and three charts. An unknown block id. Locale EN and RU —
**RU strings run materially longer and this is the codex's real wrapping risk** (rule 31: no text
is drawn without a width, and the check scans rather than lists).

**Player behaviours.** Types in search, then resizes the window. Scrolls while a `PAGE_TURN` is
mid-flight. Clicks a link *during* a page turn — the double-navigation case, which is where a naive
animation state machine loses a page. Presses back with empty history. Opens the book at 320×240
with reduced motion on. Drags the scrollbar past both ends. Opens a chart on a page for a machine
they have never built. Holds the rail open in Compact and clicks the body behind it.

**World events.** **Resource reload while the book is open** — `CodexLoader` rebuilds and the
current page id may no longer exist. Today that is an untested path and it is the most likely real
crash in this whole rework. Locale switch with a page open. GUI scale changed from the pause menu
with the book open. Window resize mid-animation.

**Expected outcome** — per row at each leaf's plan. The headline claims: no box is ever drawn
outside the window or on top of another at any tested size; no aside-eligible block is ever dropped
rather than moved; a resource reload that removes the open page falls back to a page that exists
and says nothing dramatic; and every transition is visibly a movement.

**Deliberately uncovered.** Whether it *looks* good (rule 4's `runClient` and a PLAYTEST.md
section). Everything geometric behind that is arithmetic held against the layout (rules 15, 25, 27,
38).

**Then prove each test can fail (rule 12's second half).**

- Move a breakpoint by one pixel and confirm `CodexLayoutTest` goes red. A boundary test that
  passes for both values of the boundary is testing nothing (rule 45's shape: a guard for a
  first-match rule has to put the wrong match first).
- Delete the `PROSE_MAX` clamp and confirm the Wide case catches the long line.
- Set one `Motion` entry's travel below `VISIBLE_PIXELS` and confirm `MotionTest` catches it — this
  is the mutation the kit exists for.
- Plant a colour literal in a redrawn figure and confirm `CodexPortTest` catches the drift, per rule
  33 (a guard that greps text is satisfied by prose, so the planted case must be real).

---

## 11. Phase plan

Each phase ends playable and tested. Nothing here touches a game mechanic — the whole rework is the
teaching layer, so every phase is independently shippable and independently revertible.

| Phase | Ships | Payoff on its own | Status |
|---|---|---|---|
| **C0** | adaptive layout, three breakpoints, the size-cross-product guard | the book fills the window, on every monitor | shipped on LDLib2 instead |
| **C1** | `Motion` registry, nine transitions, both guards, the reduced-motion flag | it stops feeling like a static panel | shipped on LDLib2 instead |
| **C2** | `{stat}`, `{cards}`, the detail-page convention, `CodexPalette` | the contents becomes a front door; pages get structure | partially shipped on LDLib2 instead |
| **C5** | figures redrawn at 2×, one style, palette ported | the twelve pictures look like one set | still open |
| **C6** | the status strip | the book becomes an object in the fiction | **shipped 2026-08-21** |
| **C7** | the screen split | the file stops being a liability | **shipped 2026-08-21** (five files, not as written) |
| **C4** | [codex-calculator.md](codex-calculator.md), in full | the book computes with the game's own physics | still open |
| **C3** | `{chart}` as a swept calculator | real graphs, provably not a second copy | still open |

**C0 and C1 first, together.** They are the two that change how every existing page feels without
any page being edited, and everything after them is easier for having them.

---

## 12. What this is not

- **Not a wiki.** The book teaches mechanism and answers *your* numbers. Item-by-item reference is
  JEI's job and JEI has it.
- **Not a redesign of the machine screens.** Those are `MachineFrame`'s and they are working. The
  codex borrows that kit; it does not replace it.
- **Not new art.** Every figure stays generated from its model (§7).
- **Not a second visual language for magic** (§1), unless overruled — and then in one file.

---

## 13. Open questions

1. **Does the rail hold sections or a tree?** Nine sections and twenty-two pages fit as a flat
   grouped list today. At forty pages it needs collapsing, and collapsing needs a memory of what was
   open. Deferred until the page count forces it.
2. **Does the book remember where you were between sessions?** Probably yes, and it is one client
   config field — but a book that reopens on a page you no longer care about is worse than one that
   opens at the contents. Wants a playtest, not a decision here.
3. **Search: titles and body, or fuzzy?** `CodexBook.search` ranks titles before bodies today and
   that is likely correct. Fuzzy matching is a bigger change than it looks and would need its own
   guard.
4. **Charts on log axes** — Bond's law is logarithmic and drawing it linear misrepresents its shape,
   but a log axis in an 8-pixel font needs its tick labels designed, not defaulted.
