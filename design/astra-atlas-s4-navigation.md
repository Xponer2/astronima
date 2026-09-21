# Leaf plan — S4: navigation, the shape of the whole thing

Status: **leaf plan, written before code.** S4a, S4b, S4d and S4e are each one honest pass here.
**S4c — the chart tab — is too big and has its own sub-leaf plan:**
[astra-atlas-s4c-chart.md](astra-atlas-s4c-chart.md), which carries S4c-1 (the projection
decision), S4c-2 (the real backdrop) and S4c-3 (what moves).

Parent: [astra-atlas.md](astra-atlas.md) §S4. Answers demand 4's structural half — Thaumcraft is
beautiful partly because its field is the whole screen and its book opens *over* that field; a
430 × 210 card cannot be either.

---

## 1. What exists today, read from the source

- `AtlasUi` is **one file, 1197 lines**, containing the rail, the chart, the panes, the node
  drawing and the wiring. Every system above it (S1's sheets, S2's spread, S5's furniture) adds
  to it. The precedent for splitting already exists in this codebase and is accurate as follows:
  the codex's *model and parsing* live in `client/codex/` (`CodexBook`, `CodexLoader`,
  `CodexMarkup`, `CodexPage`, `CodexReveal`) and its *screen* lives in `client/screen/`
  (`CodexUi`, `CodexBlocks`, `CodexLinkPreview`, `CodexNav`, `CodexStyle`) — two packages, ten
  files, one book. That is the shape to follow, not a five-file claim about one package.
- `AtlasGeometry` is the MC-free pure-geometry class the plain JUnit runner can load
  (`projectedPixel`, `Segment`, the claim-stroke segmentation) — and it is **card-relative**: it
  maps a normalised position into a fixed panel. It has no camera, because today's chart has
  none.
- Navigation verbs that exist today: click a node, its pane swaps in the fixed card. There is no
  back stack, no search, no pan, no zoom, no tabs. Round 2's fix — every node clickable in every
  state — lives in the wiring and must survive everything below.

## 2. The contradiction this leaf exists to resolve, with both sides quoted

[astra-research.md](astra-research.md) §2: **"the tree is the sky"** — node position is *given*
by the real sky; a map that rearranges its territory is not a map.
[astra-atlas-redesign-v2.md](astra-atlas-redesign-v2.md) §4: the tree must be laid out by
**dependency depth**; a sky-positioned chart structurally cannot do that.

Both are right, and the argument only exists because both were fighting over one field. The
resolution is the four-tab split (umbrella §7.3): *The Sky* keeps real positions and is therefore
still a map — §2's law survives verbatim as that tab's law; *Understanding* lays out by depth and
never pretends to be the sky; *The Lines* and *Instruments* are catalogues and do not pretend
either. Selecting a claim highlights its evidence objects on the chart, which is the one thing
that keeps the four fields reading as one book.

## 3. S4a — the shell, the surface, and the split

**The shell** is a fixed frame around the whole screen with the field moving under it — §7.1's
decision. Frame drawing and layering are S5a's; S4a owns the *geometry*: where the frame's inner
rect is, that the tab column hangs on its left edge, that the spread (S4e/S2b) is a fixed book
frame centred over the dimmed field, and that **everything inside the frame is in field
coordinates and everything on it is in screen coordinates** — declared once, in one place.

**The sizes this leaf fixes, because four other leaves bake to them** (first-tuning numbers, rule
41 — each stated as what the player experiences, all movable in playtesting without touching the
model):

