# System Design — Astra Incognita: the research layer

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **partial — M1 built** (see [astra-research-m1.md](astra-research-m1.md)); M2-M6 design,
written before code. **REVISED — §3–§4's acquisition verb (spectrograph, off-hand plate) is
superseded by [astra-telescope.md](astra-telescope.md)**, written after that verb shipped, was
tested by the user, and was rejected outright. The claim/unlock layer below (§7 onward) still
stands; only how a player gets evidence changes.

**REVISED AGAIN — §6's chart visual execution is superseded by §6a.** `AtlasUi` was built (flat
`sdf(...)` markers, a five-pixel rotated-rectangle claim line) and rejected on sight, separately
from the telescope: "выглядит ужасно" / "generic coloured circles and a thin line, indistinguishable
from each other." Nothing about §2's *concept* (the tree is the sky; a claim is a constellation
figure) was the complaint — only its execution. §6a replaces the execution, checked against real
prior art (Outer Wilds' Ship Log, Subnautica's Databank, Astral Sorcery's own constellation figures)
this time rather than invented, and mocked up as an artifact and approved before any LDLib2 code is
touched. §5's three-pane layout, branch rail and node pane are unaffected — they were never built,
so nothing there was rejected, but §6a's visual language governs how they render once they are.

**REVISED A THIRD TIME — §3–§4's own *identification* verb, not just the acquisition telescope
already superseded once, was never actually designed.** Reading the code that exists today
(`ClaimResolvePayload`) surfaced a real hole: a captured target becomes usable claim evidence
immediately, with no player action in between — `ResearchState.identified` exists as a field but
nothing ever earns it through play. The user, reacting to the atlas mockup, asked for exactly the
thing this hole is: "не просто навёлся телескопом" — not just aiming and being done, but something
with the felt weight of Thaumcraft's own research table, built this time from real spectroscopy
instead of an invented aspect-shuffle. §4a is that verb. It does not reopen §1's refusal of
Thaumcraft's actual minigame (a puzzle over an aspect graph "with no relationship to anything the
aspects meant") — the difference is exactly the thing §1 asked for: **the puzzle has to be the thing
being modelled, not glued onto it afterward.** §4a's puzzle is reading a real spectrum against real
wavelengths already sitting in `sim/magic/SpectralLine`; there is no aspect-graph analogue anywhere
in it. §2a (branch-gating via cartography) and §9a (lens tiers) are the other two pieces of the same
conversation, closing this document's own §14 open questions 2 and (telescope document's) open
question 2 in the same pass.

**REVISED A FOURTH TIME — §5.2 was an idea, not a plan, and the gap it described turned out to be
real and severe.** Game-design audit #2, finding A: every real acquisition path this document names
above (`SpectrographItem`, the telescope, the astra field meter, the collector, the altar) still
requires the Atlas UI to actually *use* — and `AtlasOpener.open()` has exactly one caller in the
entire codebase, `CelestialAtlasItem.use()`, and that item has no recipe, no loot table and no
ritual anywhere in the game. A player can capture, sweep and precipitate everything this tier
offers and never once be able to decode a spectrum or resolve a claim. §5.2 below is now the actual
rule-10 plan §5.2's own "status" line said this needed, not the recorded idea that preceded it —
six leaves, one decision made per open question the original text left standing, each argued rather
than assumed.

Parent: [astra-incognita.md](astra-incognita.md) owns the tier's physics, materials, phases and
instruments, and is not restated here. This document fills the one hole that document leaves open —
**it describes mechanisms and never describes progression.** There is no node, no state, no
unlocking, and no answer to *what does a player actually do to advance*.

Sibling: [codex-rework.md](codex-rework.md) supplies the layout, motion and palette kit every screen
below is drawn with.

---

## 0. The hole this fills

[astra-incognita.md](astra-incognita.md) §4 translates Thaumcraft honestly and completely:

| Thaumcraft | Here | Status |
|---|---|---|
| aspects | spectral lines | **built** — `sim/magic/SpectralLine`, real wavelengths |
| vis in a chunk | coherence time τ | **built** — `sim/magic/Coherence`, six terms |
| node hunting | the coherence survey | **built** — `astronima:coherence_meter`, six-bar meter |
| Thaumonomicon | the plate archive | **not built — no design either** |
| the research minigame | *unwritten* | **not built — no design either** |
| research points | *unwritten* | **not built — no design either** |

The last three rows are this document. Without them the tier is a set of very good instruments with
nothing to be advancing *through*, and Thaumcraft's actual pleasure — a book full of things you can
see and cannot yet reach — has no counterpart at all.

---

## 1. What Thaumcraft's research actually was, and which half survives

Two halves, and they are not equally good.

**The half worth keeping.** The Thaumonomicon showed you a map with locked things on it. You could
see the shape of what you did not have. Progress was *spatial* — a region of the map lighting up —
rather than a number going up. That is a real and rare design achievement, and it is why people
remember the book rather than the recipes.

**The half worth refusing.** The minigame itself was a tile puzzle over an aspect graph, and it had
no relationship to anything the aspects meant. You were not reasoning about fire and earth; you were
pathfinding. Worse, it was *repeatable at no cost with no information gained* — the optimal play was
to shuffle until it worked. Copying that here would be inventing a puzzle and bolting the science to
it afterwards, which is exactly the lazy shape rule 8 exists to refuse.

So: **keep the map, replace the puzzle with the thing the map is a map of.**

---

## 2. The frame — the tree is the sky

> **The research tree is not a graph drawn beside a starfield. It is the starfield.**

Every object you can photograph sits at a real direction in the sky, and `NamedSkyObjects` already
holds those directions (`Placement.fixedDirection`) for four objects, with the sun, the moon and
every scheduled event on top. A node is drawn **where the thing actually is**, and the same sky is
rendered behind it (§6).

This is not decoration. It buys four things at once:

1. **The background the tier needed is the data the tier already has.** No parallel content to
   author and keep in sync — rule 30's whole class of failure removed by construction.
2. **The map teaches the sky.** A player who learns their way around the atlas has learned where to
   point a real instrument, at what time of night, at what season. `SkyRotation` already drives
   both.
3. **The colour palette is derived, not chosen.** A node's colour is the colour of the line it is
   known by, through `sim/magic/WavelengthColor` — the same port `CodexPortTest` already holds
   against the Java. H-α renders red because H-α *is* red. Nothing in this tier is purple because
   somebody liked purple.
4. **Live events arrive on the map.** A supernova the sky schedule fires is a new node on your
   atlas that was not there yesterday. `SupernovaSchedule`, `CometSchedule`, `PassingBodySchedule`
   and `OccultationSchedule` all already exist and none of them currently has a consumer that makes
   the player *care*.

> **Assumption, stated (rule 8):** the atlas is drawn in the instrument kit, not in a
> parchment-and-runes style. [codex-rework.md](codex-rework.md) §1 argues the interface case; the
> fiction's case is that this tier's whole claim is *"magic here is observational physics done
> properly"*, and a wizard's grimoire around it would be the interface contradicting the mechanic.
> Overruling this changes `CodexPalette` and nothing else.

---

## 2a. A branch does not exist on the atlas until it is charted

§14 open question 2 asked "how many objects are enough" and left the branch/roster question for
later planning. The user's own reaction to the atlas mockup answered a sharper version of it: a
branch should not simply *be there*, dim, waiting — reaching it should be an event, the exact thing
Thaumcraft's Thaumonomicon did right (§1's "half worth keeping") but never gave a real trigger.

**The verb: cartography.** The first time a player captures an object belonging to a branch that has
never been opened, the atlas centre pane does not just add a marker — it opens onto that object's
*real* surrounding field: the actual neighbouring stars `StarField` already generated around that
sky position (not invented points), rendered exactly as chaotic and real as they actually are. The
player draws lines connecting specific stars in that field, and completing a figure is what flips
the branch from absent to present in the left rail. This is a **once-per-branch** event, not a
per-capture one — confirmed directly rather than assumed: a player who has already opened a branch
is not asked to re-chart it for every later capture inside it, because the thing being proven
("I know where to point to find this kind of object") is already established once it holds. Every
further capture in an already-open branch goes straight to §4a's decode step.

