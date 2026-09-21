# Astra — the content plan

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **adopted 2026-08-30 as the target shape** (was: proposal). The fourth and largest of the
astra documents. Frame: [astra-core.md](astra-core.md). Machinery:
[astra-systems.md](astra-systems.md). Spectacle: [astra-phenomena.md](astra-phenomena.md). **This
one is *how much, and what specifically*** — the Atlas, the research tree, the enumerated roster,
and the VFX program on Photon. **Every count below (~253 nodes, ~180 items, ~40 rituals) stays a
proposal to argue with** — what is adopted is the *shape* (three material kinds, a 21-branch tree,
a ritual grammar, four generative engines), not the arithmetic; population is per-branch, per leaf,
same as every other tier this mod has built. §2's Atlas proposal is superseded in its *scope*
question by [astra-atlas-scope.md](astra-atlas-scope.md) — read that first; this section's screen
content (branches, graph, node pane) still stands as one realm of the resolved shape.

---

## 0. The instruction, and the honest arithmetic

The instruction was *"a hundred times more content than Thaumcraft"*. Thaumcraft 6 shipped roughly
**50 aspects, ~200 research nodes, ~160 items and blocks**. A hundred times that, hand-authored, at
this project's standards — a design document, a rule-10 table, a test plan, mutation proof and a
guarded codex page per mechanic — is not a thing that can be built by anybody.

So the number is met the only way it can be, and it is worth being exact about which half is which:

| | Count | How |
|---|---|---|
| **Hand-authored** | ~250 research nodes, ~180 items/blocks, ~40 named rituals | Enumerated in §5–§7. Roughly 1.3× Thaumcraft, which is already the largest single content push this mod has planned |
| **Generated** | the signature space, the infusion matrix, metastable variants, ritual compositions | §4 and §8. **This is where the multiplier lives** — four engines whose output is combinatorial, so one design and one guard cover thousands of results |

**The claim this document actually makes:** more *authored* content than Thaumcraft, and an output
space larger than it by orders of magnitude — with a fraction of Thaumcraft's authoring burden,
because the volume is computed rather than typed.

---

## 1. The three libraries already bundled, and what each is for

All three are already jar-in-jar'd and shipping ([build.gradle](../build.gradle)). None of this
needs a new dependency.

### 1.1 Photon — every visual effect in the tier

VFX toolkit: Unity-style particle system, trails, beams, a non-linear timeline, node-based shader
graphs and post-processing, all authored in its own in-game editor and triggered from Java by
resource id.

**The feature that matters most here is runtime injection**, and it is the reason this tier's
central rule stops being an aspiration:

> [astra-incognita.md](astra-incognita.md) §9: *every effect in this tier is a calibrated
> instrument. Nothing is drawn that is not derived from the model.*

Photon lets a running effect's parameters be overwritten live, per instance, without touching the
authored asset — `emitter.runtime().emission.emissionRate.set(...)`,
`.physics.gravity.set(...)`, `.startSpeed.set(...)`, `.customData.slot(n, c).set(...)` for GPU
channels. So:

- particle **colour** ← `sim/magic/WavelengthColor` (built, and already guarded by `CodexPortTest`)
- **emission rate** ← astra density at the emitter
- **drift** ← the field gradient
- **turbulence** ← storm state
- **post-process weight** ← whatever the player is standing in

**The authored asset carries the art; the model carries every number.** That is the whole
argument, and it is now a two-line integration rather than a rendering project.

Licence, checked: Photon is CC BY-NC-SA, but **content authored with it — `.fx` files, packs,
graphs — is explicitly not covered.** Every effect we make is ours.

### 1.2 KilaGraph — the research tree, and shader graphs

MIT, built on LDLib2's own node-graph toolkit. Blueprint graphs, RenderType shader graphs,
reusable shader function graphs, plus the editor UI around them.

**The research tree is a node graph.** That is not a metaphor — it is precisely what KilaGraph
exists to render and edit, and the tree in §5 is a graph of ~250 nodes with dependency edges.
LDLib2's own `GraphView` underneath gives pan, zoom, fit-to-children and LOD for free, and LOD
matters at 250 nodes.

### 1.3 LDLib2 — the screens

Already the codex's and the atlas's stack. Taffy layout, LSS styling, `StyleAnimation`,
`ScrollerView`, real widgets. Nothing new to learn.

---

## 2. The Atlas — the Thaumonomicon, done right

`CelestialAtlasItem` exists in code today with no way to obtain it
([astra-research.md](astra-research.md) §5.2). This is what it becomes.

### 2.1 What it is