- Chart nodes draw at **24–32 px from 64 px art** (S1b's sheets are already sized to this);
  entry headers show the same sheet at **~96–128 px**; the "postcard" size S1b names is the
  spread's inline image.
- The spread's columns take Thaumcraft's measured starting numbers — two columns of **140 px**
  at a **152 px stride**, the book frame drawn over a dimmed field — not because Thaumcraft's
  numbers are sacred but because they are a measured reading distance to start from.
- The backdrop is the *same* `build_atlas_panel` generator, invoked at the new size and split
  into two layers (S5a does the splitting; S4a's job is only that the shell expects layers).

**The split** of `AtlasUi` follows the codex's shape: parsing-free screen code by concern —
shell/tabs, field, chart tab, catalogue tabs, spread — one file each, with the *decisions*
staying in MC-free classes (`AtlasGeometry` gains the camera; `AtlasMotion` keeps the roster) so
the plain JUnit runner keeps its grip. The rule that decides where a line of code goes: **a
screen may draw, it must not decide** (rule 25) — anything that computes goes behind the screen.

| | |
|---|---|
| **Does what** | Replaces the card with a full-screen shell that four tabs and a book spread hang off, and splits one 1197-line file by concern |
| **Player does what** | Opens the atlas as they always did — the item is unchanged — and lands on the tab they left |
| **Player sees what** | The sky as a wall-sized field under a fixed frame instead of a card floating in the inventory screen |
| **Learns it how** | The tab column is four names; each name is the field it shows |
| **Fails how** | A tab control that does not read as operable is rule 23's failure; the active tab must be visible as active without hover |
| **Proven how** | Source-scan guards (the JUnit runner cannot load `AtlasUi`): the shell declares the screen/field coordinate split in exactly one place; the tab switching is not inside a per-frame rebuild — `AtlasUiRebuildGuardTest`'s pattern, extended |

## 4. S4b — the field: pan, zoom, clip, and hit-testing under a transform

### 4.1 LDLib2 already has this, and it is not a stub

Read from the LDLib2 sources this session (rule 2), `gui/ui/elements/GraphView.java` is a real,
implemented pan/zoom canvas — unlike `ShaderTexture`, which is the `// todo` the umbrella already
records. What it provides, verified in the source rather than assumed:

| Facility | API |
|---|---|
| a transformed content layer children are added to | `contentRoot`, `addContentChild`, `removeContentChild`, `clearAllContentChildren` |
| pan by drag | `MOUSE_DOWN` + `DRAG_SOURCE_UPDATE` handlers, built in |
| zoom on the wheel | `MOUSE_WHEEL` handler, built in |
| bounded zoom | `minScale` / `maxScale` style properties, clamped inside `setScale` |
| programmatic camera | `setOffsetX` / `setOffsetY` / `setScale` — what "focus this node" needs |
| clipping | `setOverflowVisible(false)` in its own constructor |
| level of detail | `getLod()`, memoised per frame, with `lodSimplifiedPixelScale` / `lodBlockPixelScale` thresholds |
| a grid | `gridSize`, `gridSubdivisions`, `gridMinPixels`, line and accent colours |

**This changes S4b from "write a camera" to "configure one and delegate to it."**

It also dissolves the hardest problem in the original shape of this leaf. Hand-rolling the camera
means every node's draw box and hit box are computed twice from `(panX, panY, zoom)`, and rounding
at zoom 0.6 differs from rounding at zoom 1.4 — the one-box discipline (rules 20, 23, 27) breaking
at exactly the zoom levels nobody tested. Under `GraphView`, a node is a real `UIElement` inside a
transformed parent: **draw and hit are the same element by construction**, and the transform maths
is the library's, with the library's own tests behind it.

### 4.2 The prior evaluation, which said no — and why it does not apply

This is not a decision being made without a precedent in this repo. `CodexBlocks`'s `RecipeGraph`
already evaluated and rejected `GraphView`, and the comment gives two reasons:

1. the node-graph toolkit is "model-, command- and port-driven, built for an editable graph a
   player drags nodes around in, and far heavier than a static, read-only diagram needs";
2. "it also pans and zooms on the mouse wheel by design, which would fight this element's own
   parent `ScrollerView` for the same gesture."

Both reasons are about a **small static diagram nested inside a scrolling page**. The atlas field is
the opposite case on both counts: it is the top-level surface of the screen with no parent scroller
to fight for the wheel, and panning and zooming is precisely what it is for. Reason 2 in particular
is the argument *for* `GraphView` here rather than against it.

The part of that comment worth keeping is its distinction between `GraphView` itself and the
`nodegraphtoolkit` model/command machinery layered on top: **this leaf uses the view, not the
toolkit.** There is no editable graph, no ports, and no commands — nodes are placed by the model and
the player never moves one.

### 4.3 What still has to be built, and what stays pure

`AtlasGeometry` does **not** disappear; its job narrows and improves. It stops owning a camera and
keeps owning what is genuinely this mod's own maths: sky direction → `SkyProjection` → normalised
`(u, v)` → a content-space position. That is a pure function with no camera in it, which is *more*
testable than the `worldToScreen`/`screenToWorld` pair it replaces, not less.

What is genuinely new work:

- **Configuration**: bounds on zoom (a zoom where a node is sub-pixel and one where a node fills the
  frame are both unreadable — a tuning line, not physics, and rule 41 says state it as an
  experience), and the grid. A node-editor grid is wrong for a sky chart; it is either off, or
  restyled into something a chart would actually have. **Decide, do not inherit the default.**
- **Claim strokes between nodes.** These are drawn *between* elements rather than as elements, so
  the one-box discipline still applies to them and they must be positioned from the same resolved
  content-space coordinates the nodes use. `CodexBlocks`'s `RecipeGraph` already solves this exact
  problem by reading each node's own resolved `getPositionX/Y` after layout and drawing with
  `DrawerHelperClient.drawLines` — the same primitive `WireElement` ultimately calls. Reuse it.
- **LOD.** `getLod()` is free and worth using: at far zoom a node can drop its animation and draw as
  a silhouette, which is both cheaper and more legible. This is the one place where dropping motion
  is *correct* rather than a compromise.
- **The no-rebuild rule still applies.** `GraphView`'s children are ordinary `UIElement`s, so
  `AtlasUiRebuildGuardTest`'s discipline is unchanged: content may rebuild on a real state change,
  animation may not rebuild anything.

### 4.4 The fallback, named rather than discovered

If `GraphView` proves unusable in `runClient` — the plausible failure is its drag or wheel handling
conflicting with the entry spread opening over the field (S4e), or its grid being unremovable — the
fallback is the hand-rolled three-number camera in `AtlasGeometry`, which is what this section
originally specified. It is more work and it reintroduces the two-box rounding hazard, so it is a
fallback and not a preference. **The spike that decides this is one `runClient` session and it
happens before S4b's other work, not after.**

| | |
|---|---|
| **Does what** | Makes the field a place you move through rather than a picture you look at, by configuring LDLib2's existing pan/zoom canvas rather than writing a third one |
| **Player does what** | Drags to pan, scrolls to zoom, and clicks exactly the node they see under the cursor at any zoom |
| **Player sees what** | Depth: dragging moves a field whose frame stays put; far zoom simplifies nodes instead of turning them to mush |
| **Learns it how** | Directly — the drag *is* the lesson that there is more here than fits |
| **Fails how** | A node that draws in one place and clicks in another at some zoom. Under `GraphView` this should be impossible by construction, which is the main reason to use it — **and "should be impossible" is exactly the claim that gets tested, not assumed** |
| **Proven how** | The projection half is pure and exhaustively testable in plain JUnit: sky direction → content position, at the poles, at the wrap seam, and at every placement in `NamedSkyObjects`. The camera half belongs to LDLib2 and is not re-tested here. The draw-equals-hit claim is a `runClient` check at three zoom levels, and it is written down as a check because it is the exact thing that would otherwise be assumed |

## 5. S4d — the three catalogue tabs

**Understanding** lays out by dependency depth. The graph is **derived, never authored** (rule
48): an edge exists from claim A to claim B iff B's stages contain a requirement on A — a
`Holds` requirement, or any requirement of a stage whose completion the dependency needs. Edges
draw only toward known parents (§2.2 of the umbrella: unknown parents are dark and lineless);
stage-aware edges (`@stage`) are adopted in the limited form the model makes true: the edge
lights when the required stage is complete, not merely when the claim is held. Layout is the
pure function `(claims, requirements) → positions`, testable without Minecraft.

**The Lines** and **Instruments** are catalogues — stable ordering (spectral lines by wavelength;
instruments by tier then name), not depth, because they have no dependencies to express. Their
roster is S2c's content and S3d-3's items; this leaf only lays out whatever exists.

| | |
|---|---|
| **Does what** | Gives each non-sky branch a field whose arrangement says something true: depth for understanding, wavelength order for lines, tier order for instruments |
| **Player does what** | Reads the Understanding tab left-to-right as "what depends on what", walks it by clicking nodes |
| **Player sees what** | A tree that *grows* — new nodes appear to the right of what unlocked them, and lines reach only to things they know |
| **Learns it how** | Position is the teaching: depth *is* progression, before any text |
| **Fails how** | A cycle in the derived graph must fail loudly at layout time, not render as overlapping nodes — a cycle in the requirement data is a design bug and rule 18 applies to it |
| **Proven how** | The layout function is pure: known-shape fixtures (chain, fork, diamond, cycle) assert depth ordering and edge presence; the cycle case asserts the loud failure |

## 6. S4e — entry routing

Opening a node opens the spread (S2b) over a dimmed field; closing returns to the field at the
pan/zoom it left. The **back stack** is per-open (entry → link → entry → back → back → field),
following `CodexNav`'s pattern — shared where the codex's shape fits, not copied where it does
not (rule 46). **Search** is a pure matcher over titles and the generated aliases (object names,
line designations, instrument names), entry ids as results — testable exhaustively. **Deep
links**: the `atlas:` key (S2 §3.2) is the anchor the codex and JEI link to — JEI's gated-recipe
page (S3d-2) links to `claim/<id>`, the codex links across books the way it links within. A deep
link opens the atlas directly on that entry's spread, field state defaulting behind it.

Page turns, and the sounds they make, are S5c/S5d's; S4e owns only the verbs.

| | |
|---|---|
| **Does what** | Makes the book navigable: open, close, back, search, and arrive from elsewhere |
| **Player does what** | Clicks through a link chain and backs out of it; searches "helium" and lands on the line entry |
| **Player sees what** | Where they are, always — the spread knows its field state and returns to it |
| **Learns it how** | The back stack behaves like every book they have used |
| **Fails how** | A deep link to a nonexistent entry names the dangling id (rule 18); back at the root of the stack does nothing rather than closing the book (the closest S2c-4's "atlas has no recipe" honesty: the control that cannot act says so) |
| **Proven how** | Routing state is a pure stack machine: fixtures for deep-link, back-past-root, search-hit and search-miss; the MC-side wiring is a source-scan in the established pattern |

## 7. Test plan (rule 12), written before any test

**Variants.** Each tab with an empty roster (must render its named empty state, never a blank
field). One node; five; fifty (the field must stay navigable at roster sizes the mod will
actually reach — Understanding with three claims today is not the binding case, and the test
says so). Zoom at both bounds and past both bounds (clamped). Pan dragging the field completely
off-frame (clamped, but clamped *how* is asserted — an unbounded drag that loses the field is
the failure mode this row exists for). Node at a field edge under each corner of the frame.
Hit-test at each zoom bound, and at a zoom where box rounding differs by a pixel. A deep link to
each of the four entry kinds, and to a nonexistent one. Search in EN and RU (rule 31 — the alias
table is localised; a matcher that only finds EN titles is half a feature).

**Player behaviours.** Drags, zooms, clicks — the round-2 contract (every node clickable in
every state) re-asserted under the camera. Opens an entry, pans *behind* the dim, closes, and
finds the field where they left it. Follows codex → atlas → back to codex. Searches during an
open spread. Tab-switches mid-spread.

**World events.** Window resized (the shell recomputes; the field's world position is anchored,
not snapped). F3+T with the atlas open (rosters are static registries; the screen must survive a
reload without a stale listener — the rebuild guard's territory). A second player resolving a
claim while this player's Understanding tab is open (S2b's refresh; the *layout* must not jump
under them — a re-layout on state change is a named refusal in §8).

**Mutations that must be seen to fail:**

- Shift one placement's projected content position by a pixel-equivalent: the projection parity
  test must go red. A chart whose node positions are not held against `NamedSkyObjects` is a chart
  that will drift ([astra-research.md](astra-research.md) §11 already names this mutation).
- **If the hand-rolled camera fallback (§4.4) is taken**, offset the hit box a few px at one zoom
  level only: the zoom-variant hit test must go red at that level and *only* that level, proving
  the test actually varies zoom. **Under `GraphView` this mutation has nowhere to live** — which is
  the point of §4.1, and is worth stating rather than quietly dropping a planned mutation.
- Make the Understanding layout author positions instead of deriving them: the derivation test
  red — the rule-87 mutation for this leaf.
- Make the back stack push on close: the back-past-root test red.
- Break the derived-edge lighting (light an edge whose required stage is incomplete): the
  stage-aware edge test red.

**Deliberately uncovered:** whether the four fields read as one book — the umbrella's own §S4
question, unanswerable by gate.

## 8. Refused, and why

- **Rearranging the Sky tab by dependency depth.** Refused twice already (§2); the tab split
  means it is not merely refused but *unnecessary* — no field has to be two things.
- **One file, grown further.** Three rejections each shipped a bigger single `AtlasUi`; the
  split is a precondition of everything above, not a tidy-up.
- **Zoom that rescales the frame furniture.** The frame is fixed; only the field moves —
  §2.2's fixed-frame-over-panned-field, which is the device that makes the field feel deep
  rather than small.
- **Re-layout of Understanding on research-state change.** Nodes arrive; positions do not
  shuffle under a reading player. New depth appears on next open of the tab — a named cost of
  keeping the map still, and the difference between a tree and a slot machine.
- **Pinch/gesture input.** Mouse drag and scroll first; the game's own GUI vocabulary.

## 9. What no gate here can prove

Whether the field feels like standing under the sky, whether the spread reads as a book over a
world, whether four tabs read as one atlas — `runClient`, and the user's eyes. The guards here
prove the field is honest (what draws is what clicks, what is derived is not authored); they
prove nothing about what it feels like to stand in it.
