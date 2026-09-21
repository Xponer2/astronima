# Astra — the systems

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **adopted 2026-08-30** (was: proposal). The frame it builds on —
[astra-core.md](astra-core.md) — was agreed in conversation, and that document now cross-links
here instead of leaving this roster undiscoverable (its own §1 records the drift and the fix).
**What "adopted" means:** the seven-layer shape, and every system's *reason to exist*, are accepted
as this tier's real structure — checked against `astra-core.md`, `astra-content.md` and
`astra-phenomena.md` and found consistent throughout. **What it still is not:** counts, exact
numbers and anything rule 41 governs stay proposals until the leaf that builds them states them as
a player experience; nothing here has a leaf plan yet, and each system still needs one before code
(rule 10). §10 and §13 below are updated to match `astra-core.md` §14's resolutions.

---

## 0. What this is for

[astra-core.md](astra-core.md) settles what magic *is*: a core that emits a field, a field you
concentrate, ground you use up. It leaves the tier with three verbs (extract, make materials, run
rituals) and an instruction — *"ten times broader than Thaumcraft"*.

Breadth is easy to fake. Twenty machines that are each the previous one with a bigger number is
not a broad mod, it is a long one. So this document opens with the bar a system has to clear, and
every entry below is written to be argued with.

---

## 1. The bar

A system earns a place in this tier if it clears **all four**:

1. **It attaches to something the mod already simulates.** Gas, heat, sound, power, wiring, ore,
   chemistry, physiology, the sky. A magic system with no contact surface is a second mod.
2. **It teaches something no other system teaches.** If the lesson is already taught, the system is
   decoration.
3. **It fails visibly, on the instrument.** [astra-incognita.md](astra-incognita.md) §9's rule
   survives whole: every effect is a calibrated instrument, nothing is drawn that is not derived
   from the model.
4. **It is not a second copy of a mechanic the mod already has.** Rule 8. The mod has one power
   network, one fluid network, one automation story. It does not get magical versions of any.

Where an entry below is weak on one of these, it says so.

---

## 2. The layers

```
        the world reacting  ──────────────┐  solar cycle · flares · burn & refill · the core's heat
                  ▲                       │
    VI  applying  │  prospecting · logic bridge · the magnet chain · metastable-fed machines
                  ▲
    V   rituals   │  the figure · knowledge of shapes
                  ▲
    IV  shaping   │  infusion · precipitation · astra-bearing alloys · metastable matter
                  ▲
    III holding   │  vessels (leaking) · the well
                  ▲
    II  extracting│  portable collector · compression cascade · fixed extractor · deep draw
                  ▲
    I   reading   │  field meter · gradient compass · crust sounding · burn map · coherence
```

Each layer is playable with nothing above it, which is the phase rule. Layer I on its own is
already a game: *find out what is under you without digging*.

---

## 3. Layer I — Reading

### 3.1 The astra field meter

Density where you stand, plus the two gradients that matter: **depth** and **solar phase**.

- **Attaches to:** the field model itself; the sky schedules for phase.
- **Teaches:** that astra exists at all, that it is not uniform, and that it moves on a clock you
  do not control.
- **Shape:** the coherence meter's own precedent — a real held instrument with a live HUD, not a
  chat message. That pattern is built and proven (`CoherenceHud`, `CoherenceReading`).

This is the tier's first item and the only one on this list that is not optional.

### 3.2 The gradient compass

Points where astra gets denser. Down, mostly — but *not evenly*, because the crust absorbs
unevenly (§3.3), so it also points along seams and away from ground you have worked out.

- **Attaches to:** the field's spatial structure.
- **Teaches:** that the field has shape, and that shape is information about the rock.
- **Honest risk:** an arrow that says "go this way" can flatten exploration into following a
  needle. The answer is that it points at *density*, which is not the same as pointing at what you
  want — rich ground you have already burnt reads as poor, and a seam of absorbing mineral reads
  as poor while being exactly what you were looking for.

### 3.3 Crust sounding — **and this is the aspect system**

The best idea in this document, so it is stated in full.

Astra leaves the core with one spectrum. On the way up it passes through kilometres of crust, and
**different minerals absorb different parts of it**. What arrives at your instrument is therefore
not the core's spectrum — it is the core's spectrum *minus what the rock between you and the core
took out*.

