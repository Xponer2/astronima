# Astra — the visible half, and where the volume comes from

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **adopted 2026-08-30** (was: proposal). Answers the hole named in
[astra-systems.md](astra-systems.md) §13.5 — *"nothing on this list is spectacular"* — which the
user confirmed is a hole, with the instruction *"content a hundred times Thaumcraft"*. Frame:
[astra-core.md](astra-core.md). Machinery: [astra-systems.md](astra-systems.md). Adopted alongside
its two siblings — see [astra-core.md](astra-core.md)'s own status block for what "adopted" does
and does not commit to.

---

## 0. Two problems wearing one complaint

*"It is not magical enough and there is not enough of it"* is two separate faults and they have
nothing to do with each other:

| Fault | What it actually is | What fixes it |
|---|---|---|
| **No spectacle** | Every system in the roster is honest utility. Nothing in the tier *looks* like magic — a player would call it a physics mod with a long tail | A design problem. §2 |
| **Not enough content** | Twenty systems is breadth of *kind*. Thaumcraft's felt size came from hundreds of individual things inside a few systems | An **architecture** problem. §3 |

The second one is the harder claim and it is worth stating bluntly: **at this project's standards,
hand-authoring hundreds of things is not possible.** Every mechanic here gets a design document, a
rule-10 table, a test plan, mutation proof and a codex page that a guard checks against the code.
That is the right bar and it is why the mod is good — and it means content at Thaumcraft's scale
cannot come from a long list. It has to come from **engines**: a few deep systems whose *output* is
combinatorial, so one design and one guard cover hundreds of results.

---

## 1. The licence, and the line it does not cross

Your own standing rule for this tier: **real-science rigour governs the core sim; the magic tier
may invent consistent pseudo-physics where real physics under-delivers visually.** That is the
licence, and §2 spends it.

But it is bounded by the rule [astra-incognita.md](astra-incognita.md) §9 already set and which
survives every reframe:

> **Invented physics is allowed. Uninstrumented physics is not.**

An effect may break real physics. It may not break these three:

1. **It is derived from a stated model** — a number in code, not a mood.
2. **It is readable as a measurement.** The prettiest thing on screen is also the gauge. This is
   what makes the tier beat Thaumcraft instead of imitating it: there, particles were atmosphere
   and the numbers lived in a book; here the beautiful thing *is* the instrument.
3. **It fails visibly, and the failure is legible.**

Everything in §2 is checked against those three, and where an entry is weak it says so.

---

## 2. Spectacle — the phenomena

### 2.1 Astra fluoresces — **the whole tier is lit by its own subject**

The single largest visual idea available, and it costs one number.

**Dense astra glows.** Not an effect placed on machines — a property of the *field*, everywhere,
continuous. Brightness is density. Colour is spectrum (§2.2).

What that does to the game:

- **A well ([astra-systems.md](astra-systems.md) §5.2) is a visible column of light** standing in
  the dark. Your outpost is a lantern you can see from a ridge.
- **Burnt ground is visibly dark.** You do not consult a map to see where you have worked — the
  world is dimmer there, and it slowly brightens again as the field refills. The burn map becomes a
  convenience rather than a necessity, and the price mechanic becomes *scenery*.
- **Depth reads as light.** Digging down gets brighter. That is the depth gradient, drawn.
- **A flare is the world getting brighter** for a while (§2.5).

Against the §1 bar: derived from the density field, *is* the gauge (you can read the field with
your eyes before you own an instrument, and the instrument only gives you numbers), and its failure
mode — darkness — is the most legible thing possible.

**Honest risk:** Minecraft's lighting is block-based and coarse, and a smoothly varying volumetric
glow is a real rendering job with a real performance budget (rules 53–55 exist because of exactly
this class of mistake). The fallback, named now rather than discovered later: emissive **particles
and fog density** driven by the field rather than true block light, which reads at range and costs
what particles cost.

### 2.2 The colour is the spectrum — crust sounding, seen

[astra-systems.md](astra-systems.md) §3.3 makes astra's spectrum a readout of the rock between you
and the core. §2.1 makes astra visible. Put them together and **the glow's colour tells you what is
underneath you.**

Ground over an iron seam glows differently from ground over an ice lens. A player learns to read
their own asteroid by walking it at night, and the instrument later tells them what their eyes were
already showing them. `sim/magic/WavelengthColor` — the real wavelength-to-RGB port, already built
and already guarded by `CodexPortTest` — is what maps it, so **the colours are not chosen, they are
the physics**.

### 2.3 Suspension — dense fields hold matter up

A sufficiently dense field carries things. Dropped items hang in a well instead of falling.
Structures can stand with no support inside one. At the top end, **the player floats.**

- **Attaches to:** the microgravity tier, which already models locomotion in low-g and already has
  magnetic boots and grab rails.
