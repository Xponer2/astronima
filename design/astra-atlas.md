# The Atlas — umbrella plan: the five systems the research interface is made of

Status: **partial** - S3 (progression: stages, saved shape, completion verb, both guards) is
**built** and mutation-verified; the other four systems are designed and waiting their turn.
Per-document status lives in each leaf; this line is only the top of the stack. Written before
code and before its own leaf plans; the leaf tree is now complete. Nothing here is buildable on its own — this document names *systems*, what each is
responsible for, what it must not own, and which of its leaves are still too big to build in one
pass. Every leaf carries its own rule-10 table and rule-12 test plan; this document has neither the
detail nor the authority to be built from. It supersedes nothing yet:
[astra-atlas-redesign.md](astra-atlas-redesign.md) and
[astra-atlas-redesign-v2.md](astra-atlas-redesign-v2.md) stay as the record of what was built and
why it was rejected, and [astra-research.md](astra-research.md) stays the tier's parent design.

**The leaves:** [astra-atlas-s1-depiction.md](astra-atlas-s1-depiction.md) (+ its sub-leaf
[astra-atlas-s1c-per-object.md](astra-atlas-s1c-per-object.md)),
[astra-atlas-s2-entry.md](astra-atlas-s2-entry.md) (+ its sub-leaf
[astra-atlas-s2c-writing.md](astra-atlas-s2c-writing.md)),
[astra-atlas-s3-progression.md](astra-atlas-s3-progression.md) (+ sub-leaves
[astra-atlas-s3c-completion.md](astra-atlas-s3c-completion.md) and
[astra-atlas-s3d-unlocks.md](astra-atlas-s3d-unlocks.md)),
[astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md) (+ its sub-leaf
[astra-atlas-s4c-chart.md](astra-atlas-s4c-chart.md)),
[astra-atlas-s5-presentation.md](astra-atlas-s5-presentation.md).

Parent: [astra-research.md](astra-research.md) — the research layer's mechanisms and progression.
This document is the interface those mechanisms are read and operated through.

Siblings it depends on: [codex-rework.md](codex-rework.md) (the mod's other information UI, whose
content model and block renderer this plan reuses rather than reinvents),
[astra-research-m4b.md](astra-research-m4b.md) (the decode verb, built, unchanged by this plan),
[sky.md](sky.md) (the sky this interface has to agree with).

---

## 0. Why this document exists

The atlas has been built and **rejected on sight three times**. Each time it passed every automated
gate in the project. The failure is not bugs; it is building from a plan that was never good enough
and was never shown before the build. This is PLAN.md rule 87's own documented failure — a design
section that refuses the lazy version, followed by an implementation that is the lazy version —
arriving for a fourth time in the same place.

Round 3's words, which are the specification this document answers:

> "уже лучше но всё ещё иконки изучений вообще говнище полное если пытался сделать похожими на то
> что в небе вообще не похоже ниразу, + никакой информации в изучениях что открывает зачем и как,
> в таумкрафте там несколько етапов изучения в некоторых нужны предметы из матрицы и т.д + куча
> информации во вкладке изучения что и зачем написано + он красивеё раз в 1000 чем то что сделал
> ты, короче нужен реально хороший план, лучше сделать общий план по атласу где будут просто
> системы и делать под каждый лиф планы если лиф плану нужны ещё суб лифы так и писать и делать
> суб лиф, короче я хочу что-бы ты именно долго думал на этим что-бы говно не получалось"

Four demands: **(1)** the icons are not the objects as they appear in the sky; **(2)** an entry
carries no information about what it opens, why, or how; **(3)** research has no stages and no
physical-item cost; **(4)** it is far less beautiful than Thaumcraft.

---

## 1. What is actually wrong, read out of the code rather than inferred from the complaint

Every line in this section was checked against the current source this session. None of it is
recalled, and none of it is a restatement of the complaint.

### 1.1 The icon and the sky object are two unrelated pictures (demand 1)

| | The sky | The atlas icon |
|---|---|---|
| Source | `shaders/core/astronima_nebula.fsh` | `tools/textures.py` `build_atlas_icon_emission()` |
| Silhouette | radius perturbed by low-frequency `fbm` of the polar angle — the edge genuinely billows | a perfect circle |
| Interior | 4-octave `fbm` turbulence at scale 3 plus wisps at scale 8 | a smooth `(1-d)^1.6` falloff, nothing else |
| Colour | two real families, H-α `(0.92,0.30,0.38)` and [O III] `(0.26,0.78,0.72)`, chosen **per pixel** by an independent noise field so they read as separate regions | one flat runtime tint over pure white |
| Core | the Trapezium's exciting star, `0.8 + 0.2·sin(0.4t+3)` | a second, brighter `_radial_glow` |
| Motion | drift `(0.14t, 0.09t)` through every noise field | a whole-icon brightness "breath" |

They do not share a single line of maths. Round 2's fix ("real baked art, not `SDFRectTexture`")
was correct as far as it went and stopped one step short: the art became *baked*, but it was
**newly invented art of the same object**, not the object's own appearance drawn a second way.

Two further facts that matter for the fix:

- **The sky itself is per-`Kind`, not per-object.** `AsteroidSkyRenderer.collectNebulaMarkers`
  picks a pipeline by `placement.kind()` and passes colour `0xFFFFFF` with no per-object uniform at
  all. `ANDROMEDA_GALAXY` and `M32` are pixel-identical in the sky today. So an icon that is
  per-`Kind` is *faithful* — but the sky is also, right now, poorer than the data it has.
- **The icon is drawn at 14 px** (`AtlasUi.ICON_SIZE`) from 32 px art. No amount of fidelity in the
  source survives that. Whether an object can look like itself in the atlas is decided by the
  surface's size before any art question is reached — which is why that was the first thing asked
  and answered (§7.1) rather than assumed a fourth time.

### 1.2 There is nothing for an entry to say, because a claim genuinely opens nothing (demand 2)