Which means: **the astra reaching you is a readout of everything beneath you, and you already own
the instrument that reads it.** The spectrograph and the plates are built, the line catalogue is
built, `WavelengthColor` is built.

- **Attaches to:** the spectrograph (built), the mineral table (`sim/ore/Mineral`, real
  susceptibilities and densities already there), the ore tier's whole existing material list.
- **Teaches:** real absorption spectroscopy, which is how we actually know what stars and
  planetary atmospheres are made of — and it teaches the player's own asteroid to them.
- **What it replaces:** [astra-incognita.md](astra-incognita.md) §8.7's "squeezed-light
  gravimetry" — *see ore through rock*. Same payoff, simpler mechanism, and it comes out of this
  frame rather than being bolted to it.
- **What it gives the tier:** Thaumcraft's aspects, honestly. The alphabet is not a set of tokens;
  it is the absorption signature of real minerals, and every letter is a fact. A player learns to
  read "iron under here, ice further down, and something at depth I have no line for."

That last clause is the discovery hook for the core, for free: **eventually the player sees a
subtraction in the spectrum that no mineral in the catalogue accounts for.** That is how they find
out there is something down there. No note required — though notes can confirm it.

### 3.4 The burn map

A record of ground you have worked out. Not a convenience feature — act 2 of the extraction arc
([astra-core.md](astra-core.md) §4.2) is *unplayable* without it, because "which of the forty
places I have been is usable again" is not a thing a player should be holding in their head.

- **Attaches to:** the field's depletion state, which has to be saved anyway.
- **Teaches:** nothing on its own. It is infrastructure, and it is here because leaving it out
  makes a good mechanic feel like bad bookkeeping.
- **Shape, open:** an item you carry, or a station block that logs what your collectors reported.
  The second is better for the mod's instrument aesthetic and worse for a nomadic act 1.

### 3.5 Coherence — the existing meter, given a job

[astra-core.md](astra-core.md) §8 leaves this open. The proposal, argued:

**Coherence gates *fine* work, not all work.** Extraction, infusion and ordinary rituals do not
care how noisy the room is. The operations that need astra to *hold a state* — metastable matter
(§6.4), the precision end of the material roster, and anything in layer VI — need a quiet, cold,
shielded place as well as a rich one.

- Keeps the six-bar meter, the τ model, and both existing gametest scenarios doing real work.
- Keeps pump-down, cryogenics and shielding paying off, which is the integration
  [astra-incognita.md](astra-incognita.md) §10 promised.
- Makes coherence a **specialisation** — a second axis you invest in when you want the good stuff —
  rather than a tax on everything.

---

## 4. Layer II — Extracting

### 4.1 The compression cascade

Ambient astra to usable astra is a factor of ~1000. That is not one machine, it is a **cascade** —
each stage takes the previous stage's output and squeezes it again, and each stage costs power and
throws heat.

- **Attaches to:** the power tier (real draw), the thermal sim (real waste heat into the room), and
  conceptually the multi-stage gas pumps the mod already has.
- **Teaches:** that concentration is expensive, and that the expense is *thermodynamic* — you are
  paying to reduce entropy and the bill arrives as heat in your base.
- **Why a cascade and not a dial:** it gives the extraction tier a real build to lay out, and it
  gives waste heat a place to matter — which is the thermal tier's own payoff arriving through a
  new door.

### 4.2 Portable collector → fixed extractor → deep draw

The three acts, as three machines.

| | Sweeps | Burns | Costs |
|---|---|---|---|
| **Portable collector** | a small volume around you, slowly | lightly, refills in a while | carried; act 1 |
| **Fixed extractor** | a large volume, properly | thoroughly and for a long time | a build and a power run; act 2 |
| **Deep draw** | pulls from depth rather than ambient | the column below it, very slowly | the tier's top build; act 3 |

**Teaches:** the difference between skimming and mining, and eventually that there is a way to stop
moving.

### 4.3 The flare window

Core output tracks solar activity, so a flare is a **spike in astra**. It is also everything a
flare already is in this mod: radiation, and a hazard.

