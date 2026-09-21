# Astra — the core, the field, and what magic actually is

> **Before working from this document:** re-read the architecture rules in [PLAN.md](../PLAN.md)
> — opened, not recalled (rule 10). Decompose into sub-parts and plan each leaf before code. Every
> test is a player scenario (rule 11) entered through the door the player uses (rule 13); plan the
> test before writing it (rule 12) and prove it can fail.

Status: **frame, agreed 2026-08-21 in conversation, written before code.** This document owns
*what magic is and where it comes from*. It **supersedes the frame** of
[astra-incognita.md](astra-incognita.md) (§0, §3, §4, §5's observer clamp, §8.4–8.6) and leaves
that document's mechanisms, materials rule, presentation program and demolition record standing
— §1 below is the exact record of what changed.

**First real code, 2026-08-29:** `sim/astra/AstraField` — §4.1's whole mechanic (extraction
depletes multiplicatively, diffusion refills exponentially toward baseline, faster where the
baseline is richer, per §3) as a pure, MC-free model, mutation-tested (`AstraFieldTest`, both of
the shape's own real claims — richer sites give up more per sweep, richer sites refill faster —
proven to catch a planted mutation before being trusted). Given its honest first consumer per
rule 13: `/astronima magic astra <baseline_density>`, reporting a hypothetical site's own sweep
and refill exactly like `/astronima research reachable` already reports "from an empty world"
rather than real per-player state. **Deliberately not built yet:** any of this model's real world
integration — per-chunk/per-region field storage, the depth-gradient baseline (§2.4/§3), the
collector item/block, the solar-cycle pulse — all separate, larger leaves this was never meant to
be. Nothing past this one mechanic is decomposed into leaf plans yet.