A personal book that opens the research tree. Earned once per world through a ritual (§7.4), not
crafted.

### 2.2 The screen — three panes, LDLib2 + KilaGraph

| Pane | Holds |
|---|---|
| **Left — branches** | the 21 branches (§5), each with a *held / total* count. The only number in the tier that counts progress, and it counts things, not points |
| **Centre — the graph** | KilaGraph node graph. Held nodes lit, available nodes outlined, locked nodes **visible but unreadable** |
| **Right — the node** | what it is, what it wants, what it unlocks, and **Resolve** |

### 2.3 The half of Thaumcraft worth stealing, stated exactly

Thaumcraft's real achievement was not the puzzle. It was that **you could see the shape of what you
did not have.** Progress was spatial — a region of the map lighting up — rather than a bar filling.

So the locked node is the load-bearing state, and it is drawn as a real thing you can look at: its
position in the graph, its edges, roughly how big it is, and *nothing else*. You can see there is
something there. Working out what is the game.

### 2.4 What is refused, and why it is refused again here

The tile-shuffling minigame. It had no relationship to what the aspects meant — you were
pathfinding, not reasoning — and it was repeatable at no cost with no information gained, so the
optimal play was to shuffle until it worked. Copying it would be inventing a puzzle and gluing the
science on afterwards, which is rule 8's exact shape.

---

## 3. Research — the verb

Two actions, and both are things a scientist actually does.

### 3.1 Scanning — where knowledge comes from

Point an instrument at something and read it. **This is Thaumcraft's scanning verb, kept**, because
it was the good part: it made the world itself the source of research rather than a menu.

| Instrument | Reads | Built? |
|---|---|---|
| Spectrograph + plate | a light source's emission lines | **yes** |
| Coherence meter | τ, six terms | **yes** |
| Astra field meter | density, gradient, phase | no |
| Sounder | the crust's absorption signature under you | no |

A scan yields **evidence**: a plate, a signature, a reading — a physical, individual object, never
a point in a pool.

### 3.2 Resolving — where understanding comes from

A node states what evidence it wants. You lay what you hold onto it and resolve.

- **It holds** → the node lights, the evidence is consumed and filed, unlocks open.
- **It does not** → nothing is consumed, and the attempt is recorded as **refuted**, drawn struck
  through and left on the graph.

**No penalty for a wrong resolve**, because the search space is already bounded by the only thing
that matters: *you can only lay evidence you actually went and got*. The cost of research is the
cost of observation, and that cost is real. A punishment on top would be a second cost invented to
make the first feel expensive.

An atlas filling with struck-out attempts is a working observer's notebook, and it narrows the
space every time.

### 3.3 Negative results count

Some nodes want a **failure** as evidence — an exposure that produced nothing, under conditions
that prove why. The [O III] node is the model: *forbidden lines need a better vacuum than a
laboratory can make*, and the evidence is a successful capture in vacuum **plus a failed one in a
pressurised chamber**.

The game asks you to go and fail on purpose. Nothing else in the mod does that, and it is what
science actually feels like.

---

## 4. The alphabet — real data, no invented tokens

### 4.1 Bands — what the crust takes out

Astra leaves the core with one spectrum and arrives at you missing whatever the rock in between
absorbed ([astra-systems.md](astra-systems.md) §3.3). One band per absorber. From
`sim/ore/Mineral`, which already holds real densities, susceptibilities and metal fractions:

| # | Band | Mineral | What seeing it means |
|---|---|---|---|
| 1 | Kamacite | native Fe-Ni | metal you can work without smelting anything |
| 2 | Magnetite | Fe₃O₄ | iron, but bonded to oxygen |
| 3 | Troilite | FeS | sulfur is down there |
| 4 | Pentlandite | (Fe,Ni)₉S₈ | **the nickel**, and no magnet will get it |
| 5 | Serpentine | Mg₃Si₂O₅(OH)₄ | hydrated — this is where water lives |
| 6 | Olivine | (Mg,Fe)₂SiO₄ | anhydrous silicate; the late oxygen feedstock |
| 7 | Carbonate | (Mg,Fe)CO₃ | CO₂ feedstock for the carbonyl tier |
| 8 | Tholin | kerogen | the only carbon on this rock |
| 9 | Ilmenite | FeTiO₃ | titanium, and the fluidized bed's whole reason |
| 10 | Ice | H₂O | the lenses — and Apex's grave |
| 11 | **Unaccounted** | — | **something absorbs down there that is not on this list** |

Band 11 is the discovery hook and it costs nothing to build: it is what is left over when the
other ten are subtracted. **That is how the player finds out there is a core.**