- **Attaches to:** the sky's flare system and the (planned) radiation tier.
- **Teaches:** that the best harvest and the worst conditions are the same event — a real rhythm
  rather than a passive multiplier. You plan for it, you shelter through it, and the machines run
  while you do not.
- **Honest risk:** this only works if flares are *forecast*. An unannounced spike is a lottery, not
  a decision. Flare forecasting is planned (v0.8) and this system is blocked on it.

---

## 5. Layer III — Holding

### 5.1 Vessels

Astra's own containers. Not the gas network (rule 8), and **they leak**.

- **Teaches:** that astra is something you gather in order to spend, and that planning a big
  operation means gathering *near* it rather than hoarding.
- The leak rate is the tier's clock and it is the thing
  [astra-core.md](astra-core.md) §5.1 says is unresolved.

### 5.2 The well — field shaping

You cannot make astra. You can **herd** it: a well draws from a wide volume and holds the
concentration against diffusion, making one spot much richer than its surroundings — at the cost of
a large dead area around it.

- **Attaches to:** the diffusion model directly.
- **Teaches:** the tier's central trade in its clearest form — *concentration is always paid for in
  area*. It is the same lesson as the crusher's liberation-versus-work curve, one tier up.
- **This is what makes act 2 a build rather than a chore:** an outpost is not "a machine in a
  field", it is a well plus its dead zone plus the extractors that live off it.
- **It also proposes an answer to [astra-core.md](astra-core.md) §5.1:** rituals sit *in* wells.
  Storage stays small and leaky for portable work, and the big operations happen where the astra
  already is, gathered by geography rather than hauled in cans.

---

## 6. Layer IV — Shaping

### 6.1 Infusion

Hold a material in a field dense enough, long enough, and it changes. The tier's central crafting
verb.

- **Attaches to:** every material the ore, metal and chemistry tiers make.
- **Teaches:** that astra does work on matter, and that dose is time × density — so a poor site can
  do anything a rich one can, slowly, which keeps early play from being locked out.

### 6.2 Precipitation — where asterium comes from

**Concentrated far enough, astra condenses into matter, and the matter it condenses into is
asterium.** Which means the core is four billion years of exactly this process, and the player's
compression cascade is the same phenomenon at a scale they can afford.

- **Solves a real bootstrap problem:** asterium is in the core, the core is unreachable, and yet
  every vessel, every collector and the endgame's magnet needs a material that interacts with
  astra. The player *makes* their first asterium.
- **Teaches:** what the core is, by making one. The moment a player realises they have built a
  millionth-scale model of the thing at the centre of their world is the tier's best beat.
- **Honest check against rule 8:** this is not a magic ore. There is no asterium vein in worldgen
  and nothing is mined; it is manufactured at enormous cost from a field, which is a new rung, not
  a parallel path.

### 6.3 Astra-bearing alloys

Asterium is precious. Alloys of it with what the metal tier already makes are the practical
materials: vessel walls that leak slower, collector cores that sweep wider, conductors that carry
astra the short distances it can be carried at all.

- **Attaches to:** the carbonyl refiner's pure nickel, the separator's iron-nickel, the SLS
  printer, the whole metallurgy ladder.
- **Teaches:** that the magic tier is downstream of the science tier, materially, which is the
  integration contract made physical.

### 6.4 Metastable matter — **the idea with the most teeth**

Some materials exist **only while a field holds them**. Cut the astra and they revert — not
instantly, but visibly and on a timer you can read.

- **Teaches:** that magic is not a one-off transaction. Something you built stays built *because
  you keep paying for it*.
- **What it does to the rest of the tier:** it makes burnt ground genuinely frightening. Work out
  the area around your own installation and the metastable parts of it start dying. It makes the
  well (§5.2) load-bearing. It gives the burn map (§3.4) urgency.
- **Where it lands in the mod:** the most interesting metastable things are the ones the science
  tier physically cannot have — a solid that conducts heat one way, a vessel wall thinner than it
  should be able to be, a superconductor above the temperature it has any right to work at.
- **Honest risk:** an upkeep mechanic is a chore if the failure is slow and boring. The rule that
  saves it: **metastable matter is never required for survival.** It is always the good version of
  something you can also do the hard way, so losing it is a setback, never a soft-lock.

---

## 7. Layer V — Rituals

