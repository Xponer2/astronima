# Leaf plan — S2: entry content, what a page actually says

Status: **leaf plan, written before code.** Its content sub-leaf,
[astra-atlas-s2c-writing.md](astra-atlas-s2c-writing.md), covers the writing, which is too big for
one pass and is not code.

Parent: [astra-atlas.md](astra-atlas.md) §S2. Answers round 3's second demand — *"никакой информации
в изучениях что открывает зачем и как… куча информации во вкладке изучения что и зачем написано"*.

Hard dependency: **[astra-atlas-s3-progression.md](astra-atlas-s3-progression.md) lands first.**
Until a claim grants something, "what does this unlock" has no true answer and this leaf can only
print an empty list honestly (see [astra-atlas.md](astra-atlas.md) §1.2).

---

## 1. What an entry says today, in full

`AtlasUi.claimInfoPane`: a title row, then one line per required object —
`"orion nebula - identified"`. `AtlasUi.objectInfoPane`: the kind name, and the sentence *"Not yet
captured. Point your telescope this way and take a reading."*

That is the entire content of the research interface. Thaumcraft's equivalent, read first-hand from
its own schema this session, carries per-stage prose that **changes as you progress**, recipe
widgets, four kinds of requirement with live tick marks, a reward, a warp cost, and `addenda` —
extra pages that appear later when you learn something else.

## 2. The thing this leaf must not do

Build a second content system.

`client/codex/` already parses and renders: headings, paragraphs, bullets, callouts, rules, tables,
**images with captions**, **recipe widgets that read the real `CraftingTree`**, inline item icons,
page links, calculators, and `Block.Locked(unlockId, inner)` — progressive disclosure already wired
to `progression.Unlocks`. `assets/astronima/codex/**` already carries `.md` beside `.ru.md`.
`CodexLoader` is a **resource** reload listener, so F3+T reloads the book while the game is open.

And `CodexTest` already guards it: every translation belongs to a page, every diagram names a
texture that exists, the Russian book has no dead links, every shipped guide loads and is filed, no
guide points at a page that is not there, no guide references a removed mechanic.

Writing a parallel atlas-content system would mean re-earning every one of those guards. That is
rule 30's whole class of failure, adopted on purpose.

## 3. The decision: an atlas entry **is** a codex page, plus generated structure

### 3.1 Prose is authored; structure is generated. Never the other way round.

| Comes from | What | Why |
|---|---|---|
| **Authored markdown** (`assets/astronima/codex/**`) | the prose, the history, the plain-language explanation, images, and any `:::locked` sections | prose is writing, it needs to be editable, translatable and reloadable without a build |
| **Generated from the model at render time** | the stage list, the requirement rows and their ticks, the unlock list, "which claims want this object", "which objects show this line", the current state, the Complete button | **a page must never be able to state something the model does not grant.** Round 2 found a design document confidently describing code that did not exist; an authored unlock list is that failure with a shorter feedback loop |

Rule 48 in one sentence: a data-driven model is a fact to read, not a relationship to assume.

### 3.2 How a page says which node it is

Front matter already exists (`CodexPage.of` reads `title`, `section`, `order`, `icon`, `parent`
through `parsed.field(...)`). One new key:

```
atlas: object/orion_nebula
atlas: claim/same_elements
atlas: line/h_alpha
atlas: instrument/telescope
```

The atlas renders the pages carrying an `atlas:` key, grouped into its four branches by the kind
prefix. The codex keeps rendering the whole book, including these — **one body of writing, two
readers**, which is also the honest answer to "why does the mod have two books".

### 3.3 What each entry kind actually shows

**An object entry**

1. Header: S1b's depiction at header size, the name, the real kind.
2. Authored prose — what this object really is, in plain language.
3. *Generated* — **what is known**: not captured / captured, not identified / identified; the lines
   matched so far; once identified, its real Doppler shift and what that means; the lens tier it
   needs (`Placement.requiredLensTier`).
4. *Generated* — **where to look**: from `Placement.fixedDirection` through `SkyRotation`, expressed
   as something a player can act on rather than a vector.
5. *Generated* — **what this is evidence for**: every claim whose stages want this object.
6. `:::locked` prose that only appears once identified — the facts you earned by decoding it.

**A claim entry**

1. Header, name, the claim's own `ClaimProgress` state.
2. Authored prose — the real historical discovery, told properly.
3. *Generated* — **the stages**, with the current one open and the completed ones struck through.
4. *Generated* — **this stage's requirements**, as rows with tick marks, and the **Complete** button
   (S3c), which exists only when every requirement is met.
5. *Generated* — **what it unlocks**, as real recipe widgets and page links, read from S3's grant
   list.
6. *Generated* — the refuted attempts, which already exist in `ResearchState` and have never been
   shown anywhere.
7. Authored addenda behind `:::locked` — Thaumcraft's own device, and this project already has the
   fence for it.