### 4.2 Lines — what light sources emit

Already built, real wavelengths, in `sim/magic/SpectralLine`:

H-α 656.3 · Na D₁ 589.6 · Na D₂ 589.0 · Ca II H 396.8 · Ca II K 393.4 · He I 587.6 · Fe I 527.0 ·
**[O III] 500.7 (forbidden)**

Seven targets to point at, in `ObservationTarget`: Sun (5778 K), Orion Nebula, Pleiades, Helix
Nebula, Andromeda, RTG glow, ice lens.

### 4.3 Where the volume is

A **signature** is a vector over 11 bands with a depth profile — not a token. Two sites differ if
what lies under them differs. The distinguishable-signature space is in the thousands before a
single one is authored, and every one of them is a true statement about the player's own world.

This is Thaumcraft's aspect system with every letter a fact.

---

## 5. The tree — 21 branches, ~250 nodes

Node counts are proposals. Each branch is a real progression thread with its own payoff.

### Tier 0 — noticing

| Branch | Nodes | The thread |
|---|---|---|
| **1. The Anomaly** | 5 | Instruments read something that should not be there. Ends with: *there is a field, and it is everywhere* |

### Tier I — reading

| Branch | Nodes | The thread |
|---|---|---|
| **2. The Field** | 12 | Density, the depth gradient, the solar pulse, the meter |
| **3. Sounding** | 14 | Absorption, the eleven bands, reading the column under you, prospecting |
| **4. The Sky Register** | 12 | The existing spectroscopy layer: targets, lines, plates, the forbidden line |

### Tier II — taking

| Branch | Nodes | The thread |
|---|---|---|
| **5. Collection** | 14 | Portable collector → compression cascade → fixed extractor → deep draw |
| **6. Vessels** | 10 | Holding astra, the leak, moving it |
| **7. Wells** | 12 | Field shaping, the dead zone, the collapse |

### Tier III — making

| Branch | Nodes | The thread |
|---|---|---|
| **8. Precipitation** | 10 | Compress far enough and matter falls out. **Your first asterium** |
| **9. Alloys** | 14 | Asterium metallurgy against the existing metal tier |
| **10. Infusion** | 16 | The matrix (§8.2): material × signature × dose × coherence |
| **11. Metastables** | 14 | Matter that exists only while the field holds it |

### Tier IV — shaping

| Branch | Nodes | The thread |
|---|---|---|
| **12. The Grammar** | 16 | Ritual vocabulary: focus, arms, anchors, boundary |
| **13. Resonance** | 10 | Asterium answering asterium across distance |
| **14. Suspension** | 12 | Field pressure holds matter — and eventually you |

### Tier V — living with it

| Branch | Nodes | The thread |
|---|---|---|
| **15. Storms** | 10 | Flares as harvest window and hazard at once |
| **16. The Burn** | 8 | Depletion, refill, and mapping what you killed |
| **17. Sight** | 10 | Visor modes: the field rendered directly |
| **18. The Bridge** | 12 | Astra sensors into the wire tier's gates, plates and processors |

### Tier VI — the core

| Branch | Nodes | The thread |
|---|---|---|
| **19. Descent** | 12 | Band 11, run down. What is actually under the crust |
| **20. The Magnet** | 12 | The ladder: separator drum → mu-metal → astra electromagnet → the thing that moves a core |
| **21. The Burn Out** | 8 | Tear it out, overheat it, ride it. The ending |

**Total: 253 nodes.**

---

## 6. Items and blocks — ~180

Representative rather than exhaustive; the full list is a leaf job per branch.

| Group | Roughly | Examples |
|---|---|---|
| **Instruments** | 14 | field meter, sounder, gradient compass, burn logger, resonance listener, band comparator |
| **Collection** | 22 | portable collector, cascade stages ×4, fixed extractor, deep draw head, intake manifolds, filters |
| **Vessels** | 16 | flasks by size, transport cans, sealed cells, leak-rated variants by alloy |
| **Wells** | 12 | well core, boundary stones, regulator, overdraw relief |
| **Asterium & alloys** | 24 | raw asterium, alloys against every metal-tier product, plate/rod/wire forms |
| **Metastables** | 20 | one per base material that has a field-held state |
| **Ritual parts** | 26 | the grammar's vocabulary — foci, arms, anchors, boundary segments, in tiers |
| **Sensors & logic** | 14 | density sensor, gradient sensor, storm sensor, threshold comparators, wire-layer parts |
| **Suspension** | 10 | field pads, anchors, cargo rings |
| **Sight** | 6 | visor modes as installable modules |
| **Endgame** | 16 | magnet stages, core tooling, thrust control, steering |