### 7.1 The figure

A ritual is a multiblock ([astra-core.md](astra-core.md) §7): a shape built out of astra-bearing
materials, activated, and consuming a large dose at once.

- **Attaches to:** everything below it — the materials are layer IV's, the astra is layer III's or
  the well's, the site conditions are layer I's.
- **Teaches:** that the tier's biggest operations are *built*, not clicked.

### 7.2 Knowledge of shapes

**Knowing the shape is the research.** This is where the tier's progression lives, and the anti-wiki
argument from [astra-research.md](astra-research.md) §5.2 applies to all of them, not just the
Atlas: a shape fixed in code is on a wiki in a week.

Three options, unchanged from that section and now scaled up:

1. Fixed shapes, learned from found notes. Simple, wiki-able.
2. Per-world generated shapes, described by a per-world generated note. Genuinely unlookupable.
3. Fixed skeletons with seeded variation — the *kind* of ritual is knowable, the exact figure is
   not.

**Whichever is chosen, one guard is mandatory** and it is
[astra-research.md](astra-research.md) §5.2's own open question 4: the note's text and the ritual's
requirement must come from **one call**, not two implementations that agree today. A note that
lies about its own ritual is a bug nothing else in the game could catch.

---

## 8. Layer VI — Applying

### 8.1 Prospecting by crust sounding

§3.3's payoff, at scale: a fixed installation that maps what is under a region rather than under a
point. The endgame of the seismic probe, and the ore tier's own best gift from the magic tier.

### 8.2 The logic bridge — **and this recovers something the design lost**

An astra sensor is a wire-tier part: it closes a contact on density, on gradient, on rate of change.

- **Attaches to:** the whole electrical tier — gates, plates, the processor, the framebuffer.
- **Why it matters more than it looks:** removing the observer clamp
  ([astra-core.md](astra-core.md) §1) also removed the tier's reason to teach automation. This puts
  it back on purpose rather than by force: extraction runs while you are away, wells need
  regulating, flare windows need reacting to, and the endgame is *steering an asteroid*, which
  nobody is doing by hand.

### 8.3 The magnet chain

The endgame is a magnet strong enough to tear the core out. It should not appear in the last hour —
it should be the top of a **ladder of magnets** the player has been climbing all tier: the ore
separator's drum, the mu-metal shield, an astra-fed electromagnet, and finally the thing that moves
a planetary core.

- **Teaches:** that the ending was built out of what you already had, which is the only kind of
  ending this mod should have.

---

## 9. Layer VII — The world reacting

Not machines. Things the world does, which the layers above have to live with.

| | What it does | Attaches to |
|---|---|---|
| **The solar cycle** | the whole field breathes on a long clock | sky schedules |
| **Flares** | harvest window and hazard at once (§4.3) | flare system, radiation tier |
| **Burn and refill** | worked ground dies and slowly comes back | the field model; **must survive save/load and chunk reload** |
| **The core's heat balance** | stable for four billion years, and the endgame breaks it | the thermal sim, narratively at first |

---

## 10. What this answers of [astra-core.md](astra-core.md)'s open questions

| Its question | This document's answer | Status |
|---|---|---|
| **1 — the core's geometry** | Answered elsewhere, after this document was written: bounded oblate body, core at the centre. See [asteroid-body.md](asteroid-body.md) | **Resolved 2026-08-21** |
| **3 — what is coherence for** | Gates *fine* work only (§3.5) | **Adopted 2026-08-30** |
| **5.1 / 2 — storage versus rituals** | `astra-core.md` §5.1 independently resolved this as a live draw with no stockpile; this document's well (§5.2) does not compete with that, it is the mechanism that makes a *site* sustain a bigger live draw — geography, not a battery | **Compatible, adopted 2026-08-30** |
| **4 — does `astra-research.md` survive** | Reframed rather than answered as guessed here: **both.** The sky-as-tree survives unchanged as its own realm; astra's subject (spatial site data, §3.3's crust sounding, a dependency tree) gets a second realm rather than displacing it. See [astra-atlas-scope.md](astra-atlas-scope.md) | **Resolved differently, 2026-08-30** |
| **6 — the materials roster** | Structured (§6.2 precipitation, §6.3 alloys, §6.4 metastables are the three *kinds*) and now scaled by [astra-content.md](astra-content.md) §6 into a target list; population is ongoing, per branch | **Structure adopted 2026-08-30** |