**Why this is not decoration bolted onto a recipe (rule 8's own test).** The star field a player
draws on is not generated for the puzzle — it is the same `StarField` positions the actual night sky
already has at that location. A player who is good at this is *actually learning that patch of sky*,
the identical claim §2's own second bullet already makes about the atlas as a whole, now made true
of the opening moment specifically instead of only the browsing moment.

**What state this needs.** `ResearchState` gains a branch-opened set (`openedBranches`, shape TBD at
the leaf plan) distinct from `heldClaims` — a branch can be open with zero claims held in it yet, the
same way `capturedTargets` can hold an object with nothing identified about it yet (§3.1's own
existing three-state table already anticipated exactly this kind of "known to exist, not yet
resolved" middle state).

**Deliberately not decided here:** the exact geometric puzzle (how many stars, what pattern counts as
"complete," whether a specific pre-set constellation shape is required per branch or any
sufficiently-connected figure counts) is a leaf plan of its own, not guessed at in this document —
per rule 10, it gets its own Does-what/Player-does-what table before a line of it is built.

## 2b. Reach is a real optical limit, not an arbitrary gate

[astra-telescope.md](astra-telescope.md) §9 left an open question standing since v1: whether the
mount's slew limits should vary by a craftable "quality" tier. The user's own proposal answers it,
and answers it in a way that is real optics rather than an invented number: **a bigger aperture
gathers more light, and a faint object is not "there but locked," it is genuinely below what a small
lens can resolve at all** — the same reason a real backyard telescope shows you Orion's Nebula
easily and Andromeda as barely a smudge, and a cheap department-store scope shows you neither.

`NamedSkyObjects.Placement` gains a required-lens-tier fact, assigned from real relative surface
brightness rather than gameplay convenience:

| Object | Kind | Real reason | Tier |
|---|---|---|---|
| Orion Nebula | emission | emission nebulae are lit from within — bright, high surface brightness | 1 (base telescope) |
| Helix Nebula | planetary | same reason — a planetary nebula's shell is compact and glows on its own | 1 (base telescope) |
| Pleiades | reflection | reflection nebulae only show *scattered* starlight — dim, diffuse | 2 (upgraded lens) |
| Andromeda | galaxy | an entire second galaxy at real distance is the faintest, most extended target in the catalogue | 2 (upgraded lens) |

This is not a coincidence worth hiding: tier 1's two objects are exactly [astra-research.md](.)
§3.3's own **"same elements everywhere"** claim's two-object evidence set, which means the tutorial
claim stays completable on the starter instrument, and the *next* claim a player can even attempt
is gated behind genuinely reaching for a better lens — a real progression curve rather than an
arbitrary one.

**How a gated object behaves, honestly (rule 18: the failure path is not allowed to be the quiet
one).** A tier-2 object is not invisible to a tier-1 telescope's search math — `nearest`/`closeness`
are unchanged, and the reticle still warms up on approach, because *finding the direction* is real
regardless of aperture. What a tier-1 lens cannot do is **complete** the capture: holding on target
to completion on an under-aperture object fails the same honest way an occluded exposure already
fails today (`TelescopeCaptureAttemptPayload.fail`, unchanged shape) — a plain-language reason
("too faint for this lens"), not silence and not a captured-but-useless result. A player who found
the right spot on a starter scope learns *exactly* what is missing, rather than concluding the scope
is broken or the object isn't real.

**The upgraded lens itself** is a recipe gated by §7's own existing rule-6 mechanism (a claim
unlocking a recipe) — completing tier 1's branch is what the tutorial claim's own unlock list grows
to include, closing the loop the user described: *"открывает вторую ветку через изучение первой."*

## 2c. Lenses are qualitative, not only bigger — a real narrowband filter, not an invented gate

§2b answers "how faint can this lens see." A separate request, from the same playtest, asks a
different real question: *"ты ставишь линзу и видишь то, что не видно ни обычным взглядом, ни
другой линзой"* — a lens that reveals something no other lens (and no naked eye) does, not merely a
bigger version of the same view. Real amateur astronomy already has exactly this object, and this
tier already has the data it needs: a **narrowband filter**.

**The real fact.** A narrowband filter passes only a thin slice of the spectrum around one real
wavelength — an H-α filter for astrophotography famously does this — and *rejects* the broadband
light (skyglow, a star's own continuum) that would otherwise drown out a faint nebula's own single
bright line. Looking at a faint emission nebula with the correct filter installed makes it stand out
starkly; the wrong filter (or none) shows nothing distinct at all. This is not a game rule invented
for progression — it is why every real nebula photograph taken from a light-polluted back yard uses
one.

**How it lands here, using data this tier already has.** `NamedSkyObjects` (kept, unchanged) already
records `Kind` and each `ObservationTarget` already carries its real `SpectralLine`s (Orion and Helix
both genuinely show `H_ALPHA`; Helix and Orion both also show `FORBIDDEN_OIII`, per the real physics
already modelled). A **filter lens** names one real line (an H-α filter, an [O III] filter — the same
two lines the atlas's own §4a decode verb already teaches by name). Installed on the telescope, it
gates capture the same honest way §2b's tier gate does: an object whose own catalogue lines do not
include the filter's line is unaffected by it (plain view, or the base/broadband lens, governs); an
object that genuinely needs a specific line's contrast to be resolved at all — a real, faint,
line-dominated target — only completes a capture with *that* filter installed, and fails with the
honest reason ("this needs a different filter") otherwise, the same `TelescopeCaptureAttemptPayload`
failure shape already established.

**The solar filter is the same idea with the stakes reversed, and it is also real, not invented.**
Every real solar-observing guide opens with the same warning: never point an unfiltered telescope at
the Sun. §2c's dazzle mechanic (below) is that fact, not a punishment bolted onto a recipe.

### 2c.1 Rule-10 table

| | |
|---|---|
| **Does what** | Gates which objects a telescope can resolve by which real narrowband filter is installed, and makes an unfiltered Sun a real hazard rather than a free target |
| **Player does what** | Right-clicks the telescope *with a filter lens in hand* to install it (a new interaction, alongside — not replacing — the existing empty-hand seating right-click); rides as before |
| **Player sees what** | With the correct filter installed, a previously-blank capture attempt on a line-dominated object succeeds; with the wrong filter (or none), it still fails honestly; aiming an **unfiltered** telescope at the Sun dazzles the view (§2c.2) |
| **Learns it how** | The same "getting warmer, but only with the right tool" feel a real astrophotographer already learns — no jargon beyond what §6a.4's gloss rule already requires ("a filter that only lets one exact colour of light through") |
| **Fails how** | Installing a filter is free and reversible (swap any time, no cost beyond owning the item) — a wrong guess costs nothing, matching §4.1's own "no penalty for a wrong resolve" reasoning applied one step earlier |
| **Proven how** | The line-match predicate (`installedFilterLine ∈ target.lines()`, or "no filter needed" for a broadband-visible object) is pure and unit-testable exactly like `NamedSkyObjects.reachableWithLensTier`; the dazzle trigger and its visual are `runClient` |

### 2c.2 The dazzle — a real consequence, not a jump-scare

Aiming an **unfiltered** telescope at the Sun does not simply fail quietly. The eyepiece view
over-brightens sharply (a real photographic "blown highlights" look, not a screen-flash effect) and
holding on target this way should cost something small and real — a short, plain-language warning
the first time, and a genuinely unpleasant view every time after, exactly the shape rule 18 (loudest
error path) already asks for elsewhere in this project. Whether it also causes a real, mechanical
penalty (a `Blindness`-style effect for a few seconds, matching a real over-exposed eye) is a leaf
decision, not settled here — the honest floor is "it looks bad enough that nobody does it twice by
accident," which is already true of pointing a real unfiltered scope at the Sun.

### 2c.3 What stays open, named rather than guessed at

1. **The exact filter roster** — H-α and [O III] are the two real lines this catalogue already
   supports; whether more filters (Na D, a broadband/plain lens as the explicit "no filter" state)
   ship in the first pass is a roster question like §14's own open question 2, not a mechanism one.
2. **Which existing objects actually need a filter to resolve**, versus which remain resolvable in
   plain view once §2b's tier is met — a real per-object design pass, not invented per-lens here.
3. **Installation UX** — a right-click-with-item interaction alongside the existing empty-hand seat
   click needs its own small rule-10 leaf (does it replace an already-installed filter outright, does
   it require an empty hand to remove one first) before either is built.

---

## 3. Two kinds of node

### 3.1 Objects — what is out there

An **object node** is a thing you can point an instrument at. It has a fixed position, and its state
is what you know about it:

| State | Drawn as | Means |
|---|---|---|
| **Unresolved** | a faint, colourless smudge at its position | the instrument can see *something* there and you have not photographed it |
| **Observed** | a marker in its spectrum's colour, unnamed | you hold a plate of it |
| **Identified** | named, lines listed, its codex page reachable | you matched its lines against the catalogue |

The unresolved smudge is the load-bearing state and it is the Thaumonomicon's actual pleasure,
reproduced without inventing anything: **you can see that there is something there.**
[astra-incognita.md](astra-incognita.md) §9.3 already named this — *"the unidentified ones are the
tier's to-do list"*.

### 3.2 Claims — what you worked out

A **claim node** is a piece of understanding, and it is what unlocks things. A claim is drawn as a
**constellation figure**: line segments joining the positions of the objects that support it.

| State | Drawn as | Means |
|---|---|---|
| **Outlined** | a dotted figure between positions, vertices blank | you know a claim of this shape exists; you do not know what fills it |
| **Held** | the figure lit in the colour of the evidence, named | you supported it; its unlocks are open |
| **Refuted** | a thin struck-through segment that stays visible | you proposed this combination and it did not hold |

The outlined figure **is the hint**. Its shape — how many vertices, where they sit on the sky, how
far apart — tells the player what kind of evidence is wanted without a list. Working out *which
objects those are* is the research.

### 3.3 Why the claims are real

Every claim in the roster is a thing somebody actually worked out by taking spectra. The first three
are the tutorial and they are all genuine history:

| Claim | Evidence it wants | The real discovery |
|---|---|---|
| **The same elements are everywhere** | H-α from the Sun **and** H-α from an emission nebula | that a star and a nebula share a line is how we learned the universe has one chemistry |
| **A line names a metal without breaking the rock** | the Fe I forest from a heated sample, matched to the catalogue | non-destructive assay — [astra-incognita.md](astra-incognita.md) §8.1's whole payoff |
| **Forbidden lines need a better vacuum than a laboratory** | [O III] from a nebula **and a failed [O III] exposure inside a pressurised chamber** | "nebulium" — sixty years of a new element that was oxygen in a vacuum nobody could make |

The third one is the design's best moment and it should be built early: **a negative result is
evidence, and the game asks you to go and fail on purpose.** Nothing else in the mod does that, and
it is what science actually feels like.

### 3.3.1 Claims 2 and 3, checked directly rather than assumed — one built, one still open

M4 (§12) lists all three claims as its target; only claim 1 shipped at M4a. Checked directly against
the `ObservationTarget`/`NamedSkyObjects` roster before attempting either — the same way M4a checked
before substituting the Sun away — and both hit a real gap:

**Claim 2 could not be built as worded with the roster that existed at the time, and now is.**
"A line names a metal" needs *two* capturable objects sharing a line, the same shape claim 1 already
uses for H-α. `SUN` carries `IRON_I` but — exactly the reason M4a already gave for claim 1 — has no
`NamedSkyObjects.Placement` and cannot be captured through the atlas at all. Of the four objects that
could then be captured (`ORION_NEBULA`, `PLEIADES`, `HELIX_NEBULA`, `ANDROMEDA_GALAXY`), only
`ANDROMEDA_GALAXY` carried `IRON_I` — no second one to pair it with; every other shared line among
the four was already spoken for or wanted elsewhere (`H_ALPHA` claim 1's, `FORBIDDEN_OIII` claim 3's,
`HELIUM_I` carrying no metal-assay story of its own).

**Built:** `ObservationTarget.M32` — real content, Andromeda's own compact-elliptical companion,
carrying the identical old-star absorption suite (`IRON_I`, `SODIUM_D1`/`D2`, `CALCIUM_H`/`K`) real
astronomy actually gives it, and deliberately *no* `H_ALPHA` — a compact elliptical has essentially
no cold gas left to form stars from, unlike Andromeda's own disc, which is the honest scientific
contrast that makes pairing the two more than a line-count coincidence. `Claims.METAL_ASSAY` pairs
`ANDROMEDA_GALAXY` and `M32` on their shared `IRON_I`, exactly as claim 1 pairs Orion and Helix on
`H_ALPHA`. The claim's real point survives intact: matching a metal's line between two unrelated old
stellar populations is the same non-destructive-assay principle a heated lab sample and a catalogue
match would have demonstrated.

**Claim 3 needs an apparatus that does not exist yet, not a data change at all.** "A failed [O III]
exposure inside a pressurised chamber" is not a telescope observation — real forbidden lines are
collisionally suppressed at any density a lab chamber could ever reach, so the mechanic is a
**replication attempt that is structurally guaranteed to fail**, evidenced by the failure itself,
which is exactly what makes it "the design's best moment": the player is *supposed* to get this
negative result, once, as real information rather than a mistake to avoid. Nothing in the codebase
today records a failed attempt as usable evidence — `CapturedSpectrum`/`SpectralPlateItem`'s
blank/exposed pattern only ever holds a real, successful capture. A faithful build wants a new
pseudo-target with no lines (the same "no lines of its own" shape `RTG_GLOW`/`ICE_LENS` already use)
reached through a **different interaction than the sky telescope** — some existing pressurised
volume in the world (this mod already simulates real room pressure; the chamber does not need to be
a new block, only a new thing the spectrograph can be pointed at) — always returning the same
informative null. Concretely: `ObservationTarget.LAB_CHAMBER_ATTEMPT` (no lines, like `RTG_GLOW`),
capturable by using the spectrograph against a sealed room read as already at laboratory pressure
(any pressure at all, since the point is that *no* chamber pressure works), always yielding a blank
[O III] reading — reuses the entire existing capture→plate→claim pipeline, with one new capture
entry point instead of a telescope aim. This is a real, buildable shape, but it is a UI/interaction
decision (exactly which existing pressurised space counts, and what tells the player where to try)
that wants its own short review before being built, the same discipline §5.2 already applies to the
Atlas ritual: *"do not build any of this from this section alone."*

**What is deliberately not done here:** substituting either claim's evidence to whatever the current
roster happens to already share, the way claim 1 substituted Sun→two-nebulae. That substitution
preserved claim 1's actual point (the same line from two unrelated objects proves one shared
chemistry) with zero new content. Neither claim 2 nor claim 3 has an available substitution that
preserves *their* actual point without either inventing weak astronomy (a line-share with no
non-destructive-assay story) or quietly dropping the negative-result mechanic entirely, which
§3.3's own text calls out as the one moment worth protecting. Recorded here rather than forced.

---

## 4. The verb — laying evidence on a figure

1. Open the archive (§5). A claim is outlined on the atlas.
2. Drag plates from the drawer onto the figure's vertices. Free, reversible, costs nothing.
3. Press **Resolve**.
   - **It holds.** The figure lights, the plates are consumed — filed as the evidence — and the
     claim's unlocks open.
   - **It does not.** Nothing is consumed. The combination is recorded as **refuted** and stays
     drawn on the atlas.

### 4.1 Why there is no penalty for a wrong resolve

Because the search space is already bounded by the only thing that matters: **you can only lay a
plate you own.** A claim about a nebula you have never photographed cannot be guessed at, at all.
The cost of research is the cost of *observation* — exposures, plates, and being in the right place
at the right time of night — and that cost is already real and already gated by
[astra-incognita.md](astra-incognita.md)'s instruments.

Adding a punishment on top would be a second cost invented to make the first one feel expensive,
which is the lazy shape rule 8 refuses. And the refuted marks are not a punishment: an atlas
gradually filling with struck-out attempts is **a working observer's notebook**, and it narrows the
space every time.

### 4.2 What a plate is worth

A filed plate is spent. Two plates of the same object are two pieces of evidence, so supporting two
claims from one object means going back out and exposing again — under whatever sky conditions that
object needs. That is the loop, and it needs no currency: **the plate is the currency, and it is a
physical object with a real spectrum on it.**

> **Superseded by §4a below.** This section's "plate" was written when acquisition still meant a
> physical `SpectralPlateItem` changing hands — retired by
> [astra-telescope.md](astra-telescope.md). A capture today writes directly into
> `ResearchState.capturedTargets` with no item produced at all, and the confirmed answer to "is a
> capture spent or does it stay" (asked directly, this session) is **it stays** — a captured target
> is a standing fact about what you have observed, read again by every claim that wants it, not a
> consumable laid down once and gone. §4a is the real verb that now sits between "captured" and
> "usable as evidence."

## 4a. Identification is earned: reading a spectrum for real

### 4a.0 The hole this closes

`ResearchState.identified` already exists as a field. Nothing before this section ever wrote to it
through play — `ClaimResolvePayload` reads `capturedTargets` straight into `Claims.evidenceFor` and
treats a bare capture as already-usable evidence. §3.1's own three-row table (Unresolved → Observed →
Identified) was designed correctly and never finished: the middle-to-last step had no verb. This is
also, independently, the direct answer to "I don't understand how research works, I expected
something more like Thaumcraft" — there was, genuinely, nothing to do between aiming a telescope and
a claim resolving itself. §4a is that missing middle.

### 4a.1 Why this is not §1's refused minigame

§1 refused a puzzle "with no relationship to anything the aspects meant." The test for whether this
section repeats that mistake is simple: **is the thing the player manipulates the actual physical
quantity, or a stand-in for it?** Here it is the actual quantity — a captured object's real
`SpectralLine` wavelengths, already computed and already real (`WavelengthColor`, `CodexPortTest`).
Nothing in §4a.2 below is invented data the puzzle needs to function; every number on screen is a
number the sim already produced for other reasons.

### 4a.2 The verb — reading a spectrum for real, not dragging onto a marked spot

Mocked up twice this session, and the first pass (a bright band pre-marked at the exact right pixel,
drag the obviously-matching filter onto it) was correctly called out as **too simple to be a
research verb at all** — a single obvious target with no real reading involved. The corrected shape:

1. Selecting a captured, not-yet-identified object in the atlas's node pane opens its **spectrum
   strip**: the real, continuous rainbow a prism spreads white light into, with a live curve drawn
   over it — height standing for brightness at that wavelength, the same picture a real
   spectroscope's readout gives.
2. **The curve is genuinely noisy, and most of it is not a line.** A handful of broad, low bumps sit
   on the curve — real instrumental/sky noise, not a real emission — alongside one or more narrow,
   tall peaks that *are* real lines. Telling them apart by shape (narrow and tall vs. broad and low)
   is the actual skill being asked for, the same judgement a real spectroscopist makes before
   trusting a reading.
3. **A real line's position is shifted from its catalogue (rest) wavelength by the object's own real
   motion** — a small amount, different for every object, never shown as a number up front. This is
   not an invented obstacle: it is the same real physics (Doppler shift) that lets real astronomers
   measure how fast a star or a galaxy is moving, applied here for the first time in this tier. It is
   also, mechanically, exactly what makes the verb non-trivial: a player cannot simply memorise "H-α
   is always at this pixel" and drag blindly — they have to find *this object's* peak by eye, every
   time.
4. The player **marks a candidate position** by pointing at the curve (a click, in the mockup — the
   real UI's exact input is a leaf-plan question), then applies a **filter token** — a real named
   wavelength (H-α, [O III], and so on, matching `SpectralLine`'s own catalogue) — to that candidate.
   Three honest outcomes, distinguished rather than collapsed into one failure (rule 18):
   - The candidate isn't above the noise floor at all → *"that is just noise."*
   - It is a real peak, but this filter's rest wavelength doesn't land near it once the object's own
     shift is allowed for → *"a real peak, but not this filter's colour."*
   - It matches → locks, reveals the line's name and its plain-language meaning (§6a.4's jargon rule
     in full), and writes `ResearchState.withIdentified(objectId)`.
5. **Filter tokens are reusable, not spent — resolved directly by a bug report on the mockup itself.**
   The first build disabled a token after one placement, which silently made it *impossible* to ever
   place the same real line on two different objects — exactly the situation §4a.6 below needs to
   work at all. A filter is a piece of glass the player owns, the same physical object used again for
   the next reading, not ammunition consumed per use. This also directly answers §14's old open
   question 7 the same way §4.2's plate question was eventually answered: by playing it and finding
   the version that doesn't get in its own way.

### 4a.6 The shared-element claim's own proof, made literal

For a claim like `same_elements` (Orion + Helix), the node pane can show more than one object's strip
at once. Correctly reading H-α on one object's strip and, separately, on another's — each shifted by
a *different* small amount, because each object moves differently — and recognising them as the same
line once the shift is allowed for, is the claim itself, not a metaphor for it. This is the exact
moment [astra-research.md](.) §3.3 describes in prose ("that a star and a nebula share a line is how
we learned the universe has one chemistry"), now something the player's own hands and eyes do rather
than something a tooltip states at them.

### 4a.3 Why a wrong placement costs nothing, same reasoning as §4.1

A filter that does not belong at a position simply does not lock — no penalty, no consumed resource,
by the same argument §4.1 already made about resolving a claim: the real cost already happened
(finding, capturing, gathering the filter itself), and punishing the reading step on top of that
would be inventing a second cost to make the first one feel expensive.

### 4a.4 Interaction note

This needs its own visual mockup before any LDLib2 code, per this session's own standing rule for
anything a player drags and drops — see the artifact accompanying this revision. Whether it lives in
the atlas's existing node pane (§5) or needs a dedicated fourth pane is a leaf-plan question, not
decided here; the mockup is built against the node-pane hypothesis since it reuses a screen this
document already plans rather than adding a new one.

## 4b. Orbital resonance — for things that move, not things that glow

A spectrum strip is the wrong tool for a comet, a passing companion asteroid, or a supernova's
brightening curve — none of them are identified by a wavelength, they are identified by **timing and
motion**, and this tier already has real timing data with no consumer: `SupernovaSchedule`,
`CometSchedule`, `PassingBodySchedule` (§2's own fourth bullet already named this gap). The proposed
shape — a small number of rotating rings the player calibrates until their gaps align within the
object's real period, letting a reading "pass through" — is kept as a **named, phased idea** rather
than designed in full here: it needs its own rule-10 table and its own real period numbers pulled
from those schedule classes, not guessed at alongside §4a. Tracked as **M4d** in §12's table, after
§4a (**M4b**) and §2a/§2b (**M4c**) ship and are playtested on their own.

---

## 5. The archive — one block, three panes

> **Assumption, revised 2026-08-20 — see §5.2.** This section originally argued research happens
> at a block rather than a portable book. The user has since asked for the interface itself to
> ride on a personal item, the **Celestial Atlas**, earned through a ritual rather than crafted —
> §5.2 records that idea. What follows is not overturned so much as reassigned: the three-pane
> screen below still describes the *content* of the interface, and still may end up needing a
> physical station for the *resolve* verb specifically (laying physical plates is a real-object
> action in a way browsing is not) — but the item is what opens it, and whether a separate station
> block still exists at all is now an open question rather than a settled one. Read this section
> as "the atlas screen's design," not "the atlas block's design."

`astronima:plate_archive`, and its screen is the atlas. Layout is
[codex-rework.md](codex-rework.md)'s kit at the Wide breakpoint, three panes:

- **Left rail — branches.** The claim groups, with a held/total count each. This is the only place
  in the tier where a progress number appears, and it is a count of things, not points.
- **Centre — the atlas.** The sky in projection (§6), pannable and zoomable, with object nodes at
  their real positions and claim figures drawn over them. `NODE_FOCUS` (a `springStep`) centres a
  selection.
- **Right — the node pane.** For an object: its plate, its lines, its codex link. For a claim: its
  figure, its vertices with what is laid on them, what it unlocks, and **Resolve**.

Every interactive region is one declared box driving draw, hover, tooltip and hit-test (rules 20,
23, 27). The plate drawer is a real slot row on the block, not a virtual list — a plate you can see
in an inventory is a plate rule 9 is satisfied by.

### 5.1 The block is readable without opening it

Rule 9: a block holding state the player can act on exposes it. The archive's field indicator is a
small lit-plate count on its front face, and its model shows drawers filling as it holds more. A
cabinet you have to open to know is empty is the rule-9 failure exactly.

### 5.2 How the Atlas is earned — the ritual and the note

**Status: a rule-10 plan.** Six leaves below, each answering the six open questions the original
draft of this section left standing, in the same order. Nothing here is built yet — this is the
written plan rule 10 requires *before* any of it is coded, not the code itself.

**The problem it answers.** Any fixed recipe, however obscure, ends up on a wiki within a week, and
the moment that page exists, "find it yourself" is dead — the player is one search away from a
correct answer that cost them nothing. Thaumcraft's own research eventually died this way: staring
at the Thaumonomicon's puzzle was never actually necessary once somebody posted the aspect graph.

**The shape that survived all six decisions:** the Atlas is earned at the *same* `astra_altar`
block the precipitation ritual already uses, built into a second, per-world-determined arm figure
that the altar recognises by its anchor material rather than by a new block, a new screen, or a new
piece of machinery. A note — a rare, per-world-seeded find, not a dungeon loot table this mod does
not have — names that world's actual required shape in generated, always-correct prose, and is
spent as the ritual's own catalyst when it succeeds. Reusing the altar's already-built, already-
tested arm/boundary detection is the whole reason this plan is small: five of the six leaves below
are extending something proven, not inventing a new mechanism, and the sixth (the note) is a rare
find off equipment the player already has from the moment they reach this tier.

#### Leaf 1 — `AtlasRitual`: the one seeded call everything else reads from

| | |
|---|---|
| **Does what** | A Minecraft-free (`sim/astra`, rule 1) pure function of a world seed: `AtlasRitual.forWorld(long seed)` deterministically picks an arm count (2–4, matching `AstraAltarBlockEntity.MIN_ARMS`/`MAX_ARM_LENGTH`'s existing bounds), which of the 4 cardinal directions carry an arm, and an anchor material from a small curated pool of blocks the player already has reachable by the METAL tier (candidates: `hull_plate`, `insulated_hull_plate`, `power_cell` — never `asterium_block`, which stays reserved for the precipitation ritual so the two figures cannot be confused by material alone). Same call also renders the note's full display text describing that exact shape, in-fiction prose, off the same picked values — never a second, independently-written copy (rule 46; this is Q4's answer). |
| **Player does what** | Nothing directly — this is the shared source of truth the altar and the note both read. |
| **Player sees what** | Indirectly, through Leaf 3 (the altar) and Leaf 4 (the note). |
| **Learns it how** | N/A — a determinism guarantee, not a player-facing mechanic on its own. |
| **Fails how** | If the note's text and the altar's actual accepted shape are ever generated by two different calls, they can drift and produce a note that lies — the single worst failure this design can have (§9's honesty rule). Leaf 1 makes that class of bug structurally impossible: there is exactly one call, and both consumers read its output rather than re-deriving it. |
| **Proven how** | A plain JUnit test: `AtlasRitual.forWorld(seed)` called twice with the same seed returns identical values (determinism), and the note text generated for a given shape, parsed back, names exactly that shape — proving the text and the structure can never disagree, by construction rather than by discipline. |

**Combinatorial size (Q1's answer):** 3 arm counts × (up to 11 direction subsets, C(4,2)=6 + C(4,3)=4 + C(4,2..4 as applicable)=1) × 3 anchor materials ≈ 90-something distinct shapes — large enough that guessing blind is not a realistic strategy, small enough that a correct build, once known from the note, is an ordinary METAL-tier construction job. First-draft numbers, the same honesty `oxygen.md` §1 gave its own undecided figures — tune once this is actually built and played, not before.

#### Leaf 2 — sharing the altar's arm/boundary detection instead of forking it

| | |
|---|---|
| **Does what** | Extracts `AstraAltarBlockEntity.detectArms`/`hasClosedBoundary` into a shared, parameterised static utility (anchor-block predicate + arm-count bounds in, matched arms out) that both rituals call — rule 46: one geometry-detection mechanism, not two that could quietly drift apart. |
| **Player does what** | No change to the existing precipitation ritual's own building or activation. |
| **Player sees what** | No change — this leaf is a pure refactor underneath behaviour that already works and is already tested. |
| **Learns it how** | N/A. |
| **Fails how** | A regression here would silently change the precipitation ritual's own detection — guarded by leaving `AstraAltarBlockEntityTest`'s existing scenarios green through the refactor, unmodified, as the proof nothing shifted. |
| **Proven how** | Existing precipitation-ritual gametests re-run unchanged and green after the extraction (the refactor's own acceptance test), plus a new unit-level check that the extracted utility, called with `asterium_block`/2–4 arms, returns exactly what the inlined version used to. |

#### Leaf 3 — the altar recognises a second figure

| | |
|---|---|
| **Does what** | `AstraAltarBlockEntity.activate()` runs Leaf 2's detector twice — once for `asterium_block` (existing precipitation ritual, unchanged), once for the current world's `AtlasRitual.forWorld(seed)` anchor material and shape. Whichever one actually matches what's built decides which ritual runs; building neither, or an incomplete/wrong one, gives `NO_ARMS`/`NO_BOUNDARY` exactly as today. A successful atlas-shape activation additionally requires the note (Leaf 4) held in the player's hand or the altar's own slot, consumed on success — Q2's decision: no new block, no new screen, the same altar earns a second working. |
| **Player does what** | Builds the per-world shape named on their note around an `astra_altar` using the anchor material the note names, holding or feeding the note itself, then activates the altar the same way as any precipitation ritual. |
| **Player sees what** | The altar's existing `statusMessage()` gains an atlas-ritual branch (`RUNNING`/`COMPLETED` text naming the Atlas rather than asterium grains) — the same honest, in-world instrument the precipitation ritual already has, not a new UI. |
| **Learns it how** | Entirely from the note (Leaf 4) — there is deliberately nothing else to read, per this section's whole thesis. |
| **Fails how** | Wrong material, wrong arm count, wrong directions, or no note: `activate()` returns the same `ActivationResult` values the precipitation ritual already uses for "not yet," so a wrong attempt reads as "keep trying," never as a crash or a silent no-op. |
| **Proven how** | A gametest building the *wrong* shape for a fixed test seed (confirms it does not fire the atlas branch and does not consume anything), then the *right* shape with the note in hand (confirms `celestial_atlas` is granted and the note is consumed) — rule 12's plan-then-mutate discipline applied to a new mechanic before it exists, not after. |

#### Leaf 4 — the note

| | |
|---|---|
| **Does what** | A new item, `astronima:atlas_note`. Its tooltip is `AtlasRitual.forWorld(seed)`'s generated text (Leaf 1) — never hand-written flavour, so it is always correct for *this* save, the same discipline `SpectralPlateItem`'s tooltip already holds. **Revises the original "found in a dungeon" idea (Q3):** this mod has zero structure-generation or dungeon loot-table infrastructure today (checked directly — no jigsaw pieces, no structure registry, nothing under `worldgen/` but the chunk generator itself), so a dungeon is its own multi-leaf project bigger than the ritual it would gate, disproportionate to what this leaf actually needs. Instead: a rare item drop from `AstraCollectorItem`'s own sweep, the same "rare find" shape `astronima:rtg_core` already establishes (a small fixed chance per activation) — reachable from the moment a player has *any* astra-tier equipment, ties the note's discovery to the same field the whole tier is about, and needs no new world-generation code at all. |
| **Player does what** | Sweeps with an astra field collector, as they already do for asterium grains, until the rare drop happens. |
| **Player sees what** | The item itself, with its full, correct instructions as its own tooltip — rule 9 satisfied by the object being the instrument. |
| **Learns it how** | Reading the item. Nothing else names this drop exists in advance — discovering that the collector can produce it at all is itself part of "find it yourself," consistent with this section's whole premise. |
| **Fails how** | A note that somehow described a shape the altar wouldn't actually accept would be the worst possible bug here (§9); Leaf 1's single-seeded-call design makes it structurally unreachable rather than merely tested against. |
| **Proven how** | A gametest sweeping with a collector enough times (or with the drop chance stubbed to 1 for the test, matching how other rare-find probabilities are already tested elsewhere in this codebase) confirms the note can actually drop and that its tooltip text matches `AtlasRitual.forWorld(seed)` for the test's own fixed seed. |

#### Leaf 5 — the reachability guard (Q6)

| | |
|---|---|
| **Does what** | `celestial_atlas` moves out of `NoDeadEndsTest.NO_SOURCE_EXEMPT` — it now has a real path — but that path is a procedurally-generated ritual `CraftingTree`'s five closed `Source` kinds structurally cannot represent (no per-world-seeded kind exists, and inventing one for exactly one item is not earning its keep). Decided: an explicit, argued exemption stays, same shape `telescope`/`display` already carry there, with its own comment updated to say *why* — "reachable via `AtlasRitual`/the altar, not via any `CraftingTree.Source`" — rather than silently removed, which would make the guard forget an item it used to know was worth watching. |
| **Player does what** | N/A — this is a test-suite bookkeeping leaf. |
| **Player sees what** | N/A. |
| **Learns it how** | N/A. |
| **Fails how** | If a future refactor ever gives `celestial_atlas` a real `CraftingTree.Source` after all, `NoDeadEndsTest.theNoSourceExemptListHasNoStaleEntries` already exists and already catches a stale exemption exactly like this one — no new guard needed, the existing one already generalises. |
| **Proven how** | The updated exemption comment compiles and the existing stale-entry guard stays green (nothing to newly prove; the point of this leaf is that nothing *needs* to be re-proven). |

#### Leaf 6 — multiplayer scope (Q5)

| | |
|---|---|
| **Does what** | Per-world, not per-player: `AtlasRitual.forWorld(seed)` is keyed off the world seed alone, the same pattern `AstraAltarBlockEntity.FLARE_SEED`/`AtmosphereEvents` already use for a per-world-constant value derived once and shared by everyone on the server. One note, one required shape, shared — not multiplied per player. |
| **Player does what** | Any player on a server can use a note any other player found; the first successful ritual on a server does not consume anyone else's chance to try (materials/anchors are the real cost, not a one-time flag). |
| **Player sees what** | No per-player state to display — the note itself is the only thing that needs to exist, and it exists as an ordinary item any player can hold. |
| **Learns it how** | N/A. |
| **Fails how** | A per-player implementation would have silently multiplied "find your own note" by server population — decided against specifically to avoid that, not overlooked. |
| **Proven how** | A unit test: `AtlasRitual.forWorld(seed)` takes no player-identifying input at all in its own signature — the API shape itself makes a per-player variant impossible to introduce by accident. |

**What today's code still deliberately does not do, per rule 8's honesty clause:** none of the six
leaves above are built yet. The item still has no recipe, no loot table entry, no ritual, and shows
an empty JEI page (`JeiCoverageTest.DELIBERATELY_BARE`) rather than a lying one — correct for a plan
that has been written but not implemented, same as before, only now there is a real plan behind the
empty page rather than an idea.

---

## 6. The animated sky behind it

### 6.1 It is a chart, not a camera

The obvious build is to run `AsteroidSkyRenderer` into a GUI framebuffer. That is the wrong shape,
and noticing why saves the harder half of the work: **an atlas is a projection of the whole sky, not
a view from a point in it.** A camera render shows you the part you are facing. A chart shows you
all of it at once, which is what a map is for.

So the atlas is backed by an **equirectangular all-sky texture**, rendered from the same sources the
world sky draws from:

| Layer | Source, already built |
|---|---|
| The galactic band and its nebulosity | the `galaxyBand` fragment shader — its noise sampled into the projection rather than onto a sphere |
| Stars, six colour buckets | `AsteroidSkyRenderer`'s own star field |
| Named nebulae, three kinds | `NamedSkyObjects` + `nebula` / `reflectionNebula` / `planetaryNebula` |
| The galaxy | `galaxyDisk` |

Drawn once into an offscreen target and re-rendered only when something changes — not per frame.
Rules 53, 54 and 55 are all about exactly this class of mistake, and a screen the player leaves open
while reading is the worst possible place to make it.

**The Milky Way runs across the chart as a diagonal sweep.** That is what an all-sky map looks like,
and it is the "полоска туманности" the brief asked for, arrived at by being correct rather than by
drawing one.

### 6.2 What actually moves

The chart is static; four things on top of it are not, and all four are driven by models that exist:

1. **The drift.** `SkyRotation` moves the observable window; the atlas marks what is above the
   horizon *now* and dims the rest. A target you cannot currently observe is visibly unavailable,
   which is the observation-window gate made legible instead of explained.
2. **Scheduled events.** `SupernovaSchedule`, `CometSchedule`, `PassingBodySchedule`,
   `OccultationSchedule` — drawn as live markers at their real positions, appearing and leaving on
   their own schedules.
3. **Twinkle.** Per-star, from a hash of position and time. Cheap, and the only purely decorative
   thing in this document.
4. **Selection and hover** — [codex-rework.md](codex-rework.md) §4.2's motion roster.

### 6.3 The honest risk

Projecting the band shader into a chart means running it outside the geometry it was written for,
and **rule 50 exists because a fragment shader that draws past the geometry carrying it is a bug
this project has already had.** The projection pass must be written and checked as its own leaf,
with rule 2 applied — decompiled sources opened, not recalled.

Fallback if the shader will not project cleanly: sample it on the CPU into the texture at load. The
same noise, one-off cost, no pipeline risk. Named now so it is a decision rather than a scramble.

---

## 6a. The chart's visual identity, rewritten after rejection

> **§6a was never built, and the built screen was rejected a second time in play —
> see [astra-atlas-redesign.md](astra-atlas-redesign.md).** Every decision in this section stands
> unchanged there. What that document adds is the layer this one does not have (motion: opening,
> idle, per-kind node movement, and the identification payoff), the fix for §6.3's shader risk
> (LDLib2's `ShaderTexture` is an unimplemented stub in the version this project builds against, so
> §6.3's CPU-baked fallback is now the only path and therefore the plan), the world skybox's own
> "animations exist but are tuned below perception" finding, and an honest diagnosis of why the
> research reads as linear.

### 6a.0 What was wrong, named plainly

`AtlasUi` as built draws every object node as `sdf(colour, radius)` — a flat coloured (or grey)
circle, identical in shape to every other object regardless of what kind of thing it is — and every
claim as a five-pixel rotated rectangle between two circles. Two real objects, an emission nebula
and a galaxy, drew as the same dot in different colours. This is the same mistake named and refused
once already in §2's own third bullet ("the colour palette is derived, not chosen... nothing in this
tier is purple because somebody liked purple") — except it was never actually reached: the palette
*was* derived correctly (`WavelengthColor`, real physics), but the **shape** carrying that colour was
invented anyway, flat and identical for everything, which is its own version of the same mistake one
level up.

### 6a.1 Research performed before rewriting (rule 8)

- **Outer Wilds' Ship Log, Rumor Mode.** Its actual design lesson is not its force-directed layout
  (this tier explicitly refuses that shape — §2's whole thesis is that position is *given*, by the
  real sky, not chosen for readability) but its **interaction pattern**: select a node, its facts
  appear in a dedicated reading pane, and *lines to other nodes exist only once both ends are known*
  — nothing is ever a link to a mystery. That last part is already this document's own
  claim-visibility rule (§3.2/§6.2 antecedent, kept from v1's telescope document) and Outer Wilds is
  independent confirmation it is the right rule, not a new one adopted from it.
- **Subnautica's Databank.** Every entry is the same shape: a title, one clear representative image,
  short body text in plain language, and category tags — never a wall of numbers. This is the direct
  model for the node pane's (§5) content, and for this tier's own "no jargon without an immediate
  plain-language gloss" writing rule (§6a.4).
- **Astral Sorcery's constellation figures.** Drawn as the literal star pattern, not an abstracted
  glyph standing in for it, with real glow and real line weight, on a real starfield background —
  confirmation that "the claim figure looks like the actual objects it connects, not like a UI
  widget," which is exactly the fix below.

### 6a.2 Object nodes carry their own kind's real shape, not a dot

`NamedSkyObjects.Kind` already exists (`EMISSION`, `REFLECTION`, `PLANETARY`, `GALAXY`) and
`AsteroidSkyRenderer` already draws four visually distinct primitives for exactly those four kinds
(`nebula()`, `reflectionNebula()`, `planetaryNebula()`, `galaxyDisk()`, dispatched by `Kind` today).
The atlas node for an object reuses **that same visual identity, small**, rather than inventing a
fifth shape language for the chart:

| Kind | Chart icon, unresolved (dim outline) | Chart icon, identified (lit) |
|---|---|---|
| `EMISSION` | a faint cloud silhouette outline, the emission nebula's real soft-edged shape | filled soft red/teal cloud, coloured by its representative line |
| `REFLECTION` | the same cloud silhouette, star-flecked | filled blue, star-flecked |
| `PLANETARY` | a faint ring outline | a filled/lit ring |
| `GALAXY` | a faint elongated-disc outline | a filled, tilted elliptical disc |

An unresolved object is not a grey circle indistinguishable from every other unfound thing — it is
**visibly the outline of the specific shape it will turn out to be**, which is §3.1's own
"unresolved smudge is the load-bearing state" argument, actually delivered this time rather than
approximated by a generic dot in a duller colour.

Practically, this is a small fixed set of baked icon textures (one per kind × resolved/unresolved,
eight total) rather than a live 3D dispatch reused from the sky shaders — reusing the *shapes and
palette* those shaders already establish (rule 46: the same visual facts, not a re-derivation of
them from scratch) without paying a second shader-in-a-GUI risk on top of §6.3's already-named one.

### 6a.3 Claims are drawn as constellations, not connector lines

A claim's figure keeps §3.2's concept (line segments joining the positions of its evidence objects)
and fixes the execution: a soft-glowing stroke with rounded end caps anchored at each object's own
icon centre (not a bare rotated rectangle floating independent of the icons it touches), in the
three-way colour split already correctly designed and kept from the old build — held (green, lit),
refuted (dim red, struck-through feel), outlined (pale, dotted stroke) — because that three-colour
split was validated in play and was never part of the complaint; only the line's own weight and its
disconnection from the nodes it joins were.

### 6a.4 The node/claim reading pane, and the plain-language rule

Selecting a node opens a reading pane in Subnautica's own shape: one representative icon (the same
kind-shaped art as §6a.2, larger), a short plain-language description, and — for an object only — its
matched line(s) named in the same plain language. Per this session's standing instruction, jargon
such as *"vacuum," "spectral lines," "forbidden lines"* never appears undefined: if a real physics
term is the correct word, the very next clause says what it means in ordinary language, in the pane
itself, not deferred to a separate codex page the player has to already know to open. A claim's pane
states, in one sentence, what owning it actually means for the player ("you can now build ..." /
"you can now read ..."), never a bare id or a bare "+1 unlocked."

### 6a.5 What stays exactly as designed, unaffected by this rewrite

§2's core thesis (the tree is the sky), §3's two node kinds and their state machine, §4's
lay-evidence-and-resolve verb, §5's three-pane layout and branch rail, and §6.1–6.3's backdrop plan
are all concept, not execution, and none of it was the complaint. §6a only replaces *how a node and
a claim actually draw*.

---

## 7. What a claim unlocks — and the rule 6 problem

### 7.1 The problem, stated plainly

Rule 6 says nothing ships unobtainable, and `CraftingTree` proves it by walking recipes from an
empty inventory. **The first research-gated recipe makes that proof false without breaking it.** The
tree will happily report an item craftable because its ingredients are craftable, while a player who
has not held the claim can never make it. The guarantee becomes a guarantee about the wrong thing,
silently, which is the worst failure mode a guard has.

### 7.2 The fix, before the first gate ships

`CraftingTree` gains a **gate** on a node: a recipe is reachable when its ingredients are reachable
**and** its gate is reachable. A claim's reachability is the reachability of the evidence it wants —
which is the reachability of the plates, which is the reachability of the instruments and the
observability of the targets. The proof becomes a joint walk over items *and* research, from nothing.

Two guards, both new, both required before M5 lands anything:

- `ResearchReachabilityTest` — every claim is reachable from the empty state, and every gated recipe
  is reachable from the empty state through its gate. Mutation: gate a recipe on a claim whose
  evidence needs an object with no reachable instrument, and confirm it goes red.
- `ResearchCoverageTest` — **every claim unlocks something** (a recipe, a codex page, or another
  claim), and every unlock is owned by exactly one claim. This is rule 32's shape applied to
  progression: a claim the player is right to ignore is worse than no claim. Walked over the
  registry, not listed (rule 29).

### 7.3 What the unlocks are

Recipes (the tier's own instruments and the stages of the isolation stack), codex pages (a page per
line and per claim, per [astra-incognita.md](astra-incognita.md) §8.1), and other claims. Nothing
else — no stat bonuses, no passive buffs. This tier's rewards are **things you can build and things
you can now read**, which is the same currency the rest of the mod pays in.

---

## 8. State, and where it lives

`sim/magic/Research` — Minecraft-free (rule 1): the claim registry, the evidence rules, and the
resolve function, all testable with no world.

`ResearchState` — per player, server side, saved. Held claims, identified objects, refuted
combinations. Rule 5 applies: versioned, with a fixture test, and **rule 60 applies the first time
its shape changes** — changing a saved record's wire format is changing every save that already
exists.

Rule 26 applies to every screen above it: the atlas is drawn on the client and reads a **published
reading**, never the server's own object. The archive syncs the player's research state the same way
`CoherenceReading` already syncs the coherence survey.

And the debug command, per this project's standing rule that a mechanic ships with a way to set and
read its state: `/astronima research` — list claims and states, hold a claim, revoke one, grant a
plate of a named object. It is also this system's honest first consumer (rule 13), the same way
`/astronima magic coherence` landed the τ model before the meter existed.

---

## 9. Debt, and the GDD's "Cosmic Madness"

[PLAN.md](../PLAN.md)'s Astra Incognita GDD describes a Warp analogue — hallucinations, gravity
failures, phantom mobs. [astra-incognita.md](astra-incognita.md) §8.5 describes **decoherence debt**:
your instruments begin *agreeing with each other when they should not*, with no audio cue at all,
and the only tell is an analog gauge.

The second is better and it is already designed, for a reason worth keeping written down: a hazard
announced by a screen effect is a hazard the player waits out. A hazard that corrupts *the readings
you are making decisions from* is a hazard that changes how the tier is played. It is also the only
horror mechanic that could not exist in a mod without this one's instrument layer.

**Both are out of scope here.** Debt is M6, after the loop in M1–M5 is real, and it gets its own
leaf plan. Named now only so the GDD's version is not built by accident later.

---

## 10. Rule-10 plan — the research loop as a whole

| | |
|---|---|
| **Does what** | Turns observations into understanding: a player photographs real objects at real sky positions, matches their lines to a catalogue, and lays those plates as evidence on claim figures that unlock the tier's recipes and pages |
| **Player does what** | Points the spectrograph at something that is up right now; develops a plate; brings it to the archive; identifies its lines; finds a claim whose figure fits what they hold; lays the plates and resolves |
| **Player sees what** | The atlas: their own sky, with unresolved smudges where they have not looked, lit nodes where they have, dotted figures for claims they cannot yet support, and struck-out segments where they were wrong. The block's own face shows how full the archive is |
| **Learns it how** | The outlined figure is the hint (§3.2); the codex page for each line and claim teaches the real physics; JEI points a gated recipe at the claim that opens it |
| **Fails how** | A wrong resolve consumes nothing and marks the attempt visibly. An exposure of a target below the horizon refuses and says which. A claim whose evidence you do not hold cannot be resolved at all, and the pane says which vertex is empty |
| **Proven how** | `ResearchReachabilityTest` (§7.2), `ResearchCoverageTest` (§7.2), a save fixture (rule 5), and a GameTest scenario that walks the whole loop through the doors a player uses — expose, identify, lay, resolve — and asserts the gated recipe becomes craftable **only** after the claim holds (rule 13) |

---

## 11. Test plan (rule 12)

**Variants.** A claim with one vertex, two, and five. A claim whose evidence includes a *negative*
result (§3.3's third row). Two claims wanting the same object. Zero claims held; all claims held. A
plate laid on the wrong vertex of the right claim. The same plate laid twice. A refuted combination
re-proposed. An object with no plate. An object above and below the horizon. Locale EN and RU (rule
31).

**Player behaviours.** Resolves with an empty figure. Fills every vertex with the same plate. Lays
plates, closes the screen, reopens it — is the arrangement still there, and *should* it be. Grants
themselves a claim with the debug command and then tries to craft its gated recipe. Breaks the
archive block with plates inside. Two players research on the same server, and neither one's state
leaks into the other's atlas.

**World events.** A supernova fires while the atlas is open — the new node must appear without a
reopen. A resource reload while the screen is open. The player's dimension changes. A claim's
definition changes across a version and a save from before it is loaded (rule 60).

**Expected outcome** — per row at each leaf's own plan. The headline claims: a gated recipe is
craftable if and only if its claim is held; a wrong resolve consumes nothing; a refuted combination
survives a save/load round trip; and every claim is reachable from an empty world.

**Deliberately uncovered.** Whether the atlas looks good, and whether the sky projection reads as
the sky (rule 4's `runClient`, plus a PLAYTEST.md section — this one genuinely needs eyes). Every
node's *position* is arithmetic held against `NamedSkyObjects` and the projection (rules 15, 38).

**Then prove each test can fail (rule 12's second half).**

- Remove the gate check from the recipe and confirm the loop scenario goes red. If it stays green
  the test is asserting the claim was held rather than that the gate did anything — rule 13's exact
  trap.
- Point one claim's evidence at an object with no reachable instrument and confirm
  `ResearchReachabilityTest` catches it.
- Delete a claim's unlocks and confirm `ResearchCoverageTest` catches it (rule 33: the planted case
  must be real, not a comment).
- Shift one node's projected position by a pixel-equivalent in the projection maths and confirm the
  geometry test catches it — a chart whose positions are not held is a chart that will drift.

---

## 12. Phase plan

| Phase | Needs | Ships | Payoff on its own |
|---|---|---|---|
| **M0** | — | this document | the tier stops being mechanisms with no progression |
| **M1** | — | `sim/magic/Research`, `ResearchState`, save fixture, `/astronima research` | **built** — see [astra-research-m1.md](astra-research-m1.md) |
| **M2** | M1, [codex-rework.md](codex-rework.md) C0–C2 | `plate_archive` block, the three-pane screen, nodes at real positions, **static** sky chart | you can see your own sky and what you have not looked at — **partial: nodes at real positions built, see [astra-research-m2a.md](astra-research-m2a.md); the block, the rail, the node pane and the real §6.1 backdrop are still open** |
| **M3** | M2 | the projection pass, drift, live events, twinkle | the atlas becomes the thing the brief asked for |
| **M4** | M2 | laying evidence, resolve, refuted marks, the first three claims (§3.3) | **partial — two of three claims built** (`SAME_ELEMENTS`, evidenced differently than §3.3's own prose, see [astra-research-m4a.md](astra-research-m4a.md); `METAL_ASSAY`, evidenced by a substituted object pair, see §3.3.1). The research loop is playable end to end for both — §4a below found and closed the hole that made capture alone instantly-usable evidence. **The third (§3.3's negative-result claim) needs a lab-replication apparatus that does not exist yet; §3.3.1 records the shape, not yet built** |
| **M4b** | M4 | §4a's decode verb: the spectrum-strip/filter-token interaction, `ResearchState.withIdentified` actually earned through play, `ClaimResolvePayload` reading identified objects rather than raw captures | a captured target stops being automatically-usable evidence — the missing middle step from §3.1's own three-state table is real — **designed, not yet built; see [astra-research-m4b.md](astra-research-m4b.md)** |
| **M4c** | M4b | §2a (cartography opens a branch) + §2b (lens tiers gate reach, `NamedSkyObjects` required-tier fact, the honest too-faint failure) | reaching a new kind of object is an event, not a number quietly increasing; the atlas's left rail is not simply all-present-but-dim from the start |
| **M4d** | M4c | §4b's orbital resonance, for schedule-driven objects only — named and phased, not designed in full yet | `SupernovaSchedule`/`CometSchedule`/`PassingBodySchedule` finally have a player-facing consumer |
| **M5** | M4c | `CraftingTree` gates, both new guards, JEI pointers, a codex page per claim | research unlocks things, provably without breaking rule 6 |
| **M6** | M5, A4 | decoherence debt (§9) | the price |

**M1 first, and M5's guards designed before M4 ships a single gate.** The reachability proof has to
exist before there is anything for it to be wrong about — rule 43: landed means ending, not
touching.

---

## 13. Refused, and why

- **Research points.** The GDD's "Knowledge Shards — Solar / Void / Vector revelation" is an
  abstract currency with no referent. Plates are physical, individual, and already built. §4.2.
- **A shuffle-until-it-fits puzzle over an invented graph.** §1. It would be a minigame with the
  science glued on. **Not the same thing as §4a's filter-on-a-spectrum verb** — the distinguishing
  test (§4a.1) is whether the player manipulates the real physical quantity or a stand-in for it;
  §4a's is real, this refusal's target was not.
- **Aspects.** [astra-incognita.md](astra-incognita.md) §4 already replaced them with spectral lines
  and the replacement is strictly better: the alphabet is real and every letter is a fact.
- **Golems.** Refused upstream ([astra-incognita.md](astra-incognita.md) §4) — automation is the
  SCADA tier's job.
- **A portable research book.** §5, with the reason and the compromise.
- **Passive bonuses as unlocks.** §7.3.
- **Hallucination effects as the Warp analogue.** §9.
- **A telescope-reach gate that hides an out-of-tier object entirely, with no feedback.** §2b —
  rule 18 forbids a silent failure path; the honest shape is a reticle that still warms up and a
  capture that fails with a plain reason, not an object that behaves as if it were not there.

---

## 14. Open questions

1. **Projection.** Equirectangular is simple and gives the classic all-sky look, but distorts the
   poles badly. A two-circle planisphere is more beautiful and more correct and is worse to pan
   across. Decide with a drawing, not in prose.
2. **How many objects are enough?** `NamedSkyObjects` holds four. A tree of four objects is thin.
   The sun, the moon, scheduled events and heated samples add to it, but the roster wants planning
   before M4 rather than discovering during it. **Partly answered by §2b:** the four existing objects
   already split cleanly two-and-two across lens tiers, which is at least a real shape to plan the
   next objects against rather than a blank page.
3. **Superseded by §4a/§4.2's revision note.** A capture no longer being spent answers this
   differently than originally asked: an object is observed once and stays observed; what is
   per-claim is the *filter-token collection* needed to identify enough of its lines to satisfy a
   given claim's evidence, which is its own tuning question (how many real lines does a claim ever
   need matched at once) rather than the one originally asked here.
6. **§2a's exact charting puzzle.** How many stars, what counts as a complete figure, whether each
   branch has one fixed correct shape or accepts any sufficiently-connected one — named in §2a as
   deliberately undecided pending its own leaf plan.
7. **§4a's filter-token economy — resolved.** Whether a token is consumed on placement or reusable
   is **answered: reusable**, found the same way §4.2's plate question was — by building it
   consumable-shaped, hitting the exact wall that shape produces (a token disabled after one use
   silently cannot support the shared-line claim §4a.6 exists to prove), and fixing the wrong
   assumption rather than working around it. Where a token physically comes from is now also
   answered, by [astra-research-m4b.md](astra-research-m4b.md) §1: crafted, one item per
   `SpectralLine` catalogue entry, from the same optics material the spectrograph and coherence
   meter already use.
9. **§4a.2's exact noise/shift tuning — first-pass numbers picked, not yet playtested.**
   [astra-research-m4b.md](astra-research-m4b.md) §3 commits to concrete first numbers (±1.5 nm
   match tolerance, per-object shifts of 1.5–6 nm, decoys 30–60% of a real peak's height) and the
   input gesture (click the curve, apply whatever filter is held) so the leaf has something to
   build and test — but these are explicitly named there as playtest numbers per rule 41, not a
   final balance pass, and that same leaf names a real gap the numbers don't yet cover: `SUN` and
   `ANDROMEDA_GALAXY` both carry a sodium doublet closer together than double the chosen tolerance,
   deferred to whichever future leaf gives the Sun a `Placement`.
8. **§2b's exact aperture/tier count.** Two tiers fits the four existing objects exactly, but whether
   a third tier exists once the roster (open question 2) grows is not decided.
4. **Multiplayer atlas.** Per-player state is assumed (§8). Whether a station's archive should hold
   *the station's* research rather than one player's is a real design question and a real save-shape
   question, and it is cheaper to answer before M1 than after.
5. **Where do claims live as data?** Datagen owns JSON (rule 3), so claims are generated from a Java
   registry — but a claim references sky positions, plates and unlocks, and rule 48 warns that a
   data-driven model is a fact to read rather than a relationship to assume.