---

## 7. Rituals — the grammar, and ~40 named figures

### 7.1 The vocabulary

A figure is built from parts, and a figure is a **sentence**:

- **Focus** — what the ritual acts on, at the centre
- **Arms** — how many, how long, at what angles: what it does
- **Anchors** — what materials terminate the arms: what it does it *with*
- **Boundary** — what contains it: how hard it can push

### 7.2 Why a grammar beats a list

Volume comes from composition, not from authoring forty altars. And it answers the anti-wiki
problem better than seeded randomness: **a wiki can publish the vocabulary and the player still has
to compose.** Knowing the words is not knowing the sentence.

### 7.3 Roughly forty named figures

Grouped by what they act on: matter (infusion at scale), field (well seeding, forced refill), place
(clearing burn, anchoring suspension), self (the Atlas, sight), and the endgame's own three.

### 7.4 The Atlas ritual

The one that must exist first, because it opens everything else. Per
[astra-research.md](astra-research.md) §5.2: its exact shape is generated per world, and a found
note describes *that world's* figure. The note is consumed by the ritual it describes.

**The mandatory guard, restated because it is the one that would be missed:** the note's text and
the ritual's requirement must come from **one call**, never two implementations that agree today. A
note that lies about its own ritual is a bug nothing else in the game could catch.

---

## 8. The engines — where the multiplier actually is

### 8.1 Signatures (§4.3)
11 bands × depth profile. Thousands of distinguishable readings, zero authored.

### 8.2 The infusion matrix
`output = f(material, signature, dose, coherence)` over ~100 existing items × the signature space ×
banded dose × banded coherence. Most combinations produce nothing — **and finding the ones that do
is the research.**

**Architectural requirement, not a presentation detail:** a combinatorial recipe space cannot have
hand-written JEI pages or codex entries. Both must be generated from the same function that
computes the result (rule 46; rule 30). This constrains how the engine is built.

### 8.3 Metastable variants
Every base material × every field state it can be held in. A second axis over the whole material
list.

### 8.4 Ritual composition
The grammar (§7.1). Vocabulary size to the power of figure complexity.

---

## 9. The VFX program — one Photon effect per phenomenon

Every row: an authored `.fx` asset carrying the art, and **every number injected from the model at
runtime**. The right column is the guard's target — mutate the model, the visual must move.

| Effect | Photon feature | What is injected, and from where |
|---|---|---|
| **Ambient fluorescence** | particle emitter, GPU-instanced, per-volume | emission rate ← field density; colour ← `WavelengthColor(signature)`; **this is the tier's whole look** |
| **Well column** | beam + emitter stack | height ← concentration; radius ← draw radius; flicker ← stability |
| **Burnt ground** | emitter, rate → 0 | rate ← density; the effect *is* its own absence, and darkness is the readout |
| **Depth glow** | fog / post-process | `PhotonPostFX.submit(weight ← density)` — the world brightening as you dig |
| **Storm** | emitter turbulence + post-process | turbulence ← flare intensity; sheet motion ← gradient; weight ← storm state |
| **Suspension** | per-entity executor | hover height ← local density; drop when it fails, visibly and in order |
| **Resonance** | trails between asterium objects | pulse rate ← ritual phase; every asterium object in range answers |
| **Collapse** | timeline: flash → shockwave → dark | scale ← what was held. **Timeline signals** drive the gameplay events in step with the visual |
| **Infusion running** | emitter + shader graph on the target | progress ← dose accumulated; colour ← the signature being applied |
| **The wake** | sky-layer emitter | density ← total extraction + core state. **Becomes the exhaust plume at the endgame** |
| **Precipitation** | emitter → collapse → item | the moment astra becomes matter; the tier's best single beat |
| **Sounder readout** | projected bands | positions ← real wavelengths; colours ← `WavelengthColor`. The prettiest thing in the mod is also a gauge |
| **Core, seen** | shader graph + post | the endgame. Authored once, hard |

**Timeline signals** (`PhotonSignals`) are the piece worth calling out: an authored effect can fire
named events at points on its own timeline, and the executor receives them. So the *gameplay* step
of a ritual happens on the frame the *visual* says it does, from one asset, rather than two timers
that drift.

---

## 10. Scale and phases

**This is years.** Said plainly, because a roster that pretends otherwise is how a project talks
itself into a death march.

The order that gets something worth playing soonest:

| # | Ships | Why here |
|---|---|---|
| **1** | the field model + its cheap client-side query | Everything visual rides on it. Design it once, with rules 53–55 open |
| **2** | ambient fluorescence + colour (Photon) | **Two numbers on top of the field and the tier stops looking like a physics mod — before a single machine exists.** Cheapest large visual win in the whole design |
| **3** | branch 2 (The Field) + the meter | The first real instrument |
| **4** | branch 3 (Sounding) + the band alphabet | Makes the colour *mean* something. Prospecting lands here |
| **5** | the Atlas + the tree shell (KilaGraph) | The book exists and shows locked things. Thaumcraft's actual pleasure, early |
| **6** | branch 5 (Collection) + branch 6 (Vessels) | Astra becomes a thing you have |
| **7** | branch 8 (Precipitation) | **You make your first asterium** — the tier's best beat |
| **8** | branch 10 (Infusion) with generated presentation | The engine, and the volume arrives |
| — | everything else | |

Steps 1–2 are worth doing on their own even if the rest slipped a year.

---

## 11. Test plan (rule 12)

**Property-based, not example-based**, because generated content breaks example testing. For the
infusion matrix: every reachable combination yields a defined output or a defined nothing — never an
exception, never a silent empty stack. For signatures: two distinguishable mineral columns produce
distinguishable readings. For the grammar: every well-formed figure has exactly one meaning, and no
two figures mean the same thing.

**Generated presentation is guarded against its generator** (§8.2). The JEI page, the codex entry
and the computed result come from one call.

**The research tree is walked, never listed** (rule 29): every node reachable from an empty world;
every node unlocks something; every unlock owned by exactly one node; every gated recipe reachable
through its gate (rule 6, and [astra-research.md](astra-research.md) §7.2's gate problem at 253×
the scale).

**Variants.** Density at every band of the glow curve. A well full / failing / collapsed. A
signature over one mineral, two, none, and band 11. Suspension with the field on, weakening, gone. A
figure well-formed / malformed / ambiguous. A node with one evidence slot, three, and one wanting a
negative result.

**Player behaviours.** Reads the ground by eye at night and digs where it is bright. Overdraws a
well. Resolves a node with evidence they got by accident. Builds a figure from a note they
half-understand. Burns out the ground under their own base and watches their metastables die.

**World events.** Chunk reload with suspended items and a partly depleted volume — **does depletion
survive?** Save/load across a solar cycle boundary. A flare mid-ritual. Two players resolving on one
server without leaking state.

**Expected outcome** — per leaf. Headline claims: the glow really is the density; the colour really
is the mineral column; a gated recipe is craftable if and only if its node is held; depletion and
refill survive save/load and chunk reload; and the generated codex page for an infusion really is
what infusing produces.

**Deliberately uncovered.** Whether it looks good, and whether 253 nodes reads as a map rather than
a wall — `runClient` and `PLAYTEST.md` per phase.

**Then prove each test can fail (rule 12's second half).** Mutate the field's density curve and
confirm the glow test goes red — green there means the test reads the renderer's own arithmetic
rather than the model, which is rule 13's exact trap. Make two mineral columns return one signature
and confirm the property test catches it. Break a generated JEI page away from its compute function
and confirm the presentation guard catches it. Remove one node's gate check and confirm the loop
scenario goes red. Every mutation a real code change, never a commented line (rule 33).

---

## 12. Open questions

1. **The field query's budget.** Everything visual rides on it, and it may cap how many effects can
   be live at once. Prototype before committing to §9.
2. **253 nodes readable, or a wall?** KilaGraph's LOD helps. Needs a drawing, not prose.
3. **How sparse the infusion matrix should be.** Too sparse is a slot machine, too dense and nothing
   feels found. Rule 41's kind of number — tuned by playtest, stated as an experience.
4. **Photon's NC licence** is fine for a free mod (§1.1) and would need revisiting only if the mod
   ever monetises. Recorded so it is a known condition rather than a surprise.
5. ~~**Does the sky-as-tree layer survive?**~~ **Resolved 2026-08-30, differently than assumed
   here:** both survive, as two realms of one book, not one replacing the other. See
   [astra-atlas-scope.md](astra-atlas-scope.md) — §2's Atlas proposal above needs reading through
   that lens: the KilaGraph tree is the *Understanding*-realm content, not a replacement screen.
6. ~~**The core's geometry.**~~ **Resolved 2026-08-21**, before this document was written — see
   [asteroid-body.md](asteroid-body.md). Branches 19–21 can now be planned against a real bounded
   body (core at world centre `(0,16,0)`, radial gradient) rather than an infinite plane.