- **It is a gauge:** how high a thing floats is how dense the field is. A well that is failing
  lowers its cargo before it goes out.
- **Spectacle:** a workshop where the heavy parts hang in mid-air over a column of light is the
  image the tier has been missing.

### 2.4 The wake — **the sky itself is a progress bar**

The asteroid trails astra behind it ([astra-core.md](astra-core.md) §0). That wake is in the sky,
and the sky renderer is one of this mod's best-built things.

As the player draws harder on the field — and later, as the core is disturbed — **the wake
thickens and becomes visible overhead**, first as a faint smear, then as a band, then as something
you cannot look away from. And at the endgame it stops being a wake and becomes **the exhaust
plume**.

Against the bar: derived from total extraction and core state, readable as *the* measure of how far
into the tier you are, and the failure mode is that the sky tells everyone what you have been
doing.

### 2.5 Astra storms — flares, made weather

A flare spikes core output ([astra-systems.md](astra-systems.md) §4.3). Visually the field goes
**turbulent**: aurora-like sheets through the rock, the glow beating instead of steady, suspended
things bobbing.

- Fine work is impossible during one; extraction is at its best.
- It is the only "weather" a mod with no atmosphere could ever have, and it is made of the thing the
  tier is about.

### 2.6 Resonance — the base answers

Asterium responds to asterium. When a ritual runs, **every asterium-bearing object in range hums
and glows in sympathy** — your vessels, your instruments, the alloy in your walls.

Cheap to build, enormous for atmosphere, and it makes a ritual an event the whole base
participates in rather than a block doing something in a corner. It is also a *warning*: things
answering when you did not start anything means something else did.

### 2.7 Collapse — what a well does when you overdraw it

Concentration built over hours releases at once: a shockwave of light, the suspended cargo dropping,
the glow gone, the ground burnt to the floor. Scales with what was held, so a big well failing is
frightening in proportion to how good it was.

This is [astra-incognita.md](astra-incognita.md) §8.4's collapse, surviving the reframe intact and
finally attached to something the player built themselves.

### 2.8 Astra-sight — seeing the field directly

A visor mode: the field rendered volumetrically, the gradient visible, the rock's absorption
signature painted onto the rock. The v0.81 smart visor is a planned system with a mode registry —
this is a fourth entry in it, not a new system.

---

## 3. Volume — where hundreds of things come from

### 3.1 The argument

Thaumcraft's size was not sixty machines. It was **six primal aspects composing into fifty
compounds**, and a research tree whose nodes were *combinations*. The content was combinatorial and
the authoring was not.

So: four engines, each of which turns a small authored vocabulary into a large output space. One
design, one guard, hundreds of results.

### 3.2 Engine 1 — the band alphabet

Astra's spectrum has one absorption band per mineral that can absorb it. `sim/ore/Mineral` already
holds **nine real minerals** with real physical constants. Add the ice lenses, the organics, and
whatever the deeper crust holds, and the alphabet is a dozen-odd letters.

A **signature** is which bands are missing and by how much — a vector, not a token. Two sites are
different if what lies under them is different, and there are many more distinguishable signatures
than there are sites.

This is Thaumcraft's aspect system with every letter a fact about the player's own world.

### 3.3 Engine 2 — the infusion matrix

```
output  =  f( material , signature , dose , coherence )
```

Four axes, all of which already exist. The mod has on the order of a hundred items; the signature
space is large; dose and coherence are continuous and banded.

**The output space is combinatorial and the authoring is a function**, not a list. Most
combinations produce nothing — which is correct and is the research: *finding out which ones do*.

**The architectural requirement this creates, stated because it is easy to miss:** a combinatorial
recipe space **cannot have hand-written JEI pages or codex entries.** Both must be generated from
the same function that computes the result (rule 46 — a second copy of a model is a copy that
drifts; rule 30 — a guide that names things is checked against the things). This is a real
constraint on how the engine is built, not a presentation detail to sort out later.

### 3.4 Engine 3 — rituals as a grammar

A ritual figure is built from a **vocabulary of parts** — a focus, arms, anchors, a boundary — and
a figure is a sentence in that vocabulary. Different arrangements do different things.

Volume comes from the grammar, not from a list of altars. And it answers
[astra-systems.md](astra-systems.md) §7.2's anti-wiki problem better than seeded randomness does:
if the grammar is real, a wiki can publish the vocabulary and the player still has to *compose*.

### 3.5 Engine 4 — metastable variants

Every base material × every field state it can be held in. §6.4 of the systems document is one
mechanic; as an engine it is a second axis over the entire existing material list.

### 3.6 What the engines do to the research layer