`AtlasUi.claimInfoPane` renders a title row and then one line per required object, reading
`"orion_nebula - identified"`. `objectInfoPane` renders the kind name and the sentence *"Not yet
captured. Point your telescope this way and take a reading."* That is the whole content of the
research interface.

This is not laziness in the pane. It is honest: **there is nothing else true to show.** Checked
directly:

- `CraftingTree` has no gate of any kind on research. No recipe anywhere is gated on a claim.
- `progression.Unlocks` is granted only by `UnlockTriggers.ORE_UNLOCKS` — holding a claim grants
  nothing.
- `astra-research.md` §7.2's two guards (`ResearchReachabilityTest`, `ResearchCoverageTest`) do not
  exist.

So "what does this unlock" has no answer to print. **Demand 2 cannot be fixed in the interface
layer at all** — the interface is faithfully reporting an empty model. This is the single most
important finding in this document, and it is why the entry-content system and the progression
system below are two systems rather than one pane rewrite.

### 1.3 Two designed mechanics are saved, synced, and never written to (demand 3's neighbourhood)

Rule 87 again, twice more, both found by grep this session:

- `ResearchState.openedBranches` — a real field with a real codec in `ModAttachments`, and the
  **only** reference to it outside `ResearchState` itself is that codec. §2a's cartography verb
  (opening a branch is an event) is saved state with no writer.
- `NamedSkyObjects.requiredLensTier` / `reachableWithLensTier` — **zero consumers.** §2b's lens gate
  exists as data and as a pure predicate, and nothing anywhere calls it. No lens item is registered.

### 1.4 The surface is a 430 × 210 card, and Thaumcraft's is the whole screen (demand 4)

`AtlasUi` builds a 90 px rail beside a fixed 340 × 210 baked panel. Thaumcraft's research browser
is full-screen: a pannable, zoomable field of nodes on a 24-px grid behind a fixed ornate frame,
with entries opening as a two-page spread over it.

A research tree that lives in 312 × 182 drawable pixels cannot read as majestic no matter how the
nodes are drawn. This is structural, not decorative, and it belongs in the plan before any pixel
question.

### 1.5 No screen in the mod makes a sound for anything the player does in it

`ModSounds` registers eight music tracks and nothing else. Two research *outcomes* do play sounds —
`ClaimResolvePayload` and `SpectrumDecodeAttemptPayload` both fire `PLAYER_LEVELUP` on success and
`VILLAGER_NO` on failure — but those are **world sounds played by the server at the player's
position**, audible to bystanders, not interface sounds. Grepping `SoundEvents.` across
`client/` returns nothing at all: no screen in Astronima makes a sound for opening, closing,
navigating, hovering or clicking anything.

Thaumcraft's book plays `page` on every turn, `write` when a stage completes, and `clack` on every
tab. Verified against the decompiled 1.26 sources (rule 2): `SoundEvents.BOOK_PAGE_TURN`,
`BOOK_PUT`, `UI_BUTTON_CLICK` and `AMETHYST_BLOCK_CHIME` all exist, so this costs no new assets.

### 1.6 The catalogue is seven nodes

Five objects (`NamedSkyObjects.ALL`) and two claims (`Claims.ALL`). Thaumcraft's Fundamentals tab
alone is larger. **No visual work makes a seven-node tree impressive.** §7 records what the existing
model could honestly carry instead, and it is a decision for the user rather than a thing to assume.

---

## 2. Research done this session, first-hand

Round 3 said the previous round's research was too shallow. It was: it was read off wiki summaries.
This pass went to the source.

### 2.1 The actual data schema of a Thaumcraft 6 research entry

From `Azanor/thaumcraft-api`, `research/_example.json.txt` and `research/ResearchStage.java` — the
mod author's own documented schema, not a wiki's description of it.

An entry carries `key`, `name`, `icons` (**an array — cycled at one-second intervals**), `category`
(which tab), `parents`, `siblings`, `meta`, `location`, `reward_item`, `reward_knowledge`, an
ordered `stages` array, and an `addenda` array.

A **stage** carries:

| Field | Meaning |
|---|---|
| `text` | the prose page for *this stage* — the entry's text changes as you progress |
| `recipes` | recipe widgets displayed on the page |
| `required_item` | items you **hand in**; they are consumed |
| `required_craft` | items you must merely have crafted/own; shown as an image, **not consumed** |
| `required_knowledge` | `THEORY;CATEGORY;n` / `OBSERVATION;CATEGORY;n`, consumed |
| `required_research` | other entries; a non-entry key shows as `?` with its own localisation |
| `warp` | the price of completing this stage |

`parents` accepts `SOMETHING@3` — *unlock this entry when the parent reaches stage 3*, not when it
completes. The dependency graph is **stage-aware**. A `~` prefix means "depend, but draw no line".

`addenda` are **pages that appear later**, once a secondary condition is met — extra knowledge about
an entry you already completed, arriving because you learned something else.

`meta` flags are `ROUND`, `SPIKY`, `HEX`, `HIDDEN`, `REVERSE`, `AUTOUNLOCK` — the node's **shape**
is authored per entry and encodes what kind of thing it is.

### 2.2 The actual rendering, read from decompiled TC6 source

Read from a third-party mirror of the decompiled 1.12 source
(`TheDarkTower314/Thaumcraft-6-Source-Code`, `client/gui/GuiResearchBrowser.java` and
`GuiResearchPage.java`), for design study. Nothing is copied; what follows is the list of devices,
with the numbers, so this plan can argue about technique instead of vibes.

**The browser (the tree):**

- **Two-layer parallax.** The category background is drawn at half the pan offset (`locX / 2.0`) and
  an optional second background at two-thirds (`locX / 1.5`). The field has depth because two layers
  move at different rates under the same drag.
- **Pan and zoom** over a 24-px node grid, inside a **fixed frame** drawn *after* the field, from
  22-px edge and corner tiles, so the content slides under a border that never moves.