**A line entry** (new, and cheap — the physics is already written)

1. The wavelength, and its **real colour** through `WavelengthColor`, not a chosen swatch.
2. Authored history — helium found in the Sun in 1868, nebulium's sixty years, and so on. Much of
   this is already written in `codex/spectroscopy/lines.md` and should be **linked or lifted, not
   re-written** (rule 46 in its content form).
3. *Generated* — which objects in the catalogue show this line, and which of those you have
   identified.
4. *Generated* — the filter-token recipe, through the existing recipe block.

**An instrument entry**: the recipe, what it reaches, and what unlocked it.

### 3.4 The refusal

The lazy version of this leaf is **a longer `objectInfoPane`** — more `Label`s, hand-written strings
in Java, one method per pane. It would satisfy "there is more text now" and fail everything else: no
translation path, no reload, no images, no recipes, no guard that it is true, and a fifth place where
the same physics is described in slightly different words. **This plan is not that**, and the test
for whether it stayed honest is §5's coverage guard: if an entry's unlock list can disagree with the
model, the plan was not followed.

## 4. The leaves

### 4.1 S2a — a session-free block renderer both screens share

`CodexBlocks.renderPage(CodexUi.Session, String pageId)` and `renderBlock(session, pageId, block)`
use the session for exactly four things: `session.book` (link resolution), `CodexUi.navigate`,
`session.calcInputs`, and `session.modularUI` (animations). That is the seam: a small
`BlockRenderContext(book, modularUI, onNavigate, calcState)` record, with `renderBlock` taking it
instead of a `Session`.

| | |
|---|---|
| **Does what** | Lets one renderer draw the same markup into the codex's scrolling column and into the atlas's book spread |
| **Player does what** | Nothing directly — but every improvement to one book now lands in both |
| **Player sees what** | Identical typography, tables, images and recipe widgets in both screens, because they are the same code |
| **Fails how** | The real risk here is **regression in a shipped, working screen.** The codex must render byte-identically after the extraction |
| **Proven how** | `CodexTest`'s existing suite must stay green unchanged, plus a source-scan assertion that `CodexBlocks` no longer imports `CodexUi.Session` at all — otherwise "extracted" is a claim nobody checked. **Mutation: leave one method taking a `Session` and confirm the scan goes red** |

**Pagination is part of this leaf, and it is the hard part.** `CodexUi` *scrolls*: every block is its
own `addScrollViewChild`, and the class carries a documented bug history about `ScrollerView`
measuring direct children. The spread (§7.2 of the umbrella) *paginates* into fixed columns instead,
and Taffy does not hand back measured heights early enough to break pages automatically.

**Decision: page breaks are authored, not measured.** A `:::page` fence in the markdown, parsed the
same way `:::locked` already is. Reasons: it is deterministic, it is testable, it needs no layout
measurement, and it puts the break where a writer wants it rather than where a font metric lands.

Its limitation, stated rather than discovered: **a translation can be longer than the original and
overflow its column.** Two mitigations, both required — the column clips with
`Clip.SCISSOR` (the pattern `CodexUi` already uses on the book frame, so overflow is contained
rather than bleeding across the spread), and §5's guard fails when any page's plain-text length
exceeds a budget measured once in `runClient` and then held as a constant. That budget is a
proxy for layout, not layout — say so where it lives.

### 4.2 S2b — the entry spread's composition