If content is combinatorial then **the research tree must be generated too** — walked by the
guards rather than listed (rule 29), reachability proved over the generated space rather than over
a hand-kept graph (rule 6, and [astra-research.md](astra-research.md) §7.2's gate problem, now much
larger).

This is the single biggest engineering consequence in this document.

---

## 4. What this costs, honestly

**This is years of work, not a phase.** Said plainly because a roster that pretends otherwise is
how a project talks itself into a death march.

- Each engine is a substantial build with its own design document, and each needs
  **property-based** guards rather than example-based ones — you cannot write a test per output
  when the outputs are generated.
- §2's phenomena are mostly cheap *individually* and expensive *together*, because they all want the
  same thing: a field that is queryable per-position, cheaply, on the client, every frame. **That
  query is the real shared cost**, and it should be designed once, first, with rules 53–55 open.
- The generated-presentation requirement (§3.3) touches JEI, the codex and the research tree at
  once.

**The order that gets something playable soonest**, proposed:

1. **The field, and its client-side query.** Everything in §2 depends on it.
2. **§2.1 fluorescence + §2.2 colour.** Two numbers on top of the field, and the tier stops looking
   like a physics mod immediately — before a single machine exists.
3. **Engine 1, the band alphabet**, which makes §2.2 mean something and unlocks crust sounding.
4. **Engine 2, the infusion matrix**, with generated presentation from day one.
5. Everything else.

Steps 1–2 are the cheapest large visual win available anywhere in this design.

---

## 5. Test plan (rule 12)

Combinatorial content breaks example-based testing, so the shape of the guards changes and that is
stated here rather than discovered per leaf.

**Property-based, not example-based.** For the infusion matrix: *every* reachable combination
either produces a defined output or a defined nothing — never an exception, never a silent empty
stack. For the band alphabet: any two distinguishable mineral columns produce distinguishable
signatures. For the grammar: every well-formed figure has exactly one meaning, and no two figures
mean the same thing.

**Generated presentation is guarded against the generator, not written down.** Rule 46's shape:
the JEI page, the codex entry and the computed result must all come from one call.

**Variants.** Field density at every band of the glow curve. A well full, failing, collapsed. A
signature over one mineral, over two, over none. Suspension with the field on, weakening, and gone.
A ritual figure well-formed, malformed, and ambiguous.

**Player behaviours.** Reads the ground by eye at night and digs where it is bright. Overdraws a
well and loses everything it was holding. Stands in a storm and tries fine work. Builds a figure
from a grammar they half-understand.

**World events.** Chunk reload with suspended items in a field. Save/load with a well at full
concentration. A flare arriving while a ritual runs. The field query under load with many players.

**Expected outcome** — per leaf. The headline claims: the glow really is the density (mutate the
field and the light moves); the colour really is the mineral column; suspension really drops when
the field really dies; and the generated codex page for an infusion really is what infusing produces.

**Deliberately uncovered.** Whether it *looks* good — rule 4's `runClient` and a `PLAYTEST.md`
section per phenomenon. Everything numeric behind it is arithmetic held against the field model.

**Then prove each test can fail (rule 12's second half).** Mutate the field's density curve and
confirm the glow test goes red; if it stays green the test is reading the renderer's own arithmetic
rather than the model. Make two different mineral columns return the same signature and confirm the
alphabet's property test catches it. Break the generated JEI page away from the compute function
and confirm the presentation guard catches it — that one is the whole reason §3.3 is an
architectural constraint and not a preference.

---

## 6. Open questions

1. **The field query's budget.** Everything in §2 rides on it. It needs designing before any
   phenomenon is built, with rules 53–55 open, and it may cap how many of §2's effects can be live
   at once.
2. **Whether fluorescence is real block light or particles/fog** (§2.1's named fallback). Decide
   with a prototype, not in prose.
3. **How much of the output space should be nothing.** §3.3 says most combinations produce nothing
   and that the research is finding the ones that do. Too sparse and it is a slot machine; too dense
   and nothing feels found. This is rule 41's kind of number — stated as an experience, tuned by
   playtest.
4. ~~**Whether the grammar (§3.4) replaces seeded ritual shapes or sits beside them.**~~
   **Resolved 2026-08-30 — both, split by problem, not by preference:** the grammar for every
   ordinary ritual; a per-world generated shape stays only for the one ritual solving a genuinely
   different problem (the Celestial Atlas — the first way in, before any vocabulary exists to
   compose with). See [astra-core.md](astra-core.md) §7.
5. **Player abilities.** §2.3's suspension ends with *the player floats*, which is the first
   ability-shaped thing in this design. [astra-systems.md](astra-systems.md) §11 left abilities
   unplaced rather than refused. This is where they would start.
6. **Scale.** §4 says years. The phase plan that sequences all three astra documents into shippable
   releases does not exist yet, and it should be written before any of this is built.