- **A node is a composite**, not a shape: a 32 × 32 plate sprite chosen by `meta` (round / square /
  hex, each with a separate HIDDEN variant), an optional SPIKY overlay on top of it, the 16 × 16
  icon, and up to two 16 × 16 badges drawn at half scale in the corners (one for "there is research
  to do here", one for "there is an unread page here").
- **State is brightness, not hue.** Complete → `1.0`. Available now → `sin(t mod 600ms / 600 · 2π)
  · 0.25 + 0.75`, i.e. a **600 ms pulse between 0.5 and 1.0**. Prerequisites unmet → flat `0.3`.
  Not yet reachable → `0.1` **and drawn greyscale**.
- **Icons animate.** If an entry's icon texture is a vertical strip (`h % w == 0`), it is played as
  an animation at **150 ms per frame**. Multiple icons cycle at **1000 ms** each.
- **Lines** are drawn between an entry and each parent, with arrows, at 0.6 grey when the parent is
  known and 0.2 when it is not — and not at all when the entry itself is not visible.
- `clack` sound on every tab click.

**The entry page:**

- A **two-page spread** over a dimmed screen: the book texture drawn at 1.3× scale, then pages
  `page` and `page+1` laid out as 140-px columns with a 152-px stride.
- **Page 0 opens with the title**, centred, sandwiched between two 96 × 4 rule sprites, auto-shrunk
  if it overruns. Body content is an interleaved stream of wrapped text lines and centred, scaled
  images.
- **Recipe bookmarks** stick out of the right edge as tabs and slide when hovered; clicking one
  swaps the spread for that recipe.
- **The requirement block** is drawn on page 0 only, and only while the stage is incomplete: four
  labelled rows (research / obtain / craft / knowledge), each a row of icons with a 10 × 10 tick
  sprite over the satisfied ones and a tooltip on each.
- **The Complete button** (64 × 12) is drawn **only when every requisite is met**, and during the
  transition it is replaced in place by a "hold" label rather than vanishing.
- The page **re-parses itself every 250 ms during a transition and every 2 s otherwise** — ticks
  appear while you are looking at the page, without reopening it.
- **Page-turn arrows bob**: `sin(ticksExisted / 3) · 0.2 + 0.1` applied to their scale. Side tabs
  slide out 3 px on hover.
- Sounds: `page` on every turn (0.66–0.7 volume, pitch 0.9–1.1), `write` when a stage completes,
  `clack` on buttons.

**What is worth taking, and what is not.** Taken: information architecture (shape = mechanism,
brightness = your state, stage-aware dependencies, requirement rows with live ticks, an entry whose
text changes per stage, addenda), and the *technique* list above (parallax, composite nodes, fixed
frame over a panned field, animated icons, sound on every action). Not taken, and refused again:
parchment, hex grids, aspect glyphs, wizardry of any kind. This tier's identity is real astronomy.
Round 2 got that right and it does not reopen.

### 2.3 What LDLib2 can actually do, re-verified

Read from the sources jar (`ldlib2-neoforge-26.1-26.1.2.36-sources.jar`) this session.

- `ShaderTexture`'s constructor body is `// todo`. **Confirmed still a stub.** Any design resting on
  a live fragment shader inside the GUI is dead.
- **`AnimationTexture` is fully implemented, and was not known to the previous rounds.** It blits a
  cell out of a square sprite-sheet grid: `setCellSize(n)` for an n × n grid, `setAnimation(from,
  to)` for the frame range, `setAnimation(ticksPerFrame)`, plus `setColor` tint, and it is a
  `TransformTexture` so scale and rotation still work. Frames advance on game ticks. **This makes a
  baked animated node icon a first-class, supported thing.** (Read from source, not yet run.)
- `SpriteTexture` carries `spritePosition` + `spriteSize` (an arbitrary sub-rect of an image) and
  nine-slice `borderLT`/`borderRB`. So a frame can also be chosen by our own clock rather than the
  game tick — which is what per-object animation phase needs — and a nine-slice frame can be drawn
  at any size from one small texture.
- `GuiTexture.of((context, x, y, w, h) -> …)` hands a lambda the raw `GUIContext`, which exposes
  `fill`, `fillTriangle`, `blit` with explicit UVs, `fillRoundedRect`, `borderRoundedRect`,
  `enableScissor`, and `postRendering`. Arbitrary curves and routed lines are drawable without any
  shader.
- **`GraphView` is a fully implemented pan/zoom canvas, and was not known to the previous rounds
  either.** `contentRoot` + `addContentChild` for a transformed child layer; drag-to-pan and
  wheel-to-zoom handlers built in; `minScale`/`maxScale` clamped inside `setScale`;
  `setOffsetX`/`setOffsetY`/`setScale` for a programmatic camera ("focus this node");
  `setOverflowVisible(false)` clipping; a configurable grid; and a memoised `getLod()` for
  level-of-detail. **This is the atlas field, already written** — see
  [astra-atlas-s4-navigation.md](astra-atlas-s4-navigation.md) §4, including why `CodexBlocks`'s
  own prior rejection of it (wheel conflict with a parent `ScrollerView`) does not apply to a
  top-level surface.
- `DrawerHelperClient.drawLines` is the real line primitive `WireElement` ultimately calls, and
  `CodexBlocks`'s `RecipeGraph` already draws connector lines with it from resolved
  `getPositionX/Y` — so routed edges between nodes need no new primitive.
- `DynamicTexture.of(supplier)` (per-frame, no tree rebuild), `StyleAnimation` (one-shot only),
  `InterpolatedTexture`, `ScrollerView`, `TextField` all as previously established.
- **The architectural rule survives unchanged: animation never rebuilds the element tree.**
  `AtlasUiRebuildGuardTest` stays.

Sources for §2.1/§2.2: [Azanor/thaumcraft-api `_example.json.txt`](https://github.com/Azanor/thaumcraft-api/blob/master/research/_example.json.txt),
[`ResearchStage.java`](https://github.com/Azanor/thaumcraft-api/blob/master/research/ResearchStage.java),
[TheDarkTower314/Thaumcraft-6-Source-Code `GuiResearchBrowser.java` / `GuiResearchPage.java`](https://github.com/TheDarkTower314/Thaumcraft-6-Source-Code).
The wiki facts round 2 established ([Thaumonomicon (TC6)](https://ftb.fandom.com/wiki/Thaumonomicon_(Thaumcraft_6)),
[Research (TC4)](https://thaumcraft-4.fandom.com/wiki/Research)) are unchanged and not re-derived.

---

## 3. The five systems

The Atlas is not one screen with problems. It is five systems that have never been separated, which
is why each round fixed one and shipped the others unchanged.

```
                    ┌──────────────────────────────────────────┐
                    │  S3  RESEARCH PROGRESSION                │
                    │  stages, requirements, unlocks           │
                    │  (the model. Owns what is true.)         │
                    └───────────────┬──────────────────────────┘
                                    │ supplies facts to
   ┌────────────────────┐   ┌───────▼──────────┐   ┌────────────────────┐
   │ S1  DEPICTION      │   │ S2  ENTRY        │   │ S4  NAVIGATION     │
   │ one look for an    │──▶│ CONTENT          │◀──│ tabs, field, entry │
   │ object, sky+atlas  │   │ what a page says │   │ routing, back, find│
   └────────────────────┘   └──────────────────┘   └─────────┬──────────┘
                                    ▲                        │
                                    └────────────────────────┤
                                  ┌──────────────────────────▼──────────┐
                                  │ S5  PRESENTATION                    │
                                  │ frame, plates, motion, sound        │
                                  └─────────────────────────────────────┘
```

---

### S1 — Object depiction: one look, everywhere

**Answers demand 1.**

**Responsible for:** there being exactly *one* description of what a celestial object looks like,
and every surface in the game rendering that one description. The sky dome, the atlas chart node,
the entry page's header image, and any future HUD or JEI icon must all be the same object.

**Owns:** the appearance model per `NamedSkyObjects.Kind` (silhouette, interior structure, colour
families, core, motion); its GPU renderer (the existing `.fsh` files); its CPU renderer (the port in
`tools/textures.py`); the baked sprite sheets; and the guard that stops the two renderers drifting
(rule 46 — this is the exact class of bug that rule exists for).

**Must not own:** where a node is positioned (S4), what state it is in (S3), or the plate/badge
furniture drawn around it (S5). S1 draws the object; S5 draws the node the object sits in.

**The refusal.** The lazy version of S1 is "draw nicer icons" — a third generation of separately
authored art that resembles the shaders more closely than the second generation did. That is
exactly what round 2 did to round 1, and it fails the same way: two pictures of one object,
maintained by hand, free to drift the moment either is tuned. **The plan is not that.** S1's
deliverable is a *shared model with a mechanical guard*, so that "the icon does not look like the
sky" becomes a build failure rather than a matter of taste.

**Leaves:**

| Leaf | Size | Notes |
|---|---|---|
| **S1a** — the appearance model, the port, and the drift guard | one honest pass | The model per Kind; `.fsh` refactored to name its constants; the Python port; a constants-and-structure scan asserting the two agree, in the shape `ControlWiringTest` already uses. |
| **S1b** — baked animated sheets, three sizes | one honest pass | N-frame sheets per Kind per state at chart size (24–32 px drawn from 64 px art, per §7.1), entry-header size, and the "postcard" size. Driven by `AnimationTexture` or a clock-driven `SpriteTexture` sub-rect. |
| **S1c** — per-object honesty, and the sky improved by it | **too big — needs sub-leaves** | Making a depiction depend on the object's own real facts (M32 has no H-α, so no pink; Andromeda does) means a per-object parameter, which means changing the sky renderer's uniforms as well as the icons. That is two builds: the parameterisation (S1c-1) and the sky's own use of it (S1c-2), which also closes round 1's leftover "на скайбоксе тоже маловато анимаций". |

**The one thing worth a client session before committing.** There is a strictly better version of
S1: draw the atlas node with the *real sky pipeline* into the GUI, so the two are the same pixels by
construction and no port exists to guard. It is not chosen, because MC 1.26's GUI is a deferred
render-state system and the sky pipelines want their own render pass, and rule 50 exists because
this project has already shipped a shader drawing past the geometry carrying it. It is worth a short
`runClient` spike before S1a's port is written, because if it works the port disappears; if it does
not, S1a is already the fallback. **Named as a decision, not scrambled toward later.**

**What no gate can prove:** whether a 24-px nebula reads as a nebula. Eyes only.

---

### S2 — Entry content: what a page actually says

**Answers demand 2's second half** ("куча информации во вкладке изучения что и зачем написано").

**Responsible for:** every node in the atlas — object, claim, spectral line, instrument — having a
real page: prose in plain language, a real picture, what it wants, what it gives, what it leads to,
and links to related entries; in English and Russian; with progressive disclosure so that facts you
have not earned are visibly withheld rather than absent.

**Owns:** the content model (structure from the model, prose from authored files); the authoring
format; the renderer inside the atlas; the written content itself; and the coverage guard.

**Must not own:** the *truth* of what a claim unlocks — that is S3's model, and S2 renders it. A
page must never be able to state an unlock the model does not grant. This is rule 46 arriving
through the door round 2 walked through: a design doc confidently describing code that did not
exist.

**The key reuse, and why it is not a shortcut.** `client/codex/CodexMarkup` already parses
headings, paragraphs, bullets, callouts, rules, tables, **images with captions**, **recipe widgets**,
inline item icons, page links, calculators, and — decisively — `Block.Locked(unlockId, inner)`,
which is progressive disclosure already built and already read by `progression.Unlocks`.
`CodexBlocks` already renders all of it, including a real crafting grid with item slots.
`assets/astronima/codex/**` already carries `.md` and `.ru.md` side by side. Reinventing this for
the atlas would be a second content system to keep in sync — rule 30's whole class of failure,
adopted deliberately.

**The split that keeps a page from lying:** prose comes from authored markdown; **structure comes
from the model** — the stage list, the requirement rows, the tick marks, the unlock list and the
"what wants this object" list are all generated by walking S3's registry, never authored. Rule 48:
a data-driven model is a fact to read, not a relationship to assume.

**Leaves:**

| Leaf | Size | Notes |
|---|---|---|
| **S2a** — a session-free block renderer both screens share | one honest pass, with real regression risk | `CodexBlocks.renderPage` takes a `CodexUi.Session`. Lifting it is a refactor of a shipped, working screen; the codex must be proven unchanged afterwards. |
| **S2b** — the entry spread's own composition | one honest pass | The two-page spread (§7.2): header (S1's big depiction + title + kind between rules), authored prose paginated into columns, model-generated stage/requirement/unlock sections, recipe bookmarks, links. |
| **S2c** — the writing | **too big — needs sub-leaves, and it is content, not code** | ~25 entries (§7.3), each needing real prose, the plain-language gloss rule, and a Russian counterpart. Split by branch: **S2c-1** The Sky (objects, Sun, Moon, scheduled events), **S2c-2** Understanding (claims, and one text per stage — §2.1's entries change their text as they progress), **S2c-3** The Lines, **S2c-4** Instruments. Any one of these is a session's work on its own, and S2c-3 should lift from `codex/spectroscopy/lines.md` rather than write a second account of the same physics. |
| **S2d** — the coverage guard | small, and it should land first | Every node has a page; every page's referenced item, recipe, claim and object exists; every page has an RU counterpart; no page is empty; no unlock named in prose that the model does not grant. Rule 29/30 shape. Written before S2c so that "no information" is a red build, permanently. |

**What no gate can prove:** whether the prose is *good*. A guard can prove a page exists, is
non-empty, is translated, and names only real things. It cannot prove it is worth reading.

---

### S3 — Research progression: stages, real costs, and what a claim gives

**Answers demand 3, and demand 2's first half** ("что открывает").

**Responsible for:** a claim being an ordered sequence of stages rather than a binary; each stage
naming what it requires and what it grants; requirements including **physical items**, some
consumed and some merely owned; completion being an explicit act with a visible result; and every
claim provably opening something.

**Owns:** the claim/stage/requirement model (MC-free, in `sim/magic`); requirement evaluation; the
completion payload and its server-side validation; the item cost; the unlock plumbing into
`progression.Unlocks`; the `CraftingTree` research gate; and both guards §7.2 of the parent designed
and nobody built.

**Must not own:** how any of it is drawn.

**The refusal.** The lazy version of S3 is a counter: "stage 2 of 3", with the stages being nothing
but "identify one more object". That is the current binary wearing a progress bar, and it would
satisfy the letter of demand 3 while changing nothing a player does. **A stage must ask for
something a player does not already have to do.** The shape that earns it, from §2.1: one stage is
*observation* (identify the evidence), one is *instrumentation* (own or build the thing the next
step needs — Thaumcraft's `required_craft`, not consumed), one is *commitment* (hand something in,
consumed, and receive the unlock). Which items, per claim, is a leaf decision and a real design
pass, not a number picked here.

**The load-bearing dependency: this is what makes S2 possible.** Until a claim grants something, an
entry has nothing to say about what it opens, and §1.2 stands. Two unlocks are already designed and
waiting: §2b's upgraded lens (whose whole point is that completing the first claim opens the second
branch) and §2c's narrowband filters. Neither exists as an item.

**Leaves:**

| Leaf | Size | Notes |
|---|---|---|
| **S3a** — the stage and requirement model | one honest pass | `Research.Claim` gains ordered stages; a requirement is a closed set of kinds (identified object / owned item / consumed item / held claim); evaluation is a pure function. Exhaustively testable, MC-free. |
| **S3b** — the saved shape, versioned | small but **rule 5 and rule 60 both apply** | `ResearchState` gains per-claim stage progress. This changes a record every existing save already has. Fixture test, version bump, migration. Named separately so it is not done casually inside S3a. |
| **S3c** — the completion verb and the item cost | **too big — needs sub-leaves** | S3c-1: the Complete action, its payload, server-side re-validation of the inventory, consumption, and the honest failure path (rule 18) — in the atlas, from the inventory, per §7.4. S3c-2: which items, per claim, per stage, and which are consumed versus merely owned (§2.1's `required_item` / `required_craft` split). |
| **S3d** — unlocks and the rule-6 gate | **too big — needs sub-leaves** | S3d-1: `Unlocks` granted from research, and the two guards (`ResearchReachabilityTest`, `ResearchCoverageTest`) — **these land before the first gated recipe, per the parent's own §7.2**. S3d-2: the `CraftingTree` gate itself plus JEI pointing a gated recipe at the claim that opens it. S3d-3: the first real unlocks — the tier-2 lens and the narrowband filters — which are new items with recipes, models and reachability of their own. |
| **S3e** — the two mechanics that are saved and never written | one honest pass each | `openedBranches` (§2a cartography) and `requiredLensTier` (§2b). Both are rule-87 shapes sitting in the codebase right now. S3e may be deferred, but it must not be *forgotten*, and the deferral must be written into the parent's phase table rather than left implicit. |

**What no gate can prove:** whether the stages feel like research or like a checklist.

---

### S4 — Navigation: the shape of the whole thing

**Answers demand 4's structural half.**

**Responsible for:** how a player moves through the atlas — what tabs exist, what a tab's field
looks like, how a node is selected, how an entry opens and closes, the back stack, search, pan and
zoom, and how the sky chart and the dependency tree coexist.

**Owns:** the screen shell, the tab model, node layout per tab, selection and routing state, and the
split of `AtlasUi` into files (it is 1197 lines today and every system above adds to it; the codex's
own precedent is two packages, ten files — parsing in `client/codex/`, screen in `client/screen/` —
and that precedent should be followed rather than rediscovered).

**Must not own:** what a node looks like (S1, S5) or what its page says (S2).

**The resolution of a real contradiction between the two previous plans.** [astra-research.md](astra-research.md)
§2 insists node position is *given* by the real sky and a map that rearranges its territory is not a
map. [astra-atlas-redesign-v2.md](astra-atlas-redesign-v2.md) §4 insists the tree must be laid out by
dependency depth, and a sky-positioned chart structurally cannot do that. Both are right, and the
argument only exists because there is one field. **Thaumcraft's own answer is tabs** — seven
categories, each its own field. Here: *The Sky* is a real chart at real positions; *Understanding*
is a real dependency tree; *The Lines* and *Instruments* are catalogues. Nothing has to pretend to
be the other, and selecting a claim can still highlight its objects on the chart.

**Leaves:**

| Leaf | Size | Notes |
|---|---|---|
| **S4a** — the shell and the surface | one honest pass, and it is the prerequisite for most of the rest | The full-screen shell (§7.1); the fixed frame; the four-tab column (§7.3); the split of `AtlasUi` into files, following the codex's two-package precedent. Everything else in S4 and S5 is sized by this leaf. |
| **S4b** — the field: pan, zoom, clip, and hit-testing | one honest pass | One declared box per node driving draw, hover, tooltip and click (rules 20, 23, 27), correct under pan and zoom — which is where that rule usually breaks. |
| **S4c** — the chart tab | **too big — needs sub-leaves** | S4c-1: the all-sky projection decision (§14's open question 1, still open, and the parent says decide it with a drawing not prose). S4c-2: the real backdrop — the parent's §6.1 wants the galactic band and starfield projected from the same sources the sky draws from, baked on the CPU because §2.3's `ShaderTexture` stub leaves no other path. S4c-3: what moves — drift, the observation window, scheduled events. |
| **S4d** — the three catalogue tabs | one honest pass each for layout, but **the roster itself is S2c/S3d's** | Understanding lays out by dependency depth with stage-aware edges (`@stage`, per §2.1) and lines only to known parents; The Lines and Instruments are catalogues, laid out by a stable ordering rather than by depth. |
| **S4e** — entry routing | one honest pass | Open the spread, close it, page forward and back, the back stack across entries, search, and deep links in from the codex and from JEI. |

**What no gate can prove:** whether the tab split reads as one book or as four screens.

---

### S5 — Presentation: why it is beautiful

**Answers demand 4.**

**Responsible for:** the frame, the layered backdrop, the node furniture, type, palette, the motion
roster, transitions and sound — the shared kit every other system draws through, so that the atlas
reads as one designed object rather than five systems in a box.

**Owns:** the node plate/badge system, the parallax backdrop, the frame, the transition and motion
roster (extending `AtlasMotion`, which is already the right shape), and the sound roster.

**Must not own:** any decision. Rule 25: a screen may draw, it must not decide.

**The refusal.** The lazy version of S5 is "add more animation" — which is precisely what round 1
asked for, round 1's build delivered, and round 3 still called ugly. Motion is not beauty. The
devices in §2.2 are beautiful because they carry *information*: the pulse means "you can do this
now", the badge means "there is something unread here", the parallax means "this field has depth
and you are moving through it", the tick means "that requirement is met, just now, while you
watched". **Every entry in S5's roster must name what it tells the player.** A motion that tells the
player nothing gets cut, by rule 32's logic applied to animation.

**Leaves:**

| Leaf | Size | Notes |
|---|---|---|
| **S5a** — the frame and the layered backdrop | one honest pass | Two layers at different pan rates; `_gilt_frame` already generates the frame this needs; the backdrop the user likes is regenerated by its own existing generator at whatever size S4a chooses, so it is the same picture, not a different one. |
| **S5b** — node furniture | one honest pass | Plate shape = mechanism, brightness = your state (the four-way scheme, with §2.2's real numbers as the starting point per rule 41), corner badges for "has work" and "has unread page". This is where `ClaimProgress` finally gets a visual language instead of a coloured diamond. |
| **S5c** — motion and sound roster | one honest pass | Every entry states what it tells the player. Sound from vanilla events verified present in 1.26 (§1.5). |
| **S5d** — the transitions | one honest pass | Open, tab change, entry open/close, page turn, stage completion. The stage completion is the payoff moment and deserves the most of the budget. |

**What no gate can prove: any of it.** This is stated in every leaf, and it is the honest reason
three green builds were rejected. The only proof available is a `runClient` session and the user's
eyes, and this plan will say so rather than implying otherwise.

---

## 4. Rule-10 table — the Atlas as a whole

Per-leaf tables live in the leaves; this is the system's own.

| | |
|---|---|
| **Does what** | Turns the research model into a place: a book of the sky where every object and every piece of understanding is a real entry with a real page, a real cost, real stages, and a real reward — and where an object looks the same as it does through the telescope |
| **Player does what** | Opens the atlas; picks a tab; pans a field of nodes; clicks any node, known or not, and always gets a page; reads what it is, what it wants and what it opens; goes and does the observation, the decode, or the build the current stage asks for; hands in what it asks for; presses Complete and watches the entry change |
| **Player sees what** | Their own sky as a chart, and their understanding as a tree; nodes that look like the things they are; a page whose text changes as they progress; requirement rows whose ticks appear while they watch; and a recipe that was greyed out becoming craftable because of a claim they now hold |
| **Learns it how** | The page itself, in plain language, with every jargon term glossed in the next clause; the node's own shape and brightness before a word is read; JEI pointing a gated recipe at the claim that opens it |
| **Fails how** | A stage whose requirements are unmet has no Complete button and says which row is short. A hand-in that would fail is refused server-side with a plain reason, consuming nothing (rule 18). A claim resolved wrongly stays drawn as refuted (unchanged, §4.1 of the parent) |
| **Proven how** | Content coverage (S2d), progression reachability and coverage (S3d-1), the depiction drift guard (S1a), the rebuild guard (unchanged), the save fixture (S3b) — **and nothing at all about whether it looks good, which is stated in every leaf rather than implied away** |

---

## 5. Order, and what depends on what

1. **S4a** first. The surface is decided (§7.1) but not built, and it fixes S1b's art sizes and
   S5a's backdrop size; building art before the shell exists is deciding those by accident, which is
   exactly how the 14-px icon happened.
2. **S3a + S3b + S3d-1** next, before any entry-content work. Until a claim grants something, S2 has
   nothing true to print, and §1.2 stands.
3. **S1a** in parallel with the above — it touches shaders and Python, not the screen.
4. **S2d** before **S2c**. The guard first, so emptiness becomes a red build before the writing
   starts rather than after.
5. **S5** last per leaf, but its roster is written first, because "what does this motion tell the
   player" is a design question, not a polish pass.

Nothing here is a phase table with dates. The parent's §12 phase table gets updated once the leaves
exist and their sizes are real.

---

## 6. Refused, and why

- **A third generation of hand-authored icons.** §S1's refusal. The problem is two pictures of one
  object, not the quality of the second one.
- **A live fragment shader in the GUI.** `ShaderTexture` is a stub (§2.3), re-verified.
- **Thaumcraft's costume.** Parchment, hex grids, aspect glyphs, wizardry. Unchanged from round 2,
  and not reopened.
- **A progress bar as "stages".** §S3's refusal.
- **Rearranging the sky chart by dependency depth.** Refused twice already; §S4's tab split means it
  never has to be considered again.
- **Motion for its own sake.** §S5's refusal. Round 1 asked for animation, got animation, and round
  3 still called it ugly.
- **A claim that unlocks nothing.** Rule 32 applied to progression: a claim the player is right to
  ignore is worse than no claim. `ResearchCoverageTest` makes this a build failure.

---

## 7. Decisions taken — recorded, and reopenable

Four things could not be read out of the source, because they are taste rather than fact. Each was
put to the user with a recommendation, and the instruction back was to proceed — so each is recorded
here as **taken**, with its consequences spelled out, rather than left as an open question the leaves
would each answer differently.

**Any one of them can still be reversed, and now is when that is cheap.** Each subsection names what
it chose *over*, so disagreeing means naming the alternative rather than starting again. What must
not happen is a leaf quietly re-deciding one of these mid-build: that is how a plan tree stops
agreeing with itself.

### 7.1 The surface is full-screen and pannable

A fixed frame around the whole screen; the node field pans and zooms under it. Chosen over keeping
the 430 × 210 card and over a merely-larger card.

**Consequences, so they are not discovered later:**

- The backdrop the user likes stays the backdrop the user likes: `build_atlas_panel` is the same
  generator, invoked at a larger size. It is the same picture, not a replacement — and this is
  exactly why the honest move is regeneration rather than a new painting. (S5a.)
- The backdrop stops being one image and becomes **two layers at different pan rates** (§2.2's
  parallax). `build_atlas_panel` currently composites gradient, band, three glows, starfield,
  vignette and frame into one PNG; it has to be split so the star layer and the nebulosity layer can
  move independently. That is a real change to a generator whose output is guarded
  (`GuiArtFreshnessTest`), not a resize.
- Node art can be 24–32 px drawn from 64 px sheets, which is the size at which S1's whole argument
  becomes possible. Before this decision the icon question was unanswerable.
- Pan and zoom mean hit-testing under a transform — historically where rule 20/23/27's
  one-box-drives-everything discipline breaks. S4b exists for that alone.

### 7.2 An entry opens as a two-page spread over the field

Thaumcraft's actual shape, and the thing round 3 compared the atlas to. Chosen over a third pane
beside the chart, and over doing both.

**Consequences:**

- [astra-research.md](astra-research.md) §5's three-pane layout is **superseded for the entry**, and
  this document says so plainly rather than leaving two designs of record. The rail survives as the
  tab column (§7.3); the chart survives as one tab's field; the "right pane" becomes the spread.
- The spread needs page-breaking: content is paginated into 140-px-wide columns, which means the
  renderer must measure and split, not just stack. `CodexUi` today scrolls instead of paginating, so
  **S2a's shared renderer cannot simply be lifted — it gains a pagination mode.** Named now.
- Page turns get a sound and an animation, and both are free (§1.5, §2.2).

### 7.3 Four branches, built entirely from data that already exists

*The Sky* (the five objects, plus the Sun, the Moon and the scheduled events that today have no
player-facing consumer at all), *The Lines* (one entry per `SpectralLine` — its wavelength, its real
colour through `WavelengthColor`, its history, which objects show it, and its filter-token recipe),
*Understanding* (the claims), *Instruments* (telescope, lenses, filters, spectrograph). Roughly
twenty-five entries, no new physics invented. Chosen over growing the sky roster as well, and over
keeping seven nodes.

**Consequences:**

- This is the decision that makes S4's tab split load-bearing rather than merely convenient: four
  branches is four fields, and only one of them is a sky chart.
- `SpectralLine` and the instruments become **first-class nodes**, which they have never been. Their
  content is real and already partly written — `assets/astronima/codex/spectroscopy/lines.md` is a
  good page about exactly this, and S2 should link to or lift from it rather than write a second
  account of the same physics (rule 46, again, in its content form).
- The Sun, the Moon and the six scheduled event kinds getting entries is the first time anything
  makes a player care that they exist — which the parent's §2 named as a gap in its own fourth
  bullet and never closed. (Six `*Schedule` classes exist — Supernova, Comet, PassingBody,
  Occultation, Flare, Impact; an earlier draft of this document said four, and S2c's roster table
  inherits the correction.)
- **The writing is the largest single body of work in this whole plan.** Twenty-five entries × (EN +
  RU) × prose that meets the no-unglossed-jargon rule. S2c is split by branch for that reason, and
  each sub-leaf is a session.

### 7.4 Items are handed in inside the atlas, from the player's inventory

Thaumcraft's own shape: the requirement row shows the items, ticks the ones being carried, and
Complete consumes them. Chosen over building the `plate_archive` station block, and over splitting
read-anywhere / complete-at-the-station.

**Consequences:**

- **No new block.** `astra-research.md` §5's `plate_archive` stays unbuilt, and this document is now
  the reason why — recorded, not silently dropped.
- Research stays portable, which keeps the Celestial Atlas item meaningful as an item.
- The hand-in is a **server-validated action**, not a client one (rule 25/26): the screen shows what
  it believes; the server checks the inventory again and consumes. The failure path — the items went
  missing between the click and the packet — must be the loud one (rule 18).
- Rule 9 does not apply (there is no block holding state), but its spirit does: the requirement row
  has to show what it wants and what you have without opening anything else.

---

## 8. The guard roster, and the mutation each one must be seen to fail (rule 12)

Per-leaf test plans — variants, player behaviours, world events, expected outcome per row, and the
rows deliberately left uncovered — live in the leaves, written **before** their tests. What belongs
here is the cross-system view: which guards this whole plan adds, what each one is actually
asserting, and **the specific mutation that must be planted and watched go red** before the guard is
believed. A guard nobody has seen fail is a guard nobody has verified, and this project has already
shipped a gametest that was never registered and a valve assertion reading a number nothing consumed.

| System | Guard | What it asserts | The mutation that must go red |
|---|---|---|---|
| S1a | depiction drift guard | the GLSL shader and the Python port name the same constants and the same structure per `Kind` | change one constant in `astronima_nebula.fsh` (the H-α colour, or the 0.18 edge-wobble amplitude) and **only** there — the guard must fail. If it stays green it is comparing file existence, not content |
| S1b | `GuiArtFreshnessTest` (exists) | every baked sheet is what the generator draws today | tune a glow radius in `tools/textures.py` without regenerating |
| S2d | `AtlasContentCoverageTest` (new) | every node has a non-empty page; every item, recipe, claim and object a page names exists; every page has an RU counterpart | delete one object's page, and separately point one page at a claim id that does not exist. Both must fail, and they must fail *differently* — one missing page and one dangling reference are different bugs |
| S2d | the no-lying-unlock guard | no page's prose names an unlock the model does not grant | add "unlocks the tier-2 lens" to a claim page whose stages grant nothing |
| S3a | stage/requirement evaluation | exhaustive over the requirement kinds and over met/unmet/partially-met | invert one requirement kind's satisfied test; every kind must have its own case that goes red, or the kinds are not really being checked separately |
| S3b | save fixture (rule 5, rule 60) | a save written before stages exist loads with every claim at stage 0, and a save written after round-trips | hand-edit the fixture's stage map to a claim id that no longer exists and confirm the loader says so rather than silently dropping it |
| S3c-1 | the hand-in is server-validated | the server re-checks the inventory and consumes; a client that lies gains nothing | send a Complete payload for a stage whose items the player does not hold, and confirm nothing is granted and nothing is consumed. **This is the one that matters** — a client-trusted hand-in is a duplication bug, not a UI bug |
| S3d-1 | `ResearchCoverageTest` (§7.2, never built) | every claim unlocks at least one thing, and every unlock is owned by exactly one claim | delete a claim's unlock list |
| S3d-1 | `ResearchReachabilityTest` (§7.2, never built) | every claim and every gated recipe is reachable from an empty world through its gate | gate a recipe on a claim whose evidence needs an object no reachable instrument can capture |
| S3d-2 | `CraftingTree` gate | a gated recipe is craftable **only** after its claim holds | remove the gate check and confirm the loop scenario goes red. If it stays green the test is asserting the claim was held rather than that the gate did anything — rule 13's exact trap, and the parent's §11 already names this mutation |
| S4b | hit-testing under pan and zoom | the box that draws a node is the box that hovers, tooltips and clicks it, at every zoom level | offset the hit box by a few pixels at one zoom level only. A test that only ever checks zoom = 1 will not catch it, which is the point of listing zoom as a variant |
| S4/S5 | `AtlasUiRebuildGuardTest` (exists) | animation never rebuilds the element tree | move one animated value out of a `DynamicTexture` supplier and into a per-tick rebuild |
| S5b | node state → appearance | the four-way state mapping is a pure function, exhaustive over every combination including the impossible ones | make two distinct states map to the same appearance and confirm a real assertion fails, not just a code-review glance |

**Deliberately uncovered, and named rather than skipped:** everything visual. See §9.

**One trap worth stating in advance.** `AtlasUi` extends LDLib2/Minecraft classes and cannot be
loaded by the plain JUnit runner at all — not even to call an unrelated static method. Every guard
above that touches the screen is therefore either a source-text scan (`ControlWiringTest`'s
established pattern) or a test of a pure class the screen delegates to (`AtlasGeometry`,
`AtlasMotion`, `ClaimProgress`). **Which of the two a guard is decides how much it can actually
prove**, and each leaf must say which kind it is writing instead of implying a source scan is a
behaviour test. A source scan that greps for a word is satisfied by prose (rule 33) — so each one
must assert a *structural* fact, the way the round-2 click guard asserts that a listener attachment
is not inside a state conditional.

---

## 9. What this plan cannot prove, stated once, plainly

**No automated gate in this project draws a frame.** Everything about whether the atlas *looks*
right — whether a nebula reads as a nebula at node size, whether the tree reads as a tree, whether
the motion reads as alive or as noise, whether the page reads as worth reading — is a `runClient`
question and can only be answered by the person looking at it.

Three builds passed every gate and were rejected on sight. That is not a testing failure; it is the
limit of what testing here can be. Every leaf plan under this umbrella will carry this sentence, and
none of them will report "done" on a green build alone.