| | |
|---|---|
| **Does what** | Assembles one entry: header, authored prose paginated into two columns, generated sections, recipe bookmarks, links |
| **Player does what** | Clicks a node; reads; turns pages; clicks a recipe bookmark; follows a link; presses back |
| **Player sees what** | A two-page spread over the field, the title centred between rules, the object's own depiction at header size, and requirement ticks that **appear while they are looking at the page** |
| **Learns it how** | The page itself, in plain language, every jargon term glossed in the next clause (the parent's §6a.4 rule, unchanged) |
| **Fails how** | A node with no page: the spread must say so plainly and name the missing id — a blank spread is the round-1 failure again. An entry whose generated section is empty (a claim that unlocks nothing) says *"nothing yet"* explicitly rather than rendering an empty heading |
| **Proven how** | Section assembly is a pure function of `(entry, ResearchState, Unlocks)` → an ordered list of section descriptors, unit-testable with no Minecraft on the classpath. The drawing is `runClient` |

**The live-refresh detail worth copying:** Thaumcraft re-parses its page every 250 ms during a stage
transition and every 2 s otherwise, so ticks appear without reopening. `AtlasUi` already has the
right machinery — a `UIEvents.TICK` listener that diffs `ResearchState` and rebuilds only on an
actual change. That stays, and it stays subject to `AtlasUiRebuildGuardTest`: the *content* may
rebuild on a state change; **animation still must not**.

### 4.3 S2c — the writing. Too big; its own document

~25 entries × (EN + RU) × prose that meets the gloss rule. See
[astra-atlas-s2c-writing.md](astra-atlas-s2c-writing.md).

### 4.4 S2d — the coverage guard, and it lands first

Before a word is written, so that emptiness is a red build permanently rather than a thing someone
notices in play for the fourth time.

| | |
|---|---|
| **Does what** | Makes "an entry has no information" a build failure |
| **Player does what** | Nothing — this exists so the player never again opens an entry that says nothing |
| **Player sees what** | Nothing directly |
| **Fails how** | It is the thing that fails, loudly, at build time, naming the entry |
| **Proven how** | Itself, by mutation — §5 |

What it asserts:

1. Every `NamedSkyObjects.Placement`, every `Claims.ALL` entry, every `SpectralLine`, and every
   instrument in the roster has **exactly one** page carrying its `atlas:` key. Walked over the
   registries, not listed (rule 29).
2. Every `atlas:` key names something that exists — the mirror direction, per rule 29's own rule.
3. Every such page has a non-empty body beyond its header, and an `.ru.md` counterpart. (`CodexTest`
   already checks translations belong to a page; this adds *required* for atlas pages specifically.)
4. No page's prose names an unlock the model does not grant. Mechanised as: the strings the
   generated unlock section would print are the *only* place unlocks are named — the guard scans
   authored prose for the unlock ids and fails if it finds one. **Rule 33 applies here: this must
   assert a structural fact, not be satisfiable by prose that happens to avoid the word.**
5. Every page's plain-text length per `:::page` section is within the column budget (§4.1).

## 5. Test plan (rule 12), written before any test

**Variants.** An object with no page. An object with two pages claiming it. A page whose `atlas:`
key names nothing. A claim with zero stages; one stage; five stages. A claim that unlocks nothing.
An entry with no `:::page` break; with one; with a break as the very first line; with an unclosed
fence (`CodexMarkupTest` already proves an unclosed `:::locked` stays visible rather than vanishing —
`:::page` must behave the same way). A page with only locked content, all of it unearned. A page
longer than the column budget in RU but not in EN. An entry whose object is uncaptured / captured /
identified. Locale EN and RU (rule 31).

**Player behaviours.** Clicks a node they cannot yet reach and reads the page anyway (round 2's fix,
which must survive). Turns to the last page and tries to turn again. Follows a link out of an entry
and presses back. Opens an entry, satisfies its requirement in another window of play, and watches
the tick appear **without closing the entry**. Reads an entry, F3+T reloads resources, keeps reading.
Opens the same entry in the codex and in the atlas and compares — the prose must be the same words.

**World events.** A resource reload mid-read. A claim resolving on the server while its entry is
open. Another player resolving a claim (their state must not appear in this player's entry). A save
loaded from before atlas pages existed.

**Expected outcome per row.** The structural rows are guarded below. **Deliberately uncovered:**
whether the prose is any good, and whether the spread's typography reads well — §6.

**Mutations that must be seen to fail:**

- Delete one object's page → guard 1 red. Add a second page for the same object → guard 1 red **by
  a different assertion**, not the same one; if one mutation trips both, the guard is counting, not
  checking.
- Point a page's `atlas:` key at `object/does_not_exist` → guard 2 red.
- Empty a page's body to only front matter → guard 3 red. Delete only its `.ru.md` → guard 3 red.
- Write "unlocks the tier-2 lens" into a claim page whose stages grant nothing → guard 4 red. **Then
  write it as "opens the way to a better lens" and confirm the guard is honest about what it can and
  cannot catch** — it catches named ids, not paraphrase, and the plan says so rather than pretending
  otherwise.
- Leave one `CodexBlocks` method taking a `Session` → S2a's extraction scan red.
- Make the generated unlock list read from an authored field instead of the model → the composition
  test red. This is the rule-87 mutation for this leaf: it is the exact shape in which the lazy
  version would arrive.

## 6. Refused

- **A hand-written pane with more `Label`s.** §3.4.
- **A second content system beside the codex.** §2.
- **Authoring the unlock list.** §3.1. It is the one thing that must be generated.
- **Measured pagination.** §4.1 — Taffy will not hand back heights in time, and a height heuristic
  is a copy of the layout engine that will drift from it.
- **Putting atlas prose in lang files.** `CodexLoader`'s own header already argues this: a page of
  prose inside a JSON string is a page nobody will ever edit.
- **Rewriting the spectroscopy physics for the line entries.** `codex/spectroscopy/lines.md` already
  says it well; link or lift.

## 7. What no gate here can prove

A guard can prove a page exists, is non-empty, is translated, names only real things, and fits its
column. **It cannot prove the page is worth reading**, and that is precisely what round 3 asked for.

Whether the spread reads as a book, whether the requirement rows are legible, whether the prose
teaches rather than lists — `runClient`, and a person reading it.