---

## 11. Refused

Carried from [astra-core.md](astra-core.md) §11, plus what this roster's own shape refuses:

| Refused | Why |
|---|---|
| Astra as a power source for ordinary machines | Rule 8. The power tier exists. Astra makes things that cannot exist, it does not spin motors |
| An astra pipe network | §5. Vessels and geography, not a third network |
| Combat magic | The mod has no combat. Unchanged from [astra-incognita.md](astra-incognita.md) §13 |
| Player abilities as the *first* verb | The user chose materials. Abilities are not refused outright — they are unplaced, and they would need to clear §1's bar like anything else |
| A magic ore | §6.2 — asterium is manufactured, never mined |
| Metastable matter as a survival requirement | §6.4 — it is always the better version of something reachable the hard way |

---

## 12. Test plan (rule 12)

Per-system plans come with each leaf. What is stated here is the shape the guards must take,
because several of these systems fail in ways ordinary tests miss.

**Variants.** Field density at surface/mid/floor × solar minimum/maximum × fresh/half-burnt/burnt/
refilled ground. A cascade at each stage count. A vessel full/leaking/empty. Metastable matter with
the field on, failing, and gone. A ritual figure complete/incomplete/in burnt ground. Crust sounding
over known rock, over an unknown absorber, and over nothing.

**Player behaviours.** Burns out the ground under their own base and watches their metastable parts
die. Builds a well and does not notice the dead zone reaching their extractors. Hauls astra to a
ritual and loses it to the leak on the way. Follows the gradient compass into ground they already
burnt. Reads a crust sounding and digs where it says.

**World events.** Chunk unload with a partly depleted volume — **does depletion survive?** Save/load
across a solar cycle boundary. A flare arriving mid-extraction. Metastable matter in an unloaded
chunk. Two players extracting from one volume.

**Expected outcome** — per leaf. The headline claims: depletion and refill survive save/load and
chunk reload; a crust sounding over known minerals reports those minerals and nothing else;
metastable matter really reverts when the field really dies; and no ritual completes with a block
missing.

**Deliberately uncovered.** Whether the pacing works — act 2's travel cost (§4.2) and the metastable
upkeep burden (§6.4) are both playtest questions, not arithmetic ones.

**Then prove each test can fail (rule 12's second half).** The mutations that matter: stop
extraction depleting the field and confirm the depletion scenario goes red — a green test there is
reading its own arithmetic, not the world (rule 13's trap). Make crust sounding ignore the mineral
column and confirm the sounding test catches it. Make metastable matter never revert and confirm its
scenario catches it. Every mutation a real code change, never a commented line (rule 33).

---

## 13. Open questions

1. **How many of these actually ship.** This is a roster, not a plan. Twenty systems is several
   years at this project's standards; the phase plan that sequences them does not exist yet and
   should be written before any of it is built. [astra-field-live.md](astra-field-live.md) is the
   first entry in that sequence.
2. ~~**The core's geometry.**~~ **Resolved 2026-08-21**, see [asteroid-body.md](asteroid-body.md) —
   this document was written before that resolution landed.
3. ~~**Whether the sky-as-tree progression is really discarded.**~~ **Resolved 2026-08-30 — it is
   not.** See [astra-atlas-scope.md](astra-atlas-scope.md).
4. **Metastable upkeep versus fun.** §6.4's own risk. It wants a playtest before it is built wide.
   Still open.
5. **What layer VI does that is not utility.** Prospecting, automation and the magnet are all
   *useful*. **Answered in part 2026-08-30:** [astra-phenomena.md](astra-phenomena.md) §2 is the
   spectacle layer this list was missing, and the endgame magnet now has a real opponent
   ([astra-core.md](astra-core.md) §14's flare-isolation resolution — the core's own magnetic
   field). Whether that is *enough* spectacle remains a playtest question.
6. ~~**Names.**~~ **Resolved 2026-08-30 — kept**, see [astra-core.md](astra-core.md) §14.
   *Well*, *sounding* and *precipitation* are descriptive terms, not proper nouns, and do not need
   the same settling.