**Sibling documents, discovered late and reconciled 2026-08-30 — read them too, they are not
optional.** Three documents elaborate this frame's three verbs (extract, make materials, run
rituals) into a real roster, and none of them was cross-linked from here until now, which is
exactly the drift rule 46 exists to catch: [astra-systems.md](astra-systems.md) (the seven-layer
system roster — reading, extracting, holding, shaping, rituals, applying, the world reacting),
[astra-content.md](astra-content.md) (the populated scale — the 21-branch/253-node tree, the
~180-item roster, the ritual grammar, the VFX program), and
[astra-phenomena.md](astra-phenomena.md) (the spectacle layer — fluorescence, the wake, storms,
resonance, suspension). **Status as of today: adopted as the tier's working elaboration**, not
merely proposed — checked against this document and against each other and found consistent
throughout, with no real conflict anywhere, only reinforcement (astra-systems.md's "well" is a
literal, mechanical version of §5.1's own "well-prepared site" thread; its crust sounding is the
discovery hook §9 needed; its metastable matter is the sharpest instance yet of §6's "cannot
otherwise exist" rule). What "adopted" means concretely, and does not mean: the *shape* of each
system, the *structure* of the roster and the *policy* for rituals are settled (§14 below records
each decision); the specific counts, the full 180-item list and the full 253-node tree are **not**
hand-committed today and remain what [astra-content.md](astra-content.md) itself calls them — a
target to populate branch by branch, leaf by leaf, exactly as every other tier in this mod was
built. See [astra-field-live.md](astra-field-live.md) for the first leaf this adoption unblocks.

---

## 0. The one-paragraph version

The asteroid is **differentiated**: a carbonaceous crust — the whole existing ore tier, untouched —
around a **metallic core**. The core is made of a metal that does not form in an ordinary star, and
it is a reactor: it takes material from the sun, and it emits **astra**. Astra has nowhere to stay.
It diffuses outward through the rock, leaks into space, and the asteroid trails it behind itself
like a wake. So astra is *everywhere* — and its density is so absurdly low that nothing can feel
it. **Magic is the engineering of concentrating it.** The core also heats as it runs, and the
asteroid's own metal body conducts that heat out to cold space fast enough that it never runs away.
That balance is the thing the endgame breaks on purpose.

---

## 1. What changed from `astra-incognita.md`, exactly

That document's frame was *magic = macroscopic quantum coherence, a quality of place you protect*.
The frame is replaced. Its mechanisms mostly survive, demoted. The record, so nothing is quietly
lost:

| Was | Now | Why |
|---|---|---|
| Coherence **is** the magic | Coherence is **one subsystem among many** (§8) | User: too dry as a foundation; wants real rituals and a real magical layer, with real numbers still underneath |
| No source — coherence is a property, not a substance | **A source: the core.** Astra is produced, diffuses, depletes and refills | Gives the tier a subject, a direction to dig, and a reason the sun matters |
| **τ_observer: "magic does not work while you are watching"** — a hard clamp forcing every run to be started remotely | **Removed** | User: not fun. A player must be able to watch their own magic |
| Decoherence debt — instruments start lying in correlated ways | **Replaced by burning out a place** (§4) | The debt mechanic hung off the observer clamp; with that gone it has no cause. Burn-out is the price *and* the scarcity mechanic in one |
| §2.2 "not a parallel material tree" — every material is a purity grade of something the science tier already makes | **Partly overruled**: astra's first verb is making materials that *cannot otherwise exist* (§6) | The refusal's real target survives — see §11 |
| Endgame: interferometric payoffs, then a narrative "deep read" | **Endgame: rip the core out and fly the asteroid into Earth** (§10) | User's ending. It also replaces `PLAN.md` v0.95's third ending |
| Spectroscopy (A1) as the tier's opening | **Survives unchanged** — instruments and plates are still how you read the world | Already built and working |

**What survives untouched from that document, and should be read from there rather than restated
here:** the demolition record (§1 — why the old `magic/` package was deleted and which rules it
broke), the refusals list (§2, as amended by §11 below), the spectral-line alphabet (§6), the
"no new ore" materials rule (§7, as amended), the whole presentation program (§9 — every effect is
a calibrated instrument), and the integration contract (§10).

---

## 2. The core

### 2.1 What it is

A body of **asterium** (§14's naming question: resolved — the name is kept, not a placeholder).
Dense, extremely strong (it survives the endgame intact, §10), and it does not form in an ordinary
stellar lifecycle, which is the whole reason nobody has seen one before.

### 2.2 The reaction, and the thermal loop that keeps it stable

```
solar material in  →  core absorbs  →  astra out  +  heat out
heat  →  conducted through the asteroid's metal body  →  radiated to cold space
```

Three consequences, all of which the mod already has systems for:

1. **The sun is the fuel.** Core output tracks solar activity, so astra density across the whole
   world pulses on the solar cycle. The sky schedules and flare system already exist.
2. **Flares are both feed and threat.** The core takes material from the sun but must be *isolated*
   from its bursts. This is the tension the mid-game rhythm is built on. **Resolved 2026-08-30**
   (§14): the core isolates itself — a natural magnetic dynamo, asterium's own property, deflecting
   the charged-particle component of a flare the way a planetary core's field does in reality. It
   needs no help from the player, is detectable at range (a magnetometer, alongside crust
   sounding's band 11), and is the thing the endgame's magnet has to out-pull.
3. **The cooling is why it has run for four billion years and not exploded.** High thermal
   conductivity + a very cold sky = a steady state. Break the conduction path or add heat faster
   than it leaves, and it runs away — which is exactly the endgame.

### 2.3 The lore hook was already there

`LORE.md` §1 says Helios-7 was sent to a sector with *"аномальные температурные и радиационные
колебания"* and never says what they were. **They are the astra flux and the core's thermal
cycle, seen from orbit.** Nothing needs to be written to make this work; the explanation was
sitting in the text unused. The Apex secret layer (§1's "тайный слой") stays as it is — they dug
into the ice lenses and died of what was in them. Apex and the core are two different secrets, and
the second one is bigger.

### 2.4 The geometry problem — **RESOLVED 2026-08-21, see [asteroid-body.md](asteroid-body.md)**

> **Shape B, chosen.** The asteroid becomes a bounded oblate body — centre `(0, 16, 0)`, vertical
> radius 80, equatorial radius 240, no terrain past the rim — and **the core is at that centre**.
> The existing generator's own `SURFACE_BASE_Y = 96` and `getMinY() = −64` are already exactly the
> poles of that spheroid, so the change is a radial term in one function, not a new generator.
>
> **Two consequences that rewrite statements elsewhere in these documents:** the field's gradient
> is **radial distance from the core**, not depth (which subsumes every "deeper is richer" line),
> and extraction sites end up **80–160 blocks** apart with refill time holding the rotation, not
> the thousand-block walks §4 assumed. [asteroid-body.md](asteroid-body.md) §5 has both.
>
> The cost — **finite resources** — is answered there in five stages (§4), of which three use
> systems the mod already has.
>
> The original statement of the problem is kept below, because the reasoning is what makes the
> resolution legible.

The asteroid dimension is a **horizontally infinite noise world**, not a sphere:
`AsteroidChunkGenerator` has no radial bound, surface sits at y≈96±24, and the floor is y=−64.
Verified by reading the generator, not assumed.

That breaks two things this frame says casually:

- **"The core is at the centre, you dig toward it."** There is no centre and only ~160 blocks of
  depth. A core at the bottom is at the bottom *everywhere*, which is a floor, not a core.
- **"The explosion happens on one side."** An infinite plane has no sides.

Three shapes, none chosen:

| Shape | The core is | Cost |
|---|---|---|
| **A — the floor** | an asterium layer at the bottom of the world | Simple, and the depth gradient falls straight out of it. But "the core" stops being a *place* and becomes terrain, which makes the endgame's "rip it out" hard to picture |
| **B — one place** | a single structure found at depth, at a fixed or seeded location | Keeps the core a destination worth finding, which the whole discovery layer (§9) wants. Costs a real structure and a real way to find it |
| **C — never reached until the end** | a fiction the player only ever meets through its field | Cheapest, and honest — the player interacts with astra, not asterium, for the whole game. The endgame becomes a scripted event rather than a place you stand in |

**The endgame's geometry is a separate decision from the core's** (§10).

---

## 3. The field

Astra is a **density field** over the world: `ρ(x, y, z, t)`.

| Property | Behaviour | Reuses |
|---|---|---|
| **Depth gradient** | ρ rises with depth — closer to the source, less already leaked away | the generator's own y range |
| **Solar cycle** | the whole field pulses as core output tracks solar activity | sky schedules, flare forecasting |
| **Leakage** | constant loss to space at the surface; this is why the asteroid trails a wake and why orbit could see it | — |
| **Diffusion** | a locally depleted volume refills from its surroundings, faster where the surroundings are richer (so: faster deeper) | precedent: `Atmosphere`'s per-room model is the shape a per-volume field should follow |

**Ambient density is imperceptibly low.** Nothing in the world reacts to raw astra, including the
player. Every instrument and every machine in this tier exists to concentrate it.

**No numbers here on purpose** (rule 41): the compression ratio, the depth curve, the refill rate
and the cycle period are all *player experiences* before they are constants — "sweep a room and
you get one charge", "a worked-out patch is usable again in about a day" — and they get stated
that way in the leaf plan that builds them, not guessed at here.

---

## 4. Extraction, burn-out, and the three acts

### 4.1 The mechanic

To feel astra at all you must compress it **on the order of a thousandfold**, which means sweeping
a large volume into a small one. Extraction **depletes** the local field. A worked-over volume is
burnt: it holds no usable astra until it refills by diffusion.

So the player's choice, every time, is: **wait, or move.** And that single mechanic is doing three
jobs at once, which is why it is the right one —

- it is the **scarcity** (astra is free, concentration is not);
- it is the **price** (magic costs the place you did it in);
- it is the **reason to keep exploring** in a mod whose world is infinite and whose base is fixed.

### 4.2 The arc

| Act | Shape | The reward for reaching the next one |
|---|---|---|
| **1 — nomadic** | portable collectors. Sweep a volume, burn it out, walk on. Magic is expeditions | — |
| **2 — the outpost network** | fixed installations that burn an area properly. The player keeps a map of worked ground and pushes outward | scale: more astra per trip, but the trips get longer |
| **3 — drawing from the rock** | pull straight from depth instead of from ambient. No more moving | **you stop being nomadic.** A felt reward, not a bigger number — which is the shape rule 41 asks for |

### 4.3 The tension this creates with the rest of the mod, named

Astronima is a base-building mod with a fixed habitat, breathing gear and a walk home. Act 2 in
particular pushes against that: a mechanic that says *go 1000 blocks away* in a game where leaving
costs oxygen is either the best thing in the tier or the most tedious, and which one it is depends
entirely on numbers this document deliberately does not set. **The leaf plan that builds act 2 has
to answer it explicitly**, and the honest fallback is that refill is generous enough that a small
number of sites in rotation is a working loop.

---

## 5. Storage

Astra is held in **its own vessels**. It does not ride the gas network — no pipes, no pumps, no
tanks (the existing plumbing tier stays what it is, and a third network would be rule 8's exact
failure).

**And it leaks.** A vessel loses astra over time; you cannot bank it for years. Astra is something
you gather in order to spend.

### 5.1 The conflict this creates — **RESOLVED 2026-08-29, option 3 elaborated**

> **Decision: a ritual draws live, not from a stockpile.** Of the three shapes below, (3) is
> chosen, on one instruction — *fun and interesting, not boring grinding stuff* — because it is
> the only one of the three whose repeated unit of play is a real moment rather than a chore: (1)
> is "build then wait," passive; (2) is "hoard vessels, then haul them before they leak," which is
> exactly the errand-running rule 8's own spirit exists to keep out unless the errand itself is
> the fun. (3) has no errand. It has a **live event**.
>
> **How a ritual actually runs.** Activating a completed figure does not spend a bank of stored
> astra — it opens a direct draw on the surrounding field for the ritual's own duration, at a rate
> the figure's size and purpose set. That draw **depletes the ground the same way ordinary
> extraction does** (§4.1), except now it is happening live, at speed, centred on the altar the
> player is standing next to. The burnt radius **visibly grows outward while the ritual runs** —
> the same "ground reads dead" language §4's collectors already use, now advancing in real time
> where the player can watch it (§9's own rule: every effect is a calibrated instrument, not a
> number in a tooltip).
>
> **The real tension, and it is a site-prep game, not a logistics game.** A rich, undisturbed site
> can sustain a big draw indefinitely — diffusion keeps refilling the field's edge faster than the
> ritual eats its centre. A marginal or already-worked site cannot: the burnt radius catches up to
> the ritual's own required draw radius before the ritual completes, and it **stalls** — not a
> silent failure, a visible one, the field going dead under a structure that is still trying to
> pull from it. That is the whole game: **scout and protect a rich site before you build there**,
> the same "wait or move" choice §4.2 already trains, now applied to where you plant something
> permanent instead of where you sweep with a portable collector.
>
> **Vessels are not cut — they are honestly small.** §5's own vessels still exist for what they
> were always good for: charging a single item, a quick instrument reading, anything short enough
> that the leak never matters. They are simply never the thing a real ritual depends on, which
> resolves the actual conflict (leaky storage vs. a hungry ritual) by removing the dependency
> rather than tuning numbers until it stops mattering.
>
> **A live thread to §14 open question 3, not a second decision:** if coherence (§8) ends up
> meaning "how much a place can hold a fine state," a well-prepared (quiet, cold, shielded) site
> is a plausible, *optional* way to sustain a bigger draw before stalling — a real payoff for the
> old coherence tooling without it gating anyone's first ritual, since a rich ordinary site still
> works with none of it. Not decided here; left for question 3's own leaf.
>
> **What still needs a leaf plan, not settled by this decision:** the actual draw-rate-vs-figure-
> size formula, how "the ritual's own required draw radius" is computed from a figure, and what a
> stalled (not merely slow) ritual actually costs the player beyond the burnt ground itself — all
> rule-41 numbers-as-player-experience questions, for whichever ritual gets built first.

Rituals are multiblocks that want a lot of astra at once (§7). Storage leaks. Those two do not
compose, and the resolution decides how the whole tier feels:

1. **The ritual gathers its own** over hours, from ambient, and the player's job is to build it
   somewhere rich and wait. Then vessels are for small work only.
2. **Vessels leak slowly enough** to bank exactly one ritual's worth, and the leak is a deadline
   rather than a wall. Then hauling astra to the ritual *is* the gameplay.
3. **Rituals draw from ambient directly** and are simply impossible in burnt ground. Then site
   choice is everything and storage is a side system. **← chosen, elaborated above.**

Each is a different game. This was the single most consequential undecided thing in the document.

---

## 6. What astra is for

**The first verb is making materials that cannot otherwise exist** — not transmuting one thing into
another, and not a second route to something the ore tier already makes.

The line that keeps `astra-incognita.md` §2.2's refusal meaningful while overruling it:

- **Refused, still:** a magic ore in worldgen. A magic ingot that is just a better iron. Any
  material that gives a second path to something the science tier already produces.
- **Allowed, and the point:** states and alloys the science tier *cannot reach at all*, because
  reaching them requires astra. New rungs, not parallel ones.

Every one of them still has to be reachable from nothing (rule 6, `CraftingTree`) and has to sit
somewhere real on the tier ladder (`TIERS.md`, generated from `crafting/Tiers.java`).

**RESOLVED 2026-08-30 — the roster has a structure now, and a first member.**
[astra-systems.md](astra-systems.md) §6 names the three *kinds* astra materials come in — nothing
in this tier is a fourth kind, and every future material is one of these:

1. **Precipitated matter** — concentrate astra far enough and it condenses into asterium itself
   (§6.2 there): the core's own four-billion-year process, run by the player at a scale they can
   afford. This is where asterium comes from, and it is manufactured, never mined (§6's refusal,
   still standing).
2. **Astra-bearing alloys** — asterium alloyed with what the metal tier already makes: vessel
   walls, collector cores, the short-range conductors astra can be carried through at all.
3. **Metastable matter** — materials that exist only while a field holds them, reverting visibly
   and on a readable timer when it does not. The sharpest instance of this section's own rule:
   these are things the science tier cannot have *at all*, not a second path to something it does.

[astra-content.md](astra-content.md) §6 populates this structure into a ~180-item target roster
across eleven groups (instruments, collection, vessels, wells, asterium & alloys, metastables,
ritual parts, sensors, suspension, sight, endgame) — accepted as the shape to build *toward*, not
a commitment to build at once; each group is its own future leaf, populated when that leaf lands.
**The first member is decided, to unblock a real vertical slice:** raw asterium, by precipitation
— named in [astra-field-live.md](astra-field-live.md) §5 and given its own real leaf plan in
[astra-precipitation.md](astra-precipitation.md), the tier's first craftable proof that §6's rule
is real.

---

## 7. Rituals

A ritual is a **multiblock**: build a figure, activate it.

- The **figure is the knowledge.** Learning a ritual means learning its shape, and that is what the
  discovery layer (§9) is for.
- [astra-research.md](astra-research.md) §5.2's **Celestial Atlas ritual** becomes one of these —
  which settles the "multiblock altar or a sequence of actions?" question that section left open.

**RESOLVED 2026-08-30 — shape policy: the grammar, with one named exception.**
[astra-systems.md](astra-systems.md) §7.2 and [astra-phenomena.md](astra-phenomena.md) §3.4 both
independently reach the same better answer to the fixed/generated/hybrid question: a ritual figure
is built from a small vocabulary — a **focus** (what it acts on), **arms** (how many, how long, at
what angle — what it does), **anchors** (what materials terminate the arms — what it does it
*with*), and a **boundary** (what contains it, how hard it can push). A figure is a sentence in
that vocabulary, per [astra-content.md](astra-content.md) §7. This beats both fixed shapes (on a
wiki in a week) and per-world generation (unlookupable, but also untestable in the way rule 12
wants, and expensive to build — a new `CraftingTree` source kind, loot placement, a note-generator)
for every *ordinary* ritual: **a wiki can publish the vocabulary and the player still has to
compose the sentence**, which is real research every time, not a lookup.

**The one exception, already committed and kept:** the Celestial Atlas ritual specifically —
the one that bootstraps the player into the tier at all, before they own any vocabulary to compose
with — stays **generated per world, described by a found note** exactly as
[astra-research.md](astra-research.md) §5.2 and [astra-content.md](astra-content.md) §7.4 already
argue, because that ritual is solving a narrower and different problem (find the way in with zero
priors) than every ritual after it (compose a known vocabulary toward a known end). The mandatory
guard carries over unchanged: the note's text and the ritual's requirement must come from **one
call**, never two implementations that agree today.

**What is still a real leaf, not fully decided here:** the grammar's full vocabulary — every
future focus, anchor material and boundary shape — is a design job in its own right (rule 10),
sized like the materials roster. A first, small, real slice of it is designed now:
[astra-ritual-grammar.md](astra-ritual-grammar.md) authors exactly four parts (focus, arms,
asterium-grain anchors, a stone boundary) and one real ritual built from them — the Precipitation
Rite, proving §5.1's live-draw/stall mechanic against real code for the first time. The rest of the
vocabulary is populated after that, the same way the materials roster is.

---

## 8. Coherence, demoted

The built code survives whole: `sim/magic/Coherence` (six-term model), the coherence meter, the
six-bar HUD, `scenario_pumping_down_a_room_improves_its_coherence`,
`scenario_a_running_machine_moves_only_the_vibration_bar`.

**RESOLVED 2026-08-30 — coherence gates *fine* work, and only fine work.**
[astra-systems.md](astra-systems.md) §3.5's proposal is adopted as written: raw extraction,
infusion and ordinary (grammar-composed, §7) rituals do not care how noisy the room is. The
operations that need astra to *hold a state* — metastable matter (§6, kind 3), the precision end
of the material roster, and [astra-systems.md](astra-systems.md)'s layer VI — need a quiet, cold,
shielded place as well as a rich one. This keeps the six bars meaningful, keeps the pump-down and
cryogenics investments this tier already promised paying off, and makes coherence a
**specialisation** a player opts into for the good stuff, not a tax on everything. It also
completes §5.1's own thread to this question: a well-prepared site is a real, optional way to
sustain a bigger ritual draw before stalling, for exactly the rituals whose payoff needs
coherence in the first place. Idle no longer — the first system that actually reads it is whichever
metastable-matter leaf lands first (astra-content.md branch 11).

---

## 9. Discovery — how the player learns the core exists

The player does not know. The route in is research, world exploration, lore notes and hints that
point which way to go. Four sources now, all of which already exist in some form:

- **Instruments.** The spectrograph and plates (built) read the world. Astra has a spectrum;
  something that emits it has a signature.
- **Crust sounding — the core's own free hint.** [astra-systems.md](astra-systems.md) §3.3: what
  reaches the player's instrument is the core's spectrum minus whatever the rock in between
  absorbed. Eleven real minerals ([astra-content.md](astra-content.md) §4.1) account for ten bands;
  **the eleventh band, unaccounted for by anything in the catalogue, is the discovery hook** —
  costs nothing to build, needs no note, and it is how a player first learns something is down
  there at all.
- **Notes.** `LORE.md`'s system, under its own hard rule: *a note may not promise a mechanic the
  code does not have.* Every hint toward the core has to arrive with the mechanic it hints at.
- **The research layer.** **RESOLVED 2026-08-30 — see [astra-atlas-scope.md](astra-atlas-scope.md).**
  [astra-research.md](astra-research.md)'s progression *survives*, unchanged, as one realm of a
  larger book; astra's own subject gets a second realm built for what it actually is (spatial site
  data plus a dependency tree), rather than either discarding the sky layer or force-fitting a new
  subject into it.

---

## 10. The endgame — the Long Burn, rewritten

`PLAN.md` v0.95's third ending is *"convert the asteroid itself into a vessel"* with mass-driver
engines. **This replaces it**, and it is better because the engine now has a reason to exist:

1. Harness the core's astra at scale; convert it to energy and fuel.
2. A magnet strong enough to **tear the core out of the asteroid**.
3. Overheat it — the cooling path that kept it stable for four billion years is gone.
4. The explosion is **one-sided**, and it is thrust. The core survives; asterium does not break.
5. Steer. Repeatedly. The asteroid is now a ship.
6. Reach Earth — and destroy it, at a speed nobody calculated.

**The joke is the ending and it should be played straight.** The player does the physics right for
a hundred hours and gets the arithmetic wrong once, at the end, with the whole planet as the
consequence. That is the mod's tone exactly: no malice anywhere, physics doing what physics does.

**Geometry, again (§2.4).** An infinite plane has no side to push on and no far end to arrive at.
This ending is a **structural/scripted sequence**, not a simulated one, and saying so now is
cheaper than discovering it later. What must still be *real* is everything the player does to get
there: the extraction scale, the heat balance, the magnet's power draw.

---

## 11. Refused

Carried from [astra-incognita.md](astra-incognita.md) §2 and amended:

| Refused | Why |
|---|---|
| A second energy network | The power tier exists. Astra has its own vessels and does not flow down wires or pipes (§5) |
| A magic ore in worldgen | §6. Asterium is the core, not a vein you mine in the crust |
| A material that duplicates one the science tier already makes | §6 — the surviving half of the old §2.2 |
| Monsters | `LORE.md` §1 refused this in writing. Unchanged |
| A sanity bar with hallucinations | Unchanged. The price is burnt ground (§4) |
| Astrology, moon phases | There is no moon. The sun is a real driver (§2.2); that is different |
| Golems | Automation is the SCADA tier's verb (v0.82) |
| **"Magic does not work while you are watching"** | **Newly refused by decision.** Recorded because it was the old design's strongest single idea and its loss costs something real: it was also the tier's tutorial for the logic and automation systems. If those want a reason to exist later, it has to come from somewhere else |

---

## 12. Rule-10 plan — the tier as a whole

| | |
|---|---|
| **Does what** | Puts a source under the magic: a metallic core that eats sunlight and emits astra, a density field over the world that the player learns to concentrate, and a price — the ground you work is used up |
| **Player does what** | Notices something is off (instruments, notes). Builds a collector. Sweeps a volume and gets a charge. Burns the patch out. Moves, or waits. Builds bigger, ranges further, and eventually stops having to move at all. Learns ritual shapes and runs them. Finds out what is under the crust. Uses it to leave |
| **Player sees what** | A field instrument that reads astra density where they stand, with the depth gradient and the solar pulse both legible on it. Collectors that visibly draw. Ground that reads dead where they have worked. Ritual multiblocks that are built, not clicked |
| **Learns it how** | The instrument teaches the field. The burnt patch teaches the price by happening. Codex pages per mechanism; notes that point without promising (§9) |
| **Fails how** | A collector in burnt ground yields nothing and **says which** — the field reads empty, not broken. A ritual missing a block reports the block. A vessel left too long is empty and the leak was visible the whole time |
| **Proven how** | Per leaf. The frame's own claims: extraction really depletes the field and the field really refills (a scenario, not a unit test); depth and solar phase really move the reading; a ritual really refuses an incomplete figure; and the whole chain is reachable from an empty world (`CraftingTree`, rule 6) |

---

## 13. Test plan (rule 12)

Written before the tests, and before most of the code — it will be refined per leaf.

**Variants.** Astra density at: surface, mid-depth, floor; at solar minimum and maximum; in fresh
ground, half-burnt ground, fully burnt ground, and ground that has refilled. A vessel full, leaking,
and empty. A ritual figure complete, missing one block, and built in burnt ground. Zero, one and
many collectors in one area.

**Player behaviours.** Sweeps the same patch twice in a row. Builds their whole magic setup on top
of their base and burns out the ground they live on. Waits for refill instead of moving. Tries to
bank astra for a ritual and loses it to the leak. Builds a ritual figure from a note and gets one
block wrong. Digs straight down looking for the core.

**World events.** Chunk unload and reload with a partly depleted field — **does depletion survive?**
Save/load across a solar cycle boundary. A collector running while its chunk unloads. Two players
extracting from the same volume.

**Expected outcome** — per row at each leaf's plan. The headline claims: depletion and refill both
survive a save/load and a chunk reload; a reading at depth is higher than the same reading at the
surface at the same moment; and no ritual can be completed without every block of its figure.

**Deliberately uncovered.** Whether the tier *feels* good — the pacing of act 2 especially (§4.3) is
a playtest question, not an arithmetic one, and `PLAYTEST.md` gets a section per phase.

**Then prove each test can fail (rule 12's second half).** The mutations that matter most here:
make extraction stop depleting the field and confirm the depletion scenario goes red — if it stays
green the test is reading its own arithmetic rather than the world, which is rule 13's exact trap.
Flatten the depth gradient and confirm the depth scenario catches it. Make a ritual accept a figure
with a missing block and confirm the figure test catches it. Each mutation must be a real code
change, not a commented-out line (rule 33).

---

## 14. Open questions

Ordered by how much they block.

1. ~~**The core's geometry (§2.4).**~~ **Resolved 2026-08-21** — bounded oblate body, core at the
   centre. See [asteroid-body.md](asteroid-body.md). Original text: Floor, place, or never-reached. Blocks the discovery layer and
   the endgame both. **Decide first.**
2. ~~**Storage versus rituals (§5.1).**~~ **Resolved 2026-08-29** — option 3: a ritual draws live
   from the surrounding field while it runs, visibly burning outward, and stalls if the site can't
   sustain it. No stockpile, no hauling. See §5.1's own elaboration for the full shape and what it
   still leaves for a leaf plan (the draw-rate formula, the stall cost).
3. ~~**What coherence is for now (§8).**~~ **Resolved 2026-08-30** — gates *fine* work only
   (metastable matter, precision materials, layer VI); raw extraction, infusion and ordinary
   rituals never care. See §8.
4. ~~**Does `astra-research.md` survive (§9)?**~~ **Resolved 2026-08-30** — yes, unchanged, as one
   realm of a larger book; astra gets its own realm rather than replacing or being force-fitted
   into the sky one. See [astra-atlas-scope.md](astra-atlas-scope.md).
5. ~~**Ritual shapes: fixed, generated, or both (§7).**~~ **Resolved 2026-08-30** — the grammar
   (focus/arms/anchors/boundary) for every ordinary ritual; the Celestial Atlas ritual specifically
   stays per-world-generated, because it is solving the different problem of the first way in. See
   §7.
6. **The materials roster (§6) — structure resolved, population ongoing.** Three kinds
   (precipitated matter, astra-bearing alloys, metastable matter), a ~180-item target shape
   ([astra-content.md](astra-content.md) §6), and a first named member (raw asterium, by
   precipitation). The roster is not fully populated and is not meant to be in one pass — see §6
   and [astra-field-live.md](astra-field-live.md).
7. ~~**How the core isolates itself from flares (§2.2), and whether the player can affect it.**~~
   **Resolved 2026-08-30 — a natural magnetic dynamo.** Asterium's own property, not a built
   structure: the core generates a real, self-sustaining magnetic field exactly the way a
   differentiated body's molten metal core does in reality (Earth's own magnetosphere is this
   mechanism), and that field deflects the charged-particle component of a flare away from the
   core itself — the core does not need the player's help to survive, which is consistent with it
   having done so for four billion years unassisted. Two things fall out of this for free: **it is
   detectable at range** (a magnetometer instrument is a second, independent discovery path
   alongside crust sounding's band 11 — a dipole signature rather than a spectral gap, and it
   slots directly into [astra-systems.md](astra-systems.md) §8.3's already-proposed magnet ladder:
   separator drum → mu-metal shield → astra-fed electromagnet → the thing strong enough to grip a
   planetary core), and **it gives §10's endgame magnet a real opponent** — tearing the core out is
   not lifting dead weight, it is out-pulling a field that has held the core in place since the
   asteroid formed. Not yet built; the magnetometer and the endgame magnet are both future leaves.
8. ~~**Names.**~~ **Resolved 2026-08-30 — kept.** *Astra* and *asterium* are the final names, not
   placeholders. Astra reads correctly (Latin for "of the stars," and the discovery route runs
   through instruments that read the sky before anything else); asterium reads as a plausible
   fictional element in the tradition every "-ium" material name in this genre already sits in, and
   clashes with nothing on the real periodic table. Renaming now would touch every document in the
   astra family for no design gain — confirmed rather than reinvented.
